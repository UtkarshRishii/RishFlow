package com.ogrishi.hovermusic.hoverlive

import androidx.media3.common.Player
import com.ogrishi.hovermusic.widget.hover.HoverWidgetActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoverLiveAndWidgetsTest {

  @Test
  fun resolveStage_mapsAllMedia3PlaybackStatesAccurately() {
    assertEquals(
      HoverPlaybackStage.ERROR,
      HoverLiveSnapshot.resolveStage(
        playbackState = Player.STATE_READY,
        playWhenReady = true,
        isPlaying = true,
        hasError = true,
        hasMediaItem = true,
      ),
    )
    assertEquals(
      HoverPlaybackStage.IDLE,
      HoverLiveSnapshot.resolveStage(
        playbackState = Player.STATE_IDLE,
        playWhenReady = false,
        isPlaying = false,
        hasError = false,
        hasMediaItem = false,
      ),
    )
    assertEquals(
      HoverPlaybackStage.BUFFERING,
      HoverLiveSnapshot.resolveStage(
        playbackState = Player.STATE_BUFFERING,
        playWhenReady = true,
        isPlaying = false,
        hasError = false,
        hasMediaItem = true,
      ),
    )
    assertEquals(
      HoverPlaybackStage.PLAYING,
      HoverLiveSnapshot.resolveStage(
        playbackState = Player.STATE_READY,
        playWhenReady = true,
        isPlaying = true,
        hasError = false,
        hasMediaItem = true,
      ),
    )
    assertEquals(
      HoverPlaybackStage.PAUSED,
      HoverLiveSnapshot.resolveStage(
        playbackState = Player.STATE_READY,
        playWhenReady = false,
        isPlaying = false,
        hasError = false,
        hasMediaItem = true,
      ),
    )
    assertEquals(
      HoverPlaybackStage.ENDED,
      HoverLiveSnapshot.resolveStage(
        playbackState = Player.STATE_ENDED,
        playWhenReady = true,
        isPlaying = false,
        hasError = false,
        hasMediaItem = true,
      ),
    )
  }

  @Test
  fun snapshot_progressPercentAndBoundsStayValid() {
    val half = HoverLiveSnapshot(durationMs = 200_000L, positionMs = 100_000L)
    assertEquals(500, half.progressPercent)
    assertEquals(0.5f, half.progressFraction, 0.001f)

    val empty = HoverLiveSnapshot(durationMs = 0L, positionMs = 5_000L)
    assertEquals(0, empty.progressPercent)
    assertEquals("Nothing playing", empty.title)
    assertFalse(empty.hasActiveTrack)
  }

  @Test
  fun widgetActions_useOfficialHoverMusicNamespace() {
    assertTrue(HoverWidgetActions.ACTION_PLAY_PAUSE.startsWith("com.ogrishi.hovermusic.widget."))
    assertTrue(HoverWidgetActions.ACTION_NEXT.startsWith("com.ogrishi.hovermusic.widget."))
    assertTrue(HoverWidgetActions.ACTION_PREVIOUS.startsWith("com.ogrishi.hovermusic.widget."))
    assertTrue(HoverWidgetActions.ACTION_SHUFFLE.startsWith("com.ogrishi.hovermusic.widget."))
    assertTrue(HoverWidgetActions.ACTION_REPEAT.startsWith("com.ogrishi.hovermusic.widget."))
    assertTrue(HoverWidgetActions.ACTION_LIKE.startsWith("com.ogrishi.hovermusic.widget."))
  }
}
