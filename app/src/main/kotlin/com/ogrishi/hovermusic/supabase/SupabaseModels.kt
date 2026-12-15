package com.ogrishi.hovermusic.supabase

import android.os.Build
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.ogrishi.hovermusic.BuildConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object SupabasePreferences {
  val InstallationDeviceIdKey = stringPreferencesKey("supabase_installation_device_id")
  val RecordedDownloadVersionCodeKey = intPreferencesKey("supabase_recorded_download_version_code")
  val DismissedBroadcastIdsKey = stringSetPreferencesKey("supabase_dismissed_broadcast_ids")
  val NotifiedBroadcastIdsKey = stringSetPreferencesKey("supabase_notified_broadcast_ids")
  val PostLoginOfferShownUidsKey = stringSetPreferencesKey("hover_post_login_offer_shown_uids")
  val ExpiringAlertShownKeys = stringSetPreferencesKey("hover_sub_expiring_alert_keys")
  val CachedCustomAvatarUrlKey = stringPreferencesKey("supabase_cached_custom_avatar_url")
}

data class SupabaseConfig(
  val baseUrl: String = BuildConfig.SUPABASE_URL.ifBlank { "https://sdawgpshvjneofodcwxn.supabase.co" },
  val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.ifBlank { "sb_publishable_nZ0Br2Bom4zmUCnzaFc9rA_OFpQlyoU" },
) {
  private val normalizedBaseUrl: String = baseUrl.trim().trimEnd('/')
  private val cleanAnonKey: String = anonKey.trim()

  val isConfigured: Boolean
    get() = normalizedBaseUrl.startsWith("https://") && cleanAnonKey.isNotBlank()

  fun restUrl(tablePath: String): String =
    "$normalizedBaseUrl/rest/v1/${tablePath.trimStart('/')}"

  fun rpcUrl(functionName: String): String =
    "$normalizedBaseUrl/rest/v1/rpc/${functionName.trim()}"

  fun storageUploadUrl(bucket: String, objectPath: String): String =
    "$normalizedBaseUrl/storage/v1/object/${bucket.trim('/')}/${objectPath.trimStart('/')}"

  fun storagePublicUrl(bucket: String, objectPath: String): String =
    "$normalizedBaseUrl/storage/v1/object/public/${bucket.trim('/')}/${objectPath.trimStart('/')}"

  fun realtimeWebSocketUrl(): String {
    val wsBase =
      when {
        normalizedBaseUrl.startsWith("https://") ->
          "wss://" + normalizedBaseUrl.removePrefix("https://")
        normalizedBaseUrl.startsWith("http://") ->
          "ws://" + normalizedBaseUrl.removePrefix("http://")
        else -> normalizedBaseUrl
      }.trimEnd('/')
    return "$wsBase/realtime/v1/websocket?apikey=$cleanAnonKey&vsn=1.0.0"
  }
}

data class HoverDeviceSnapshot(
  val deviceId: String,
  val deviceName: String,
  val manufacturer: String,
  val brand: String,
  val model: String,
  val androidVersion: String,
  val sdkInt: Int,
  val appVersionName: String,
  val appVersionCode: Int,
)

object HoverDeviceInfoBuilder {
  fun build(deviceId: String): HoverDeviceSnapshot {
    val manufacturer = Build.MANUFACTURER.orEmpty().trim()
    val brand = Build.BRAND.orEmpty().trim()
    val model = Build.MODEL.orEmpty().trim()
    val readableName =
      buildString {
        if (manufacturer.isNotBlank() && !model.startsWith(manufacturer, ignoreCase = true)) {
          append(manufacturer.replaceFirstChar { it.uppercaseChar() })
          append(' ')
        }
        append(model.ifBlank { brand.ifBlank { "Android Device" } })
      }.trim()

    return HoverDeviceSnapshot(
      deviceId = deviceId,
      deviceName = readableName.ifBlank { "Android Device" },
      manufacturer = manufacturer,
      brand = brand,
      model = model,
      androidVersion = Build.VERSION.RELEASE.orEmpty().ifBlank { "Android" },
      sdkInt = Build.VERSION.SDK_INT,
      appVersionName = BuildConfig.VERSION_NAME,
      appVersionCode = BuildConfig.VERSION_CODE,
    )
  }
}

@Serializable
data class UpsertUserAndDeviceRequest(
  @SerialName("p_user_id") val userId: String,
  @SerialName("p_username") val username: String,
  @SerialName("p_display_name") val displayName: String,
  @SerialName("p_email") val email: String,
  @SerialName("p_avatar_url") val avatarUrl: String,
  @SerialName("p_auth_provider") val authProvider: String,
  @SerialName("p_device_id") val deviceId: String,
  @SerialName("p_device_name") val deviceName: String,
  @SerialName("p_manufacturer") val manufacturer: String,
  @SerialName("p_brand") val brand: String,
  @SerialName("p_model") val model: String,
  @SerialName("p_android_version") val androidVersion: String,
  @SerialName("p_sdk_int") val sdkInt: Int,
  @SerialName("p_app_version_name") val appVersionName: String,
  @SerialName("p_app_version_code") val appVersionCode: Int,
)

@Serializable
data class UpsertUserAndDeviceResponse(
  @SerialName("user_id") val userId: String = "",
  val username: String = "",
  @SerialName("avatar_url") val avatarUrl: String = "",
)

@Serializable
data class UpdateAvatarUrlRequest(
  @SerialName("p_user_id") val userId: String,
  @SerialName("p_avatar_url") val avatarUrl: String,
)

@Serializable
data class GetUserDevicesRequest(
  @SerialName("p_user_id") val userId: String,
)

@Serializable
data class UserDeviceDto(
  val id: String = "",
  @SerialName("device_id") val deviceId: String = "",
  @SerialName("device_name") val deviceName: String = "",
  val manufacturer: String = "",
  val brand: String = "",
  val model: String = "",
  @SerialName("android_version") val androidVersion: String = "",
  @SerialName("sdk_int") val sdkInt: Int = 0,
  @SerialName("app_version_name") val appVersionName: String = "",
  @SerialName("app_version_code") val appVersionCode: Int = 0,
  @SerialName("last_seen_at") val lastSeenAt: String = "",
)

@Serializable
data class RecordAppDownloadRequest(
  @SerialName("p_channel") val channel: String = "stable",
  @SerialName("p_version_code") val versionCode: Int,
  @SerialName("p_version_name") val versionName: String,
  @SerialName("p_device_id") val deviceId: String? = null,
  @SerialName("p_user_id") val userId: String? = null,
)

@Serializable
data class PublicDownloadStatsDto(
  @SerialName("total_downloads") val totalDownloads: Long = 0L,
  @SerialName("stable_downloads") val stableDownloads: Long = 0L,
  @SerialName("total_users") val totalUsers: Long = 0L,
  @SerialName("active_devices") val activeDevices: Long = 0L,
  @SerialName("latest_version") val latestVersion: String? = null,
)

@Serializable
data class ListenTogetherChatMessageDto(
  val id: String = "",
  @SerialName("client_msg_id") val clientMsgId: String = "",
  @SerialName("room_code") val roomCode: String = "",
  @SerialName("user_id") val userId: String = "",
  val username: String = "",
  @SerialName("avatar_url") val avatarUrl: String = "",
  val message: String = "",
  @SerialName("reply_to_username") val replyToUsername: String? = null,
  @SerialName("reply_to_message") val replyToMessage: String? = null,
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class ListenTogetherChatInsertDto(
  @SerialName("client_msg_id") val clientMsgId: String,
  @SerialName("room_code") val roomCode: String,
  @SerialName("user_id") val userId: String,
  val username: String,
  @SerialName("avatar_url") val avatarUrl: String = "",
  val message: String,
  @SerialName("reply_to_username") val replyToUsername: String? = null,
  @SerialName("reply_to_message") val replyToMessage: String? = null,
)

@Serializable
data class AppBroadcastDto(
  val id: String = "",
  val title: String = "",
  val message: String = "",
  val kind: String = "announcement",
  @SerialName("action_label") val actionLabel: String? = null,
  @SerialName("action_url") val actionUrl: String? = null,
  @SerialName("image_url") val imageUrl: String? = null,
  @SerialName("is_active") val isActive: Boolean = true,
  @SerialName("min_version_code") val minVersionCode: Int = 0,
  @SerialName("max_version_code") val maxVersionCode: Int? = null,
  @SerialName("created_by") val createdBy: String = "OG RISHI",
  @SerialName("created_at") val createdAt: String = "",
  @SerialName("expires_at") val expiresAt: String? = null,
)

@Serializable
data class DismissBroadcastRequest(
  @SerialName("p_broadcast_id") val broadcastId: String,
  @SerialName("p_device_id") val deviceId: String,
  @SerialName("p_user_id") val userId: String? = null,
)

@Serializable
data class SharedPlaylistTrackDto(
  val id: String,
  val title: String,
  val artist: String = "",
  val durationSec: Int = 0,
  val thumbnailUrl: String? = null,
)

@Serializable
data class CreateSharedPlaylistRequest(
  @SerialName("p_share_id") val shareId: String,
  @SerialName("p_title") val title: String,
  @SerialName("p_creator_name") val creatorName: String = "Hover Listener",
  @SerialName("p_creator_user_id") val creatorUserId: String? = null,
  @SerialName("p_tracks") val tracks: List<SharedPlaylistTrackDto>,
)

@Serializable
data class SharedPlaylistDto(
  @SerialName("share_id") val shareId: String = "",
  val title: String = "Hover Playlist",
  @SerialName("creator_name") val creatorName: String = "Hover Listener",
  val tracks: List<SharedPlaylistTrackDto> = emptyList(),
  @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class GetSharedPlaylistRequest(
  @SerialName("p_share_id") val shareId: String,
)

@Serializable
data class SyncDailyPlaybackRequest(
  @SerialName("p_user_key") val userKey: String,
  @SerialName("p_day_iso") val dayIso: String,
  @SerialName("p_song_ids") val songIds: List<String>,
)
