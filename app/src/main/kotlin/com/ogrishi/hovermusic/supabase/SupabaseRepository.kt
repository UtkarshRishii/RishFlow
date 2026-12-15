package com.ogrishi.hovermusic.supabase

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.music.echo.auth.HoverUserProfile
import com.ogrishi.hovermusic.BuildConfig
import com.ogrishi.hovermusic.utils.dataStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.net.URLEncoder
import java.time.Instant
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import timber.log.Timber

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SupabaseEntryPoint {
  fun supabaseRepository(): SupabaseRepository
}

@Singleton
class SupabaseRepository
@Inject
constructor(
  @ApplicationContext private val context: Context,
) {
  companion object {
    private const val TAG = "SupabaseRepository"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val JPEG_MEDIA = "image/jpeg".toMediaType()
    private const val AVATARS_BUCKET = "avatars"
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    encodeDefaults = true
  }

  private val httpClient =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(25, TimeUnit.SECONDS)
      .pingInterval(25, TimeUnit.SECONDS)
      .build()

  val config: SupabaseConfig = SupabaseConfig()

  private val _downloadStats = MutableStateFlow<PublicDownloadStatsDto?>(null)
  val downloadStats: StateFlow<PublicDownloadStatsDto?> = _downloadStats.asStateFlow()

  private val _userDevices = MutableStateFlow<List<UserDeviceDto>>(emptyList())
  val userDevices: StateFlow<List<UserDeviceDto>> = _userDevices.asStateFlow()

  private val _activeBroadcast = MutableStateFlow<AppBroadcastDto?>(null)
  val activeBroadcast: StateFlow<AppBroadcastDto?> = _activeBroadcast.asStateFlow()

  private val _customAvatarUrl = MutableStateFlow<String?>(null)
  val customAvatarUrl: StateFlow<String?> = _customAvatarUrl.asStateFlow()

  private val _syncError = MutableStateFlow<String?>(null)
  val syncError: StateFlow<String?> = _syncError.asStateFlow()

  private var roomChatCallback: ((ListenTogetherChatMessageDto) -> Unit)? = null
  private var subscribedRoomCode: String? = null

  private val realtimeSocket =
    SupabaseRealtimeSocket(
      okHttpClient = httpClient,
      scope = scope,
      onEvent = { event ->
        when (event) {
          is SupabaseRealtimeEvent.RoomChatInserted -> {
            val activeRoom = subscribedRoomCode
            if (activeRoom != null && event.message.roomCode.equals(activeRoom, ignoreCase = true)) {
              roomChatCallback?.invoke(event.message)
            }
          }
          is SupabaseRealtimeEvent.BroadcastChanged -> {
            scope.launch { handleRealtimeBroadcastEvent(event) }
          }
        }
      },
    )

  init {
    scope.launch {
      val prefs = context.dataStore.data.first()
      val cachedAvatar = prefs[SupabasePreferences.CachedCustomAvatarUrlKey]?.takeIf { it.isNotBlank() }
      if (cachedAvatar != null) {
        _customAvatarUrl.value = cachedAvatar
      }
    }
  }

  suspend fun getOrCreateDeviceId(): String {
    val prefs = context.dataStore.data.first()
    val existing = prefs[SupabasePreferences.InstallationDeviceIdKey]
    if (!existing.isNullOrBlank()) return existing
    val created = UUID.randomUUID().toString()
    context.dataStore.edit { it[SupabasePreferences.InstallationDeviceIdKey] = created }
    return created
  }

  suspend fun startAppTelemetryAndBroadcasts(currentUserId: String? = null) {
    if (!config.isConfigured) {
      Timber.tag(TAG).d("Supabase not configured (SUPABASE_ANON_KEY missing); skipping backend startup")
      return
    }
    recordInstallDownloadIfNeeded(currentUserId)
    refreshDownloadStats()
    refreshActiveBroadcasts()
    realtimeSocket.startBroadcastSubscription(config)
  }

  suspend fun syncAuthenticatedUser(profile: HoverUserProfile): Result<String?> =
    withContext(Dispatchers.IO) {
      if (!config.isConfigured) {
        return@withContext Result.success(null)
      }
      runCatching {
        val deviceId = getOrCreateDeviceId()
        val device = HoverDeviceInfoBuilder.build(deviceId)
        val payload =
          UpsertUserAndDeviceRequest(
            userId = profile.uid,
            username = profile.username,
            displayName = profile.displayName,
            email = profile.email,
            avatarUrl = _customAvatarUrl.value ?: profile.photoUrl,
            authProvider = profile.authProvider,
            deviceId = device.deviceId,
            deviceName = device.deviceName,
            manufacturer = device.manufacturer,
            brand = device.brand,
            model = device.model,
            androidVersion = device.androidVersion,
            sdkInt = device.sdkInt,
            appVersionName = device.appVersionName,
            appVersionCode = device.appVersionCode,
          )
        val body = json.encodeToString(UpsertUserAndDeviceRequest.serializer(), payload)
        val rawResp = executePostJson(config.rpcUrl("upsert_hover_user_and_device"), body)
        val parsed =
          runCatching {
            json.decodeFromString(UpsertUserAndDeviceResponse.serializer(), rawResp)
          }.getOrNull()
        val serverAvatar = parsed?.avatarUrl?.takeIf { it.isNotBlank() }
        if (serverAvatar != null && serverAvatar.contains("/storage/v1/object/public/avatars/")) {
          _customAvatarUrl.value = serverAvatar
          context.dataStore.edit { it[SupabasePreferences.CachedCustomAvatarUrlKey] = serverAvatar }
        }
        _syncError.value = null
        fetchUserDevices(profile.uid)
        serverAvatar
      }.onFailure { err ->
        _syncError.value = err.message ?: "Cloud profile sync failed"
        Timber.tag(TAG).w(err, "Supabase profile/device sync failed")
      }
    }

  suspend fun clearLocalUserCaches() {
    _userDevices.value = emptyList()
    _customAvatarUrl.value = null
    context.dataStore.edit { it.remove(SupabasePreferences.CachedCustomAvatarUrlKey) }
  }

  suspend fun fetchUserDevices(userId: String): Result<List<UserDeviceDto>> =
    withContext(Dispatchers.IO) {
      if (!config.isConfigured || userId.isBlank()) {
        return@withContext Result.success(emptyList())
      }
      runCatching {
        val body =
          json.encodeToString(
            GetUserDevicesRequest.serializer(),
            GetUserDevicesRequest(userId = userId),
          )
        val raw = executePostJson(config.rpcUrl("get_user_devices"), body)
        val list = json.decodeFromString<List<UserDeviceDto>>(raw)
        _userDevices.value = list
        list
      }
    }

  suspend fun uploadAvatarAndSync(userId: String, jpegBytes: ByteArray): Result<String> =
    withContext(Dispatchers.IO) {
      if (!config.isConfigured) {
        return@withContext Result.failure(
          IllegalStateException("Supabase connection key is missing. Add SUPABASE_ANON_KEY to enable cloud photo uploads."),
        )
      }
      if (userId.isBlank()) {
        return@withContext Result.failure(IllegalStateException("Please sign in before uploading a profile photo."))
      }
      if (jpegBytes.isEmpty()) {
        return@withContext Result.failure(IllegalArgumentException("Selected image is empty."))
      }

      runCatching {
        val safeUserId = userId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val objectName = "$safeUserId.jpg"
        val uploadReq =
          Request.Builder()
            .url(config.storageUploadUrl(AVATARS_BUCKET, objectName))
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.anonKey}")
            .header("x-upsert", "true")
            .post(jpegBytes.toRequestBody(JPEG_MEDIA))
            .build()

        httpClient.newCall(uploadReq).execute().use { resp ->
          val errText = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            throw IllegalStateException("Avatar upload failed (${resp.code}): ${errText.take(180)}")
          }
        }

        val publicUrl =
          "${config.storagePublicUrl(AVATARS_BUCKET, objectName)}?v=${System.currentTimeMillis()}"
        val updateBody =
          json.encodeToString(
            UpdateAvatarUrlRequest.serializer(),
            UpdateAvatarUrlRequest(userId = userId, avatarUrl = publicUrl),
          )
        executePostJson(config.rpcUrl("update_hover_avatar_url"), updateBody)
        _customAvatarUrl.value = publicUrl
        context.dataStore.edit { it[SupabasePreferences.CachedCustomAvatarUrlKey] = publicUrl }
        publicUrl
      }
    }

  suspend fun recordInstallDownloadIfNeeded(userId: String? = null) {
    if (!config.isConfigured) return
    withContext(Dispatchers.IO) {
      runCatching {
        val prefs = context.dataStore.data.first()
        val recordedVersion = prefs[SupabasePreferences.RecordedDownloadVersionCodeKey] ?: -1
        val currentVersion = BuildConfig.VERSION_CODE
        if (recordedVersion == currentVersion) return@withContext

        val deviceId = getOrCreateDeviceId()
        val channel = if (BuildConfig.VERSION_NAME.contains("beta", ignoreCase = true)) "beta" else "stable"
        val req =
          RecordAppDownloadRequest(
            channel = channel,
            versionCode = currentVersion,
            versionName = BuildConfig.VERSION_NAME,
            deviceId = deviceId,
            userId = userId,
          )
        val body = json.encodeToString(RecordAppDownloadRequest.serializer(), req)
        executePostJson(config.rpcUrl("record_app_download"), body)
        context.dataStore.edit { it[SupabasePreferences.RecordedDownloadVersionCodeKey] = currentVersion }
      }.onFailure { err ->
        Timber.tag(TAG).w(err, "Deferred download count sync")
      }
    }
  }

  suspend fun refreshDownloadStats(): Result<PublicDownloadStatsDto> =
    withContext(Dispatchers.IO) {
      if (!config.isConfigured) {
        return@withContext Result.success(PublicDownloadStatsDto())
      }
      runCatching {
        val raw = executePostJson(config.rpcUrl("get_public_download_stats"), "{}")
        val stats = json.decodeFromString(PublicDownloadStatsDto.serializer(), raw)
        _downloadStats.value = stats
        stats
      }
    }

  suspend fun fetchRoomChatHistory(roomCode: String): List<ListenTogetherChatMessageDto> =
    withContext(Dispatchers.IO) {
      if (!config.isConfigured || roomCode.isBlank()) return@withContext emptyList()
      val normalized = roomCode.trim().uppercase()
      val encoded = URLEncoder.encode(normalized, "UTF-8")
      runCatching {
        val req =
          Request.Builder()
            .url("${config.restUrl("listen_together_messages")}?room_code=eq.$encoded&order=created_at.asc&limit=100")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.anonKey}")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
          val body = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            Timber.tag(TAG).w("fetchRoomChatHistory failed (${resp.code}): $body")
            return@use emptyList()
          }
          json.decodeFromString<List<ListenTogetherChatMessageDto>>(body)
        }
      }.getOrElse { err ->
        Timber.tag(TAG).w(err, "Failed to fetch room chat history")
        emptyList()
      }
    }

  fun subscribeRoomChat(
    roomCode: String,
    onMessage: (ListenTogetherChatMessageDto) -> Unit,
  ) {
    if (!config.isConfigured || roomCode.isBlank()) return
    val normalized = roomCode.trim().uppercase()
    subscribedRoomCode = normalized
    roomChatCallback = onMessage
    realtimeSocket.subscribeRoomChat(config, normalized)
  }

  fun unsubscribeRoomChat() {
    subscribedRoomCode = null
    roomChatCallback = null
    realtimeSocket.unsubscribeRoomChat()
  }

  suspend fun sendRoomChatMessage(
    roomCode: String,
    userId: String,
    username: String,
    avatarUrl: String,
    message: String,
    replyToUsername: String? = null,
    replyToMessage: String? = null,
    clientMsgId: String = UUID.randomUUID().toString(),
  ): Result<ListenTogetherChatMessageDto> =
    withContext(Dispatchers.IO) {
      if (!config.isConfigured) {
        return@withContext Result.failure(IllegalStateException("Supabase not configured"))
      }
      runCatching {
        val payload =
          ListenTogetherChatInsertDto(
            clientMsgId = clientMsgId,
            roomCode = roomCode.trim().uppercase(),
            userId = userId,
            username = username,
            avatarUrl = avatarUrl,
            message = message,
            replyToUsername = replyToUsername,
            replyToMessage = replyToMessage,
          )
        val body = json.encodeToString(ListenTogetherChatInsertDto.serializer(), payload)
        val req =
          Request.Builder()
            .url(config.restUrl("listen_together_messages"))
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.anonKey}")
            .header("Prefer", "return=representation")
            .post(body.toRequestBody(JSON_MEDIA))
            .build()
        httpClient.newCall(req).execute().use { resp ->
          val respText = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            throw IllegalStateException("Chat send failed (${resp.code}): ${respText.take(160)}")
          }
          val inserted =
            runCatching {
              json.decodeFromString<List<ListenTogetherChatMessageDto>>(respText).firstOrNull()
            }.getOrNull()
          inserted
            ?: ListenTogetherChatMessageDto(
              id = clientMsgId,
              clientMsgId = clientMsgId,
              roomCode = payload.roomCode,
              userId = payload.userId,
              username = payload.username,
              avatarUrl = payload.avatarUrl,
              message = payload.message,
              replyToUsername = payload.replyToUsername,
              replyToMessage = payload.replyToMessage,
            )
        }
      }
    }

  suspend fun refreshActiveBroadcasts() {
    if (!config.isConfigured) return
    withContext(Dispatchers.IO) {
      runCatching {
        val req =
          Request.Builder()
            .url("${config.restUrl("app_broadcasts")}?is_active=eq.true&order=created_at.desc&limit=10")
            .header("apikey", config.anonKey)
            .header("Authorization", "Bearer ${config.anonKey}")
            .get()
            .build()
        val broadcasts =
          httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) emptyList()
            else json.decodeFromString<List<AppBroadcastDto>>(raw)
          }
        val dismissed = context.dataStore.data.first()[SupabasePreferences.DismissedBroadcastIdsKey].orEmpty()
        val picked = selectEligibleBroadcast(broadcasts, dismissed, BuildConfig.VERSION_CODE)
        _activeBroadcast.value = picked
        if (picked != null) {
          notifyBroadcastIfUnseen(picked)
        }
      }.onFailure { err ->
        Timber.tag(TAG).d(err, "Unable to refresh broadcasts")
      }
    }
  }

  suspend fun dismissActiveBroadcast(broadcastId: String, userId: String? = null) {
    context.dataStore.edit { prefs ->
      val current = prefs[SupabasePreferences.DismissedBroadcastIdsKey].orEmpty()
      prefs[SupabasePreferences.DismissedBroadcastIdsKey] = current + broadcastId
    }
    if (_activeBroadcast.value?.id == broadcastId) {
      _activeBroadcast.value = null
    }
    if (config.isConfigured) {
      scope.launch {
        runCatching {
          val deviceId = getOrCreateDeviceId()
          val reqBody =
            json.encodeToString(
              DismissBroadcastRequest.serializer(),
              DismissBroadcastRequest(
                broadcastId = broadcastId,
                deviceId = deviceId,
                userId = userId,
              ),
            )
          executePostJson(config.rpcUrl("dismiss_app_broadcast"), reqBody)
          refreshActiveBroadcasts()
        }
      }
    }
  }

  private suspend fun handleRealtimeBroadcastEvent(event: SupabaseRealtimeEvent.BroadcastChanged) {
    if (event.eventType == "DELETE" || !event.broadcast.isActive) {
      if (_activeBroadcast.value?.id == event.broadcast.id) {
        _activeBroadcast.value = null
        refreshActiveBroadcasts()
      }
      return
    }
    val dismissed = context.dataStore.data.first()[SupabasePreferences.DismissedBroadcastIdsKey].orEmpty()
    val picked = selectEligibleBroadcast(listOf(event.broadcast), dismissed, BuildConfig.VERSION_CODE)
    if (picked != null) {
      _activeBroadcast.value = picked
      notifyBroadcastIfUnseen(picked)
    }
  }

  private suspend fun notifyBroadcastIfUnseen(broadcast: AppBroadcastDto) {
    val notified = context.dataStore.data.first()[SupabasePreferences.NotifiedBroadcastIdsKey].orEmpty()
    if (broadcast.id in notified) return
    HoverNotificationHelper.showBroadcastNotification(context, broadcast)
    context.dataStore.edit { prefs ->
      val current = prefs[SupabasePreferences.NotifiedBroadcastIdsKey].orEmpty()
      prefs[SupabasePreferences.NotifiedBroadcastIdsKey] = current + broadcast.id
    }
  }

  internal fun selectEligibleBroadcast(
    candidates: List<AppBroadcastDto>,
    dismissedIds: Set<String>,
    versionCode: Int,
    nowMs: Long = System.currentTimeMillis(),
  ): AppBroadcastDto? =
    SupabaseBroadcastSelector.select(
      candidates = candidates,
      dismissedIds = dismissedIds,
      versionCode = versionCode,
      nowMs = nowMs,
    )

  private fun executePostJson(url: String, jsonBody: String): String {
    val req =
      Request.Builder()
        .url(url)
        .header("apikey", config.anonKey)
        .header("Authorization", "Bearer ${config.anonKey}")
        .header("Content-Type", "application/json")
        .post(jsonBody.toRequestBody(JSON_MEDIA))
        .build()
    return httpClient.newCall(req).execute().use { resp ->
      val body = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        throw IllegalStateException("Supabase request failed (${resp.code}): ${body.take(180)}")
      }
      body
    }
  }

  /**
   * Publishes a custom Hover playlist to Supabase so any listener opening
   * `https://hovermusic.space/playlist?shared=<id>` can view and import the exact tracks.
   */
  suspend fun publishSharedPlaylist(
    title: String,
    creatorName: String,
    creatorUserId: String?,
    tracks: List<SharedPlaylistTrackDto>,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      if (!config.isConfigured || tracks.isEmpty()) {
        return@withContext Result.success(
          com.ogrishi.hovermusic.utils.HoverShareLinks.compactPlaylistFallbackUrl(
            title = title,
            trackIds = tracks.map { it.id },
          ),
        )
      }
      val generatedId = UUID.randomUUID().toString().replace("-", "").take(12)
      runCatching {
        val body =
          json.encodeToString(
            CreateSharedPlaylistRequest.serializer(),
            CreateSharedPlaylistRequest(
              shareId = generatedId,
              title = title.ifBlank { "Hover Playlist" },
              creatorName = creatorName.ifBlank { "Hover Listener" },
              creatorUserId = creatorUserId,
              tracks = tracks.take(200),
            ),
          )
        executePostJson(config.rpcUrl("create_shared_playlist"), body)
        com.ogrishi.hovermusic.utils.HoverShareLinks.sharedPlaylistUrl(generatedId)
      }.recover {
        com.ogrishi.hovermusic.utils.HoverShareLinks.compactPlaylistFallbackUrl(
          title = title,
          trackIds = tracks.map { it.id },
        )
      }
    }

  suspend fun fetchSharedPlaylist(shareId: String): Result<SharedPlaylistDto?> =
    withContext(Dispatchers.IO) {
      val clean = shareId.trim()
      if (!config.isConfigured || clean.isBlank()) {
        return@withContext Result.success(null)
      }
      runCatching {
        val body =
          json.encodeToString(
            GetSharedPlaylistRequest.serializer(),
            GetSharedPlaylistRequest(shareId = clean),
          )
        val raw = executePostJson(config.rpcUrl("get_shared_playlist"), body)
        json.decodeFromString<List<SharedPlaylistDto>>(raw).firstOrNull()
      }
    }

  suspend fun syncDailyPlayback(
    userKey: String,
    dayIso: String,
    localSongIds: Set<String>,
  ): Set<String> =
    withContext(Dispatchers.IO) {
      if (!config.isConfigured) return@withContext localSongIds
      runCatching {
        val body =
          json.encodeToString(
            SyncDailyPlaybackRequest.serializer(),
            SyncDailyPlaybackRequest(
              userKey = userKey,
              dayIso = dayIso,
              songIds = localSongIds.toList(),
            ),
          )
        val raw = executePostJson(config.rpcUrl("sync_daily_playback"), body)
        val merged = json.decodeFromString<List<String>>(raw).toSet()
        localSongIds + merged
      }.getOrDefault(localSongIds)
    }
}

object SupabaseBroadcastSelector {
  fun select(
    candidates: List<AppBroadcastDto>,
    dismissedIds: Set<String>,
    versionCode: Int,
    nowMs: Long = System.currentTimeMillis(),
  ): AppBroadcastDto? =
    candidates.firstOrNull { item ->
      item.id.isNotBlank() &&
        item.isActive &&
        item.id !in dismissedIds &&
        versionCode >= item.minVersionCode &&
        (item.maxVersionCode == null || versionCode <= item.maxVersionCode) &&
        !isExpired(item.expiresAt, nowMs)
    }

  private fun isExpired(expiresAtIso: String?, nowMs: Long): Boolean {
    if (expiresAtIso.isNullOrBlank()) return false
    val millis = runCatching { Instant.parse(expiresAtIso).toEpochMilli() }.getOrNull() ?: return false
    return millis <= nowMs
  }
}
