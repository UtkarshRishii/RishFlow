package echo.music.iad1tya.utils

import android.content.Context
import android.net.ConnectivityManager
import androidx.test.core.app.ApplicationProvider
import com.music.innertube.models.ResponseContext
import com.music.innertube.models.response.PlayerResponse
import echo.music.iad1tya.constants.AudioQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE)
class YTPlayerUtilsTest {

  private fun format(
    itag: Int,
    bitrate: Int,
    mimeType: String = "audio/webm; codecs=\"opus\"",
    url: String? = "https://example.com/stream/$itag",
    signatureCipher: String? = null,
    isAutoDubbed: Boolean? = null,
  ) =
    PlayerResponse.StreamingData.Format(
      itag = itag,
      url = url,
      mimeType = mimeType,
      bitrate = bitrate,
      width = null,
      height = null,
      contentLength = 1_000_000L,
      quality = "tiny",
      fps = null,
      qualityLabel = null,
      averageBitrate = bitrate,
      audioQuality = null,
      approxDurationMs = null,
      audioSampleRate = 48_000,
      audioChannels = 2,
      loudnessDb = null,
      lastModified = null,
      signatureCipher = signatureCipher,
      cipher = null,
      audioTrack = isAutoDubbed?.let { PlayerResponse.StreamingData.Format.AudioTrack(null, null, it) },
    )

  private fun responseWith(formats: List<PlayerResponse.StreamingData.Format>) =
    PlayerResponse(
      responseContext = ResponseContext(visitorData = null, serviceTrackingParams = null),
      playabilityStatus = PlayerResponse.PlayabilityStatus(status = "OK", reason = null),
      playerConfig = null,
      streamingData =
        PlayerResponse.StreamingData(
          formats = null,
          adaptiveFormats = formats,
          expiresInSeconds = 21_600,
        ),
      videoDetails = null,
      playbackTracking = null,
    )

  private fun connectivityManager(): ConnectivityManager =
    ApplicationProvider.getApplicationContext<Context>()
      .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  @Test
  fun findFormatSkipsBareSabrOnlyFormats() {
    val sabrBare = format(itag = 251, bitrate = 160_000, url = null, signatureCipher = null)
    val playable = format(itag = 140, bitrate = 128_000, mimeType = "audio/mp4")
    val selected =
      YTPlayerUtils.findFormat(
        responseWith(listOf(sabrBare, playable)),
        AudioQuality.HIGH,
        connectivityManager(),
      )
    assertNotNull(selected)
    assertEquals(140, selected?.itag)
  }

  @Test
  fun findFormatReturnsNullWhenOnlySabrFormatsExist() {
    val sabrBare = format(itag = 251, bitrate = 160_000, url = null, signatureCipher = null)
    val selected =
      YTPlayerUtils.findFormat(
        responseWith(listOf(sabrBare)),
        AudioQuality.HIGH,
        connectivityManager(),
      )
    assertNull(selected)
  }

  @Test
  fun findFormatRespectsLowAndHighAudioQuality() {
    val low = format(itag = 249, bitrate = 50_000)
    val high = format(itag = 251, bitrate = 160_000)
    val resp = responseWith(listOf(low, high))
    val cm = connectivityManager()

    assertEquals(249, YTPlayerUtils.findFormat(resp, AudioQuality.LOW, cm)?.itag)
    assertEquals(251, YTPlayerUtils.findFormat(resp, AudioQuality.HIGH, cm)?.itag)
  }

  @Test
  fun appendQueryParamIfMissingDoesNotDuplicatePot() {
    val base = "https://rr1.googlevideo.com/videoplayback?itag=251"
    val added = YTPlayerUtils.appendQueryParamIfMissing(base, "pot", "abc+def")
    assertTrue(added.contains("&pot=abc%2Bdef"))

    val untouched = YTPlayerUtils.appendQueryParamIfMissing(added, "pot", "other")
    assertEquals(added, untouched)
  }

  @Test
  fun computeExpiresInSecondsUsesExpireParamOrFallback() {
    val futureExpire = (System.currentTimeMillis() / 1000L) + 3600L
    val url = "https://rr1.googlevideo.com/videoplayback?expire=$futureExpire&itag=251"
    val ttl = YTPlayerUtils.computeExpiresInSeconds(url, 21_600)
    assertTrue(ttl in 3500..3610)
    assertEquals(21_600, YTPlayerUtils.computeExpiresInSeconds("https://example.com/a", null))
  }
}
