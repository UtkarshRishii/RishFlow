package com.ogrishi.hovermusic.subscription

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.music.echo.auth.HoverAuthRepository
import com.music.echo.auth.HoverAuthSessionState
import com.ogrishi.hovermusic.utils.dataStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DailyLimitEntryPoint {
  fun dailyPlaybackLimitManager(): DailyPlaybackLimitManager
}

data class DailyPlaybackLimitStatus(
  val isPremium: Boolean = false,
  val songsPlayedToday: Int = 0,
  val dailyLimit: Int = DailyPlaybackLimitManager.DAILY_FREE_SONG_LIMIT,
  val dateIso: String = LocalDate.now().toString(),
) {
  val remainingSongsToday: Int
    get() = if (isPremium) Int.MAX_VALUE else (dailyLimit - songsPlayedToday).coerceAtLeast(0)

  val isLimitReached: Boolean
    get() = !isPremium && songsPlayedToday >= dailyLimit
}

private object DailyLimitPrefKeys {
  val DateKey = stringPreferencesKey("hover_daily_limit_date")
  val OwnerKey = stringPreferencesKey("hover_daily_limit_owner")
  val SongIdsKey = stringSetPreferencesKey("hover_daily_limit_song_ids")
  val GuardDigestKey = stringPreferencesKey("hover_daily_limit_digest")
}

@Singleton
class DailyPlaybackLimitManager
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val subscriptionManager: SubscriptionManager,
  private val hoverAuthRepository: HoverAuthRepository,
  private val supabaseRepository: com.ogrishi.hovermusic.supabase.SupabaseRepository,
) {
  companion object {
    const val DAILY_FREE_SONG_LIMIT = 5
    private const val MS_PER_DAY = 86_400_000L
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val mutex = Mutex()

  private val _status = MutableStateFlow(DailyPlaybackLimitStatus())
  val status: StateFlow<DailyPlaybackLimitStatus> = _status.asStateFlow()

  private val _limitReachedEvents = MutableSharedFlow<DailyPlaybackLimitStatus>(extraBufferCapacity = 4)
  val limitReachedEvents: SharedFlow<DailyPlaybackLimitStatus> = _limitReachedEvents.asSharedFlow()

  @Volatile private var currentOwner: String = "guest"
  @Volatile private var cachedSongIds: Set<String> = emptySet()
  @Volatile private var cachedDateIso: String = LocalDate.now().toString()
  private val bootBaseWallDay: LocalDate = LocalDate.now()
  private val bootBaseElapsedMs: Long = android.os.SystemClock.elapsedRealtime()

  init {
    scope.launch {
      combine(
        subscriptionManager.entitlement,
        hoverAuthRepository.sessionState,
      ) { ent, auth ->
        val uid = (auth as? HoverAuthSessionState.Authenticated)?.profile?.uid?.takeIf { it.isNotBlank() } ?: "guest"
        ent.isPremium to uid
      }.collectLatest { (isPremium, owner) ->
        currentOwner = owner
        refreshStatusSnapshot(isPremium = isPremium, owner = owner)
      }
    }
  }

  private fun effectiveTodayIso(wallDate: LocalDate = LocalDate.now()): String {
    val elapsedDays =
      ((android.os.SystemClock.elapsedRealtime() - bootBaseElapsedMs) / MS_PER_DAY)
        .coerceAtLeast(0L)
    val monotonicDate = bootBaseWallDay.plusDays(elapsedDays)
    // Prevent rolling device wall clock backwards inside a session to bypass daily quota
    val safeDate = if (wallDate.isBefore(monotonicDate)) monotonicDate else wallDate
    return safeDate.toString()
  }

  private fun computeDigest(owner: String, dayIso: String, ids: Set<String>): String {
    val payload = "hover_quota_v2|$owner|$dayIso|${ids.sorted().joinToString(",")}"
    val bytes = java.security.MessageDigest.getInstance("SHA-256").digest(payload.toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }.take(24)
  }

  private suspend fun refreshStatusSnapshot(
    isPremium: Boolean = subscriptionManager.entitlement.value.isPremium,
    owner: String = currentOwner,
    today: String = effectiveTodayIso(),
  ) {
    mutex.withLock {
      val prefs = context.dataStore.data.first()
      val storedDate = prefs[DailyLimitPrefKeys.DateKey]
      val storedOwner = prefs[DailyLimitPrefKeys.OwnerKey]
      val activeIds =
        if (storedDate == today && storedOwner == owner) {
          prefs[DailyLimitPrefKeys.SongIdsKey].orEmpty()
        } else {
          emptySet()
        }
      val syncedIds =
        if (!isPremium && owner != "guest") {
          supabaseRepository.syncDailyPlayback(owner, today, activeIds)
        } else {
          activeIds
        }
      if (syncedIds.size > activeIds.size) {
        context.dataStore.edit { editable ->
          editable[DailyLimitPrefKeys.DateKey] = today
          editable[DailyLimitPrefKeys.OwnerKey] = owner
          editable[DailyLimitPrefKeys.SongIdsKey] = syncedIds
          editable[DailyLimitPrefKeys.GuardDigestKey] = computeDigest(owner, today, syncedIds)
        }
      }
      cachedDateIso = today
      cachedSongIds = syncedIds
      _status.value =
        DailyPlaybackLimitStatus(
          isPremium = isPremium,
          songsPlayedToday = syncedIds.size,
          dailyLimit = DAILY_FREE_SONG_LIMIT,
          dateIso = today,
        )
    }
  }

  /**
   * Instant synchronous gate executed BEFORE ExoPlayer transitions or starts audio.
   * Rejects blank IDs once the daily limit has been reached and handles monotonic date bounds.
   */
  fun canStartPlaybackSync(mediaId: String?): Boolean {
    if (subscriptionManager.entitlement.value.isPremium) return true
    val today = effectiveTodayIso()
    val ids = if (cachedDateIso == today) cachedSongIds else emptySet()
    val cleanId = mediaId?.trim()?.takeIf { it.isNotBlank() }
    if (cleanId != null && cleanId in ids) return true
    val allowed = ids.size < DAILY_FREE_SONG_LIMIT
    if (!allowed) {
      val snapshot =
        DailyPlaybackLimitStatus(
          isPremium = false,
          songsPlayedToday = ids.size,
          dailyLimit = DAILY_FREE_SONG_LIMIT,
          dateIso = today,
        )
      _status.value = snapshot
      _limitReachedEvents.tryEmit(snapshot)
    }
    return allowed
  }

  /**
   * Returns true if playback for [mediaId] is permitted under the user's plan, or false if the
   * non-premium 5-songs/day limit has already been consumed by other tracks today.
   *
   * Note: replays of an already-counted [mediaId] on the same day never consume another slot.
   */
  suspend fun tryAcquirePlaybackSlot(
    mediaId: String?,
    todayIso: String = effectiveTodayIso(),
  ): Boolean {
    if (subscriptionManager.entitlement.value.isPremium) {
      if (!_status.value.isPremium) {
        _status.value = _status.value.copy(isPremium = true, dateIso = todayIso)
      }
      return true
    }

    val cleanId = mediaId?.trim()?.takeIf { it.isNotBlank() }
    if (cleanId == null) {
      return canStartPlaybackSync(null)
    }

    return mutex.withLock {
      val owner = currentOwner
      val prefs = context.dataStore.data.first()
      val storedDate = prefs[DailyLimitPrefKeys.DateKey]
      val storedOwner = prefs[DailyLimitPrefKeys.OwnerKey]
      val currentSet =
        if (storedDate == todayIso && storedOwner == owner) {
          prefs[DailyLimitPrefKeys.SongIdsKey].orEmpty()
        } else {
          if (cachedDateIso == todayIso) cachedSongIds else emptySet()
        }

      cachedDateIso = todayIso
      cachedSongIds = currentSet

      if (cleanId in currentSet) {
        _status.value =
          DailyPlaybackLimitStatus(
            isPremium = false,
            songsPlayedToday = currentSet.size,
            dailyLimit = DAILY_FREE_SONG_LIMIT,
            dateIso = todayIso,
          )
        return@withLock true
      }

      if (currentSet.size >= DAILY_FREE_SONG_LIMIT) {
        val snapshot =
          DailyPlaybackLimitStatus(
            isPremium = false,
            songsPlayedToday = currentSet.size,
            dailyLimit = DAILY_FREE_SONG_LIMIT,
            dateIso = todayIso,
          )
        _status.value = snapshot
        _limitReachedEvents.tryEmit(snapshot)
        return@withLock false
      }

      val nextSet = currentSet + cleanId
      cachedSongIds = nextSet
      context.dataStore.edit { editable ->
        editable[DailyLimitPrefKeys.DateKey] = todayIso
        editable[DailyLimitPrefKeys.OwnerKey] = owner
        editable[DailyLimitPrefKeys.SongIdsKey] = nextSet
        editable[DailyLimitPrefKeys.GuardDigestKey] = computeDigest(owner, todayIso, nextSet)
      }
      if (owner != "guest") {
        scope.launch {
          supabaseRepository.syncDailyPlayback(owner, todayIso, nextSet)
        }
      }
      _status.value =
        DailyPlaybackLimitStatus(
          isPremium = false,
          songsPlayedToday = nextSet.size,
          dailyLimit = DAILY_FREE_SONG_LIMIT,
          dateIso = todayIso,
        )
      true
    }
  }

  fun notifyLimitPrompt() {
    _limitReachedEvents.tryEmit(_status.value)
  }
}
