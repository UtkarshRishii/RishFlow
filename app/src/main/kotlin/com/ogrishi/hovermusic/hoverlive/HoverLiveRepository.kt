package com.ogrishi.hovermusic.hoverlive

import android.content.Context
import android.content.SharedPreferences
import androidx.media3.common.Player
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@EntryPoint
@InstallIn(SingletonComponent::class)
interface HoverLiveEntryPoint {
  fun hoverLiveRepository(): HoverLiveRepository
}

/**
 * Single source of truth for Hover Live playback state across the in-app Hover Live preview,
 * MediaSession synchronization, and Hover Home-Screen Widgets. Never creates a second player.
 */
@Singleton
class HoverLiveRepository
@Inject
constructor(
  @ApplicationContext context: Context,
) {
  private companion object {
    const val PREFS_NAME = "hover_live_widget_state"
    const val KEY_MEDIA_ID = "media_id"
    const val KEY_TITLE = "title"
    const val KEY_ARTIST = "artist"
    const val KEY_ALBUM = "album"
    const val KEY_ARTWORK_URI = "artwork_uri"
    const val KEY_DURATION_MS = "duration_ms"
    const val KEY_POSITION_MS = "position_ms"
    const val KEY_LIKED = "liked"
    const val KEY_SHUFFLE = "shuffle"
    const val KEY_REPEAT_MODE = "repeat_mode"
    const val KEY_HAS_ACTIVE = "has_active"
  }

  private val prefs: SharedPreferences =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _snapshot = MutableStateFlow(restorePersistedIdleSnapshot())
  val snapshot: StateFlow<HoverLiveSnapshot> = _snapshot.asStateFlow()

  private var lastPersistAtMs = 0L

  private fun restorePersistedIdleSnapshot(): HoverLiveSnapshot {
    val hasActive = prefs.getBoolean(KEY_HAS_ACTIVE, false)
    if (!hasActive) return HoverLiveSnapshot()
    val savedTitle = prefs.getString(KEY_TITLE, null)?.takeIf { it.isNotBlank() }
    val savedArtist = prefs.getString(KEY_ARTIST, null)?.takeIf { it.isNotBlank() }
    if (savedTitle == null) return HoverLiveSnapshot()
    return HoverLiveSnapshot(
      mediaId = prefs.getString(KEY_MEDIA_ID, null),
      title = savedTitle,
      artist = savedArtist ?: "Tap to resume in Hover Music",
      album = prefs.getString(KEY_ALBUM, null),
      artworkUri = prefs.getString(KEY_ARTWORK_URI, null),
      isPlaying = false,
      stage = HoverPlaybackStage.PAUSED,
      durationMs = prefs.getLong(KEY_DURATION_MS, 0L).coerceAtLeast(0L),
      positionMs = prefs.getLong(KEY_POSITION_MS, 0L).coerceAtLeast(0L),
      isLiked = prefs.getBoolean(KEY_LIKED, false),
      shuffleEnabled = prefs.getBoolean(KEY_SHUFFLE, false),
      repeatMode = prefs.getInt(KEY_REPEAT_MODE, Player.REPEAT_MODE_OFF),
      hasActiveTrack = true,
    )
  }

  fun publishState(next: HoverLiveSnapshot, forcePersist: Boolean = false) {
    // Safety invariant: never display a false Playing state when idle/ended/error/empty
    val sanitizedPlaying =
      next.isPlaying &&
        next.hasActiveTrack &&
        next.stage != HoverPlaybackStage.IDLE &&
        next.stage != HoverPlaybackStage.ENDED &&
        next.stage != HoverPlaybackStage.ERROR
    val normalized = next.copy(isPlaying = sanitizedPlaying)
    _snapshot.value = normalized

    val now = System.currentTimeMillis()
    if (forcePersist || now - lastPersistAtMs >= 2_500L || !normalized.isPlaying) {
      lastPersistAtMs = now
      prefs
        .edit()
        .putString(KEY_MEDIA_ID, normalized.mediaId)
        .putString(KEY_TITLE, if (normalized.hasActiveTrack) normalized.title else null)
        .putString(KEY_ARTIST, if (normalized.hasActiveTrack) normalized.artist else null)
        .putString(KEY_ALBUM, normalized.album)
        .putString(KEY_ARTWORK_URI, normalized.artworkUri)
        .putLong(KEY_DURATION_MS, normalized.durationMs)
        .putLong(KEY_POSITION_MS, normalized.positionMs)
        .putBoolean(KEY_LIKED, normalized.isLiked)
        .putBoolean(KEY_SHUFFLE, normalized.shuffleEnabled)
        .putInt(KEY_REPEAT_MODE, normalized.repeatMode)
        .putBoolean(KEY_HAS_ACTIVE, normalized.hasActiveTrack)
        .apply()
    }
  }

  fun clearToNothingPlaying() {
    val idle = HoverLiveSnapshot()
    _snapshot.value = idle
    prefs.edit().clear().apply()
  }
}
