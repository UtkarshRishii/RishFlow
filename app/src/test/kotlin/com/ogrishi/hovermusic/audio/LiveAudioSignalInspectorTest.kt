package com.ogrishi.hovermusic.audio

import com.ogrishi.hovermusic.db.entities.FormatEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveAudioSignalInspectorTest {

  @Test
  fun formatCodecSummary_handlesNull() {
    assertEquals("Adaptive Audio Stream", LiveAudioSignalInspector.formatCodecSummary(null))
  }

  @Test
  fun formatCodecSummary_formatsOpusBitrateAndSampleRate() {
    val entity =
      FormatEntity(
        id = "song_1",
        itag = 251,
        mimeType = "audio/webm; codecs=\"opus\"",
        codecs = "opus",
        bitrate = 160_000,
        sampleRate = 48_000,
        contentLength = 4_200_000L,
        loudnessDb = -2.5,
        playbackUrl = null,
      )
    assertEquals("OPUS • 160 kbps • 48 kHz", LiveAudioSignalInspector.formatCodecSummary(entity))
  }

  @Test
  fun formatCodecSummary_formatsFlacHiRes() {
    val entity =
      FormatEntity(
        id = "song_2",
        itag = 0,
        mimeType = "audio/flac",
        codecs = "flac",
        bitrate = 920_000,
        sampleRate = 96_000,
        contentLength = 25_000_000L,
        loudnessDb = -1.2,
        playbackUrl = null,
      )
    assertEquals("FLAC • 920 kbps • 96 kHz", LiveAudioSignalInspector.formatCodecSummary(entity))
  }
}
