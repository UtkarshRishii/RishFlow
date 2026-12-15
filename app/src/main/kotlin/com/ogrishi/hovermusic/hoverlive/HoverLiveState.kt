package com.ogrishi.hovermusic.hoverlive

import androidx.media3.common.Player

enum class HoverPlaybackStage {
  IDLE,
  BUFFERING,
  READY,
  PLAYING,
  PAUSED,
  ENDED,
  ERROR,
}

data class HoverLiveSnapshot(
  val mediaId: String? = null,
  val title: String = "Nothing playing",
  val artist: String = "Tap to open Hover Music",
  val album: String? = null,
  val artworkUri: String? = null,
  val isPlaying: Boolean = false,
  val stage: HoverPlaybackStage = HoverPlaybackStage.IDLE,
  val durationMs: Long = 0L,
  val positionMs: Long = 0L,
  val bufferedPositionMs: Long = 0L,
  val isLiked: Boolean = false,
  val shuffleEnabled: Boolean = false,
  val repeatMode: Int = Player.REPEAT_MODE_OFF,
  val hasPrevious: Boolean = false,
  val hasNext: Boolean = false,
  val hasActiveTrack: Boolean = false,
  val errorMessage: String? = null,
  val updatedAtMs: Long = System.currentTimeMillis(),
) {
  val progressFraction: Float
    get() =
      if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
      } else {
        0f
      }

  val progressPercent: Int
    get() = (progressFraction * 1000f).toInt().coerceIn(0, 1000)

  companion object {
    fun resolveStage(
      playbackState: Int,
      playWhenReady: Boolean,
      isPlaying: Boolean,
      hasError: Boolean,
      hasMediaItem: Boolean,
    ): HoverPlaybackStage =
      when {
        hasError -> HoverPlaybackStage.ERROR
        !hasMediaItem || playbackState == Player.STATE_IDLE -> HoverPlaybackStage.IDLE
        playbackState == Player.STATE_ENDED -> HoverPlaybackStage.ENDED
        playbackState == Player.STATE_BUFFERING -> HoverPlaybackStage.BUFFERING
        isPlaying -> HoverPlaybackStage.PLAYING
        playWhenReady -> HoverPlaybackStage.READY
        else -> HoverPlaybackStage.PAUSED
      }
  }
}
