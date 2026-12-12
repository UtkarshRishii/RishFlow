/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package echo.music.iad1tya.utils

import android.net.ConnectivityManager
import android.net.Uri
import com.music.innertube.NewPipeExtractor
import com.music.innertube.YouTube
import com.music.innertube.models.YouTubeClient
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_CREATOR
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_NO_SDK
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_VR_1_43_32
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_VR_1_65_10
import com.music.innertube.models.YouTubeClient.Companion.IOS
import com.music.innertube.models.YouTubeClient.Companion.IPADOS
import com.music.innertube.models.YouTubeClient.Companion.MOBILE
import com.music.innertube.models.YouTubeClient.Companion.TVHTML5
import com.music.innertube.models.YouTubeClient.Companion.VISIONOS
import com.music.innertube.models.YouTubeClient.Companion.WEB_CREATOR
import com.music.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.music.innertube.models.response.PlayerResponse
import echo.music.iad1tya.constants.AudioQuality
import echo.music.iad1tya.constants.PlaybackEngine
import echo.music.iad1tya.utils.cipher.CipherDeobfuscator
import echo.music.iad1tya.utils.potoken.PoTokenGenerator
import echo.music.iad1tya.utils.potoken.PoTokenResult
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import timber.log.Timber

object YTPlayerUtils {
  private val extractionMutex = Mutex()
  private const val logTag = "YTPlayerUtils"
  private const val TAG = "YTPlayerUtils"

  /**
   * Which stream resolution engine to prefer.
   * - POTOKEN: Use Meld's PoToken + CipherDeobfuscator (default, most reliable)
   * - BRAVEPIPE: Use NewPipeExtractor (BravePipe) as primary
   * - AUTO: Try PoToken first, fall back to BravePipe automatically
   */
  @Volatile var forceOpusEnabled: Boolean = false

  @Volatile
  var playbackEngine: echo.music.iad1tya.constants.PlaybackEngine =
    echo.music.iad1tya.constants.PlaybackEngine.AUTO

  private val httpClient =
    OkHttpClient.Builder()
      .proxy(YouTube.proxy)
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .build()

  private val poTokenGenerator = PoTokenGenerator()

  fun initialize() {
    poTokenGenerator.initialize()
  }

  /**
   * Size of the first media chunk ExoPlayer requests. Must stay in sync with
   * `MusicService.CHUNK_LENGTH`; kept as a local copy so this object does not have to depend on the
   * playback service. Used by [validateStatus] so the probe and the real request match.
   */
  private const val VALIDATION_CHUNK_LENGTH = 512 * 1024L

  /**
   * Compact, redacted description of a googlevideo stream URL, for logging.
   *
   * User-supplied logcats for the 403 / IO_UNSPECIFIED reports contained **no stream URL at all** —
   * zero occurrences of `googlevideo`, `expire=`, `itag=` or `pot=` across 32k lines — so every
   * conclusion had to be inferred from mime and bitrate. These are the parameters that actually
   * decide whether the CDN serves the stream. Signature material (`sig`, `signature`, `sparams`) is
   * never printed, and `pot`/`n` are reduced to presence and length.
   */
  private fun describeStreamUrl(url: String): String =
    try {
      val uri = Uri.parse(url)
      val expire = uri.getQueryParameter("expire")?.toLongOrNull()
      val nowSec = System.currentTimeMillis() / 1000
      buildString {
        append("host=").append(uri.host ?: "?")
        append(" itag=").append(uri.getQueryParameter("itag") ?: "-")
        append(" mime=").append(uri.getQueryParameter("mime") ?: "-")
        append(" c=").append(uri.getQueryParameter("c") ?: "-")
        append(" expire=").append(expire ?: "-")
        if (expire != null) append("(in ").append(expire - nowSec).append("s)")
        append(" hasPot=").append(uri.getQueryParameter("pot") != null)
        append(" nLen=").append(uri.getQueryParameter("n")?.length ?: -1)
        append(" cpn=").append(uri.getQueryParameter("cpn") ?: "-")
        append(" lmt=").append(uri.getQueryParameter("lmt") ?: "-")
        append(" sabr=").append(uri.getQueryParameter("sabr") ?: "-")
        append(" clen=").append(uri.getQueryParameter("clen") ?: "-")
      }
    } catch (e: Exception) {
      "unparseable url (${e.javaClass.simpleName})"
    }

  /**
   * Everything about a `/player` response that decides whether it can produce a playable stream.
   *
   * `urls`/`ciphers`/`bare` is the key triple: a format carrying neither a `url` nor a
   * `signatureCipher` means YouTube served a **SABR-only** response for that client, which this app
   * cannot use at all. Distinguishing that from "no suitable format" and from "playability not OK"
   * is the difference between three completely different bugs.
   */
  private fun describeResponse(client: YouTubeClient, response: PlayerResponse?): String =
    try {
      if (response == null) {
        Fix403.kv("client" to client.clientName, "response" to "NULL(requestFailed)")
      } else {
        val adaptive = response.streamingData?.adaptiveFormats.orEmpty()
        val audio = adaptive.filter { it.isAudio }
        Fix403.kv(
          "client" to client.clientName,
          "clientVersion" to client.clientVersion,
          "status" to response.playabilityStatus.status,
          "reason" to response.playabilityStatus.reason,
          "hasStreamingData" to (response.streamingData != null),
          "expiresInSeconds" to response.streamingData?.expiresInSeconds,
          "adaptiveFormats" to adaptive.size,
          "audioFormats" to audio.size,
          "urls" to adaptive.count { !it.url.isNullOrEmpty() },
          "ciphers" to
            adaptive.count { !it.signatureCipher.isNullOrEmpty() || !it.cipher.isNullOrEmpty() },
          // Neither url nor cipher => SABR-only response, unusable by this app.
          "bare" to
            adaptive.count {
              it.url.isNullOrEmpty() &&
                it.signatureCipher.isNullOrEmpty() &&
                it.cipher.isNullOrEmpty()
            },
          "audioItags" to audio.joinToString("/") { it.itag.toString() }.ifEmpty { "-" },
          "musicVideoType" to response.videoDetails?.musicVideoType,
          "title" to response.videoDetails?.title,
        )
      }
    } catch (e: Exception) {
      "describeResponse failed (${e.javaClass.simpleName}: ${e.message})"
    }

  private val MAIN_CLIENT: YouTubeClient = WEB_REMIX

  /**
   * Ordered by *measured* ability to serve a whole file, not by theory.
   *
   * The decisive measurement: an IOS/IPADOS/ANDROID_VR(old) stream URL is a **~1 MiB preview**.
   * googlevideo serves a fixed byte prefix and answers 403 to everything past it — an offset-based
   * cap, binary-searched to the byte and stable across independent resolves:
   * ```
   * videoId       itag 251 last readable byte   = seconds of audio
   * Rr1Cdli5nE8   1040807                         ~61 of 268
   * phLb_SoPBlA   1049091                         ~61 of 274
   * UbX5Yns8fHk   1019638                         ~67 of 159
   * ```
   *
   * It is not request-count, not rate, not expiry: a fresh URL asked for `bytes=524288-1048575` as
   * its *first* request already 403s, and a range straddling the cap is rejected wholesale. Adding
   * `cpn`/`rn`, the client's own User-Agent, Origin/Referer, `alr`, `ratebypass` or a bogus `pot`
   * changes nothing. This is what produced the field reports of playback dying after 30-90 seconds
   * — ExoPlayer reads ahead, so the 403 lands before the audible stall.
   *
   * VISIONOS is the exception and the reason it now leads: probed on the same three videoIds it
   * read every file start to finish (2.4 / 4.5 / 4.7 MB, 100% 206), survived 51 ranged reads paced
   * over 300 s, and returned 206 for the exact byte offsets that 403 in production.
   *
   * IOS/IPADOS are kept at the tail deliberately — upstream deleted them, but a 1 MiB preview still
   * beats no stream at all if everything above fails. They must never be reached while a client
   * above them can serve the file.
   */
  private val STREAM_FALLBACK_CLIENTS: Array<YouTubeClient> =
    arrayOf(
      VISIONOS, // only client measured to serve a complete file
      ANDROID_VR_1_65_10, // current yt-dlp/YouTube.js pin; whole-file capable
      TVHTML5,
      ANDROID_VR_1_43_32, // version-gated; kept as the control against 1.65.10
      IPADOS, // ~1 MiB preview only — last resort
      IOS, // ~1 MiB preview only — last resort
      // The only client that answers OK for age-restricted / explicit tracks, because it is the
      // only authenticated one left in the chain. Its formats are always behind the signature
      // cipher, so it only works while PlayerConfigStore has a config for the live player.
      WEB_CREATOR,
    )
  // TVHTML5_SIMPLY_EMBEDDED_PLAYER was here as the login-free age-restriction bypass. It is dead
  // server-side: measured on device across four consecutive cascades and again in isolated probes,
  // it answers `ERROR / "YouTube is no longer supported in this application or device"` every
  // time, with zero formats. Keeping it cost a round trip (~70 ms) on every resolution that had
  // to pass through it and could never succeed. The definition is left in YouTubeClient.

  /**
   * For normal content we skip the MAIN_CLIENT (WEB_REMIX) stream attempt and start at the top of
   * [STREAM_FALLBACK_CLIENTS]. WEB_REMIX returns formats behind YouTube's signature cipher /
   * n-challenge, which can no longer be solved client-side; that attempt lives at `clientIndex ==
   * -1`, not inside the array, so skipping it means starting at index 0. Metadata/history still
   * come from the WEB_REMIX response fetched above.
   *
   * This used to be `indexOf(ANDROID_VR_1_43_32)`, which was index 2 under the old ordering. Under
   * the current ordering that expression resolves to **4**, silently skipping VISIONOS, ANDROID_VR
   * 1.65.10 and both TVHTML5 entries on every normal-content playback — i.e. it would have quietly
   * disabled the entire fix. Pinned to 0 and covered by a unit test.
   */
  private val NORMAL_CONTENT_STREAM_START_INDEX: Int = 0

  /**
   * Privately-owned (uploaded) tracks need TVHTML5. Resolved by identity rather than by a hardcoded
   * index, which under the previous ordering happened to be 1 and would now point at
   * [ANDROID_VR_1_65_10].
   */
  private val PRIVATE_TRACK_STREAM_START_INDEX: Int =
    STREAM_FALLBACK_CLIENTS.indexOf(TVHTML5).takeIf { it >= 0 } ?: 0

  data class PlaybackData(
    val audioConfig: PlayerResponse.PlayerConfig.AudioConfig?,
    val videoDetails: PlayerResponse.VideoDetails?,
    val playbackTracking: PlayerResponse.PlaybackTracking?,
    val format: PlayerResponse.StreamingData.Format,
    val streamUrl: String,
    val streamExpiresInSeconds: Int,
    val headers: Map<String, String>? = null,
  )

  private val PIPED_MIRRORS =
    listOf(
      "https://pipedapi.kavin.rocks",
      "https://pipedapi.adminforge.de",
      "https://api.piped.private.coffee",
    )

  private val AUDIO_ITAGS_HIGH = listOf(251, 774, 141, 250, 140, 249, 139)
  private val AUDIO_ITAGS_LOW = listOf(249, 139, 250, 140, 251, 774, 141)

  /**
   * Custom player response intended to use for playback. Metadata like audioConfig, videoDetails,
   * and playbackTracking are preserved from [MAIN_CLIENT] or the winning fallback client.
   *
   * Resolves across multiple independent extraction tiers so playback recovers automatically if
   * InnerTubeX, remote cipher configs, PoToken generation, or any individual YouTube client fails:
   * - Tier 1: InnerTubeX (honoring [playbackEngine])
   * - Tier 2: Direct multi-client InnerTube `/player` cascade (`VISIONOS`, `ANDROID_VR_1_65_10`,
   *   `ANDROID_NO_SDK`, `ANDROID_CREATOR`, `TVHTML5`, etc.) + `CipherDeobfuscator` / `NewPipe`
   * - Tier 3: BravePipe / NewPipe `StreamInfo` extraction
   * - Tier 4: Emergency Piped API mirrors
   */
  suspend fun playerResponseForPlayback(
    videoId: String,
    playlistId: String? = null,
    audioQuality: AudioQuality,
    connectivityManager: ConnectivityManager,
  ): Result<PlaybackData> = runCatching {
    val reqId = Fix403.nextId("res")
    val engine = playbackEngine
    val visitorData = ensureVisitorData()
    val isLoggedIn = !YouTube.cookie.isNullOrBlank()
    val targetMaxKbps =
      if (isLoggedIn || audioQuality.permitsHigh()) {
        audioQuality.maxKbps.coerceAtMost(320)
      } else {
        audioQuality.maxKbps.coerceAtMost(160)
      }

    Fix403.i(
      reqId,
      "resolve.start",
      Fix403.kv(
        "videoId" to videoId,
        "quality" to audioQuality.name,
        "engine" to engine.name,
        "loggedIn" to isLoggedIn,
        "hasVisitorData" to !visitorData.isNullOrBlank(),
      ),
    )

    val mainResponse =
      runCatching { YouTube.player(videoId, playlistId, client = WEB_REMIX).getOrNull() }.getOrNull()
    val playabilityReason = mainResponse?.playabilityStatus?.reason
    val isAgeRestricted =
      mainResponse?.playabilityStatus?.status == "LOGIN_REQUIRED" ||
        playabilityReason?.contains("age", ignoreCase = true) == true ||
        playabilityReason?.contains("sign in", ignoreCase = true) == true

    if (engine == PlaybackEngine.BRAVEPIPE) {
      resolveViaNewPipe(videoId, audioQuality, mainResponse, reqId)?.let { return@runCatching it }
    } else {
      resolveViaInnerTubeX(videoId, targetMaxKbps, mainResponse, reqId)?.let {
        return@runCatching it
      }
    }

    resolveViaFallbackClients(
        videoId = videoId,
        playlistId = playlistId,
        audioQuality = audioQuality,
        connectivityManager = connectivityManager,
        mainResponse = mainResponse,
        visitorData = visitorData,
        isLoggedIn = isLoggedIn,
        isAgeRestricted = isAgeRestricted,
        reqId = reqId,
      )
      ?.let { return@runCatching it }

    if (engine == PlaybackEngine.BRAVEPIPE) {
      resolveViaInnerTubeX(videoId, targetMaxKbps, mainResponse, reqId)?.let {
        return@runCatching it
      }
    } else {
      resolveViaNewPipe(videoId, audioQuality, mainResponse, reqId)?.let { return@runCatching it }
    }

    resolveViaPiped(videoId, audioQuality, mainResponse, reqId)?.let { return@runCatching it }

    val failureHint = playabilityReason?.takeIf { it.isNotBlank() } ?: "all playback extractors failed"
    throw Exception("Unable to play track ($failureHint)")
  }

  private suspend fun ensureVisitorData(): String? {
    val existing = YouTube.visitorData?.takeIf { it.isNotBlank() && it != "null" }
    if (existing != null) return existing
    return runCatching { YouTube.refreshVisitorData().getOrNull() }
      .getOrNull()
      ?.takeIf { it.isNotBlank() && it != "null" }
  }

  private suspend fun resolveViaInnerTubeX(
    videoId: String,
    targetMaxKbps: Int,
    mainResponse: PlayerResponse?,
    reqId: String,
  ): PlaybackData? {
    val skipProfiles = mutableSetOf<String>()
    repeat(2) { attempt ->
      val extracted =
        try {
          InnerTubeXResolver.extract(
            videoId = videoId,
            maxKbps = targetMaxKbps,
            skipClients = skipProfiles,
            requireM4a = false,
          )
        } catch (e: kotlinx.coroutines.CancellationException) {
          throw e
        } catch (e: Exception) {
          Timber.tag(logTag).w(e, "InnerTubeX attempt ${attempt + 1} failed for $videoId")
          Fix403.fail(reqId, "itx.err", e, "attempt=${attempt + 1}")
          return null
        } ?: return null

      val valid =
        validateStatus(
          url = extracted.url,
          contentLength = extracted.contentLength,
          label = "itx/${extracted.clientName}",
          extraHeaders = extracted.headers,
          includeAuthCookie = false,
        )
      if (!valid) {
        skipProfiles += extracted.profileId
        InnerTubeXResolver.onRefused(extracted.url)
        return@repeat
      }

      val realBitrate = extracted.bitrate ?: (extracted.kbps * 1000).coerceAtLeast(128_000)
      val audioConfig =
        if (extracted.loudnessDb != null || extracted.perceptualLoudnessDb != null) {
          PlayerResponse.PlayerConfig.AudioConfig(
            loudnessDb = extracted.loudnessDb,
            perceptualLoudnessDb = extracted.perceptualLoudnessDb,
          )
        } else {
          mainResponse?.playerConfig?.audioConfig
        }
      return PlaybackData(
        audioConfig = audioConfig,
        videoDetails = mainResponse?.videoDetails,
        playbackTracking = mainResponse?.playbackTracking,
        format =
          PlayerResponse.StreamingData.Format(
            itag = if (extracted.itag > 0) extracted.itag else 251,
            url = extracted.url,
            mimeType = extracted.mimeType.ifBlank { "audio/webm; codecs=\"opus\"" },
            bitrate = realBitrate,
            width = null,
            height = null,
            contentLength = extracted.contentLength,
            quality = if (extracted.kbps >= 240) "high" else "medium",
            fps = null,
            qualityLabel = null,
            averageBitrate = realBitrate,
            audioQuality =
              if (extracted.kbps >= 240) "AUDIO_QUALITY_HIGH" else "AUDIO_QUALITY_MEDIUM",
            approxDurationMs = null,
            audioSampleRate = extracted.sampleRate ?: 48000,
            audioChannels = 2,
            loudnessDb = extracted.loudnessDb,
            lastModified = null,
            signatureCipher = null,
            cipher = null,
            audioTrack = null,
          ),
        streamUrl = extracted.url,
        streamExpiresInSeconds =
          computeExpiresInSeconds(
            extracted.url,
            mainResponse?.streamingData?.expiresInSeconds,
          ),
        headers = extracted.headers,
      )
    }
    return null
  }

  private suspend fun resolveViaFallbackClients(
    videoId: String,
    playlistId: String?,
    audioQuality: AudioQuality,
    connectivityManager: ConnectivityManager,
    mainResponse: PlayerResponse?,
    visitorData: String?,
    isLoggedIn: Boolean,
    isAgeRestricted: Boolean,
    reqId: String,
  ): PlaybackData? {
    val clientChain =
      if (isAgeRestricted && isLoggedIn) {
        listOf(
          WEB_CREATOR,
          TVHTML5,
          ANDROID_CREATOR,
          WEB_REMIX,
          VISIONOS,
          ANDROID_VR_1_65_10,
          ANDROID_NO_SDK,
          ANDROID_VR_1_43_32,
          IPADOS,
          IOS,
        )
      } else {
        listOf(
          VISIONOS,
          ANDROID_VR_1_65_10,
          ANDROID_NO_SDK,
          ANDROID_CREATOR,
          TVHTML5,
          ANDROID_VR_1_43_32,
          IPADOS,
          IOS,
          WEB_CREATOR,
          WEB_REMIX,
        )
      }

    var cachedSts: Int? = null
    var fetchedSts = false
    var cachedPoToken: PoTokenResult? = null
    var fetchedPoToken = false

    for (client in clientChain) {
      if (client.loginRequired && !isLoggedIn) continue

      val sts =
        if (client.useSignatureTimestamp) {
          if (!fetchedSts) {
            fetchedSts = true
            cachedSts =
              runCatching { CipherDeobfuscator.signatureTimestamp() }.getOrNull()
                ?: getSignatureTimestampOrNull(videoId).timestamp
          }
          cachedSts
        } else null

      val poToken =
        if (client.useWebPoTokens && !visitorData.isNullOrBlank()) {
          if (!fetchedPoToken) {
            fetchedPoToken = true
            cachedPoToken =
              runCatching { poTokenGenerator.getWebClientPoToken(videoId, visitorData) }.getOrNull()
          }
          cachedPoToken
        } else null

      val response =
        if (client == WEB_REMIX && mainResponse != null && sts == null && poToken == null &&
          mainResponse.streamingData != null
        ) {
          mainResponse
        } else {
          YouTube.player(
              videoId = videoId,
              playlistId = playlistId,
              client = client,
              signatureTimestamp = sts,
              poToken = poToken?.playerRequestPoToken,
            )
            .getOrNull()
        }

      Fix403.d(reqId, "client.resp", describeResponse(client, response))
      if (response == null || response.streamingData == null) continue
      if (response.playabilityStatus.status != "OK" && response.streamingData?.adaptiveFormats.isNullOrEmpty()) {
        continue
      }

      val format = findFormat(response, audioQuality, connectivityManager) ?: continue
      val resolvedUrl =
        resolveFormatStreamUrl(
          format = format,
          videoId = videoId,
          client = client,
          streamingPoToken = poToken?.streamingDataPoToken,
          skipNewPipe = isAgeRestricted,
        ) ?: continue

      val mediaHeaders = PlayerClient.forStreamUrl(resolvedUrl).mediaHeaders()
      val valid =
        validateStatus(
          url = resolvedUrl,
          contentLength = format.contentLength,
          label = client.clientName,
          extraHeaders = mediaHeaders,
          includeAuthCookie = client.loginSupported && isLoggedIn,
        )
      if (!valid) continue

      return PlaybackData(
        audioConfig = response.playerConfig?.audioConfig ?: mainResponse?.playerConfig?.audioConfig,
        videoDetails = response.videoDetails ?: mainResponse?.videoDetails,
        playbackTracking = response.playbackTracking ?: mainResponse?.playbackTracking,
        format = format,
        streamUrl = resolvedUrl,
        streamExpiresInSeconds =
          computeExpiresInSeconds(resolvedUrl, response.streamingData?.expiresInSeconds),
        headers = mediaHeaders,
      )
    }
    return null
  }

  private suspend fun resolveFormatStreamUrl(
    format: PlayerResponse.StreamingData.Format,
    videoId: String,
    client: YouTubeClient,
    streamingPoToken: String?,
    skipNewPipe: Boolean,
  ): String? {
    val signatureCipher = format.signatureCipher ?: format.cipher
    var url =
      when {
        !format.url.isNullOrEmpty() -> {
          val raw = format.url!!
          if (client.useWebPoTokens) {
            runCatching { CipherDeobfuscator.transformNParamInUrl(raw) }.getOrDefault(raw)
          } else {
            raw
          }
        }
        !signatureCipher.isNullOrEmpty() -> {
          val deciphered =
            runCatching { CipherDeobfuscator.deobfuscateStreamUrl(signatureCipher, videoId) }
              .getOrNull()
          val transformed =
            if (deciphered != null && client.useWebPoTokens) {
              runCatching { CipherDeobfuscator.transformNParamInUrl(deciphered) }.getOrDefault(deciphered)
            } else {
              deciphered
            }
          transformed
            ?: if (!skipNewPipe) {
              extractionMutex.withLock { NewPipeExtractor.getStreamUrl(format, videoId) }
            } else {
              null
            }
        }
        else -> null
      } ?: return null

    if (client.useWebPoTokens && !streamingPoToken.isNullOrBlank()) {
      url = appendQueryParamIfMissing(url, "pot", streamingPoToken)
    }
    return url
  }

  private suspend fun resolveViaNewPipe(
    videoId: String,
    audioQuality: AudioQuality,
    mainResponse: PlayerResponse?,
    reqId: String,
  ): PlaybackData? {
    val streams =
      try {
        extractionMutex.withLock { YouTube.getNewPipeStreamUrls(videoId) }
      } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
      } catch (e: Exception) {
        Timber.tag(logTag).w(e, "NewPipe extraction failed for $videoId")
        Fix403.fail(reqId, "newpipe.err", e)
        return null
      }
    if (streams.isEmpty()) return null

    val itagOrder = if (audioQuality == AudioQuality.LOW) AUDIO_ITAGS_LOW else AUDIO_ITAGS_HIGH
    val audioItags = itagOrder.toSet()
    val orderedCandidates =
      streams
        .filter { it.first in audioItags }
        .sortedBy { itagOrder.indexOf(it.first) } +
        streams.filter { pair ->
          pair.first !in audioItags &&
            mainResponse?.streamingData?.adaptiveFormats?.any { it.itag == pair.first && it.isAudio } ==
              true
        }

    for ((itag, streamUrl) in orderedCandidates) {
      val mediaHeaders = PlayerClient.forStreamUrl(streamUrl).mediaHeaders()
      val matchedFormat =
        mainResponse?.streamingData?.adaptiveFormats?.find { it.itag == itag }
      val contentLength = matchedFormat?.contentLength
      if (!validateStatus(streamUrl, contentLength, "newpipe/itag=$itag", mediaHeaders, false)) {
        continue
      }
      val isM4a = itag in setOf(139, 140, 141)
      val estKbps =
        when (itag) {
          141, 774 -> 256
          251, 140 -> 128
          250 -> 70
          249, 139 -> 48
          else -> 128
        }
      return PlaybackData(
        audioConfig = mainResponse?.playerConfig?.audioConfig,
        videoDetails = mainResponse?.videoDetails,
        playbackTracking = mainResponse?.playbackTracking,
        format =
          matchedFormat
            ?: PlayerResponse.StreamingData.Format(
              itag = itag,
              url = streamUrl,
              mimeType = if (isM4a) "audio/mp4; codecs=\"mp4a.40.2\"" else "audio/webm; codecs=\"opus\"",
              bitrate = estKbps * 1000,
              width = null,
              height = null,
              contentLength = contentLength,
              quality = if (estKbps >= 160) "high" else "medium",
              fps = null,
              qualityLabel = null,
              averageBitrate = estKbps * 1000,
              audioQuality = if (estKbps >= 160) "AUDIO_QUALITY_HIGH" else "AUDIO_QUALITY_MEDIUM",
              approxDurationMs = null,
              audioSampleRate = 48000,
              audioChannels = 2,
              loudnessDb = null,
              lastModified = null,
              signatureCipher = null,
              cipher = null,
              audioTrack = null,
            ),
        streamUrl = streamUrl,
        streamExpiresInSeconds =
          computeExpiresInSeconds(streamUrl, mainResponse?.streamingData?.expiresInSeconds),
        headers = mediaHeaders,
      )
    }
    return null
  }

  private fun resolveViaPiped(
    videoId: String,
    audioQuality: AudioQuality,
    mainResponse: PlayerResponse?,
    reqId: String,
  ): PlaybackData? {
    val pipedClient =
      httpClient.newBuilder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(8, TimeUnit.SECONDS).build()
    for (base in PIPED_MIRRORS) {
      try {
        val req = okhttp3.Request.Builder().url("$base/streams/$videoId").build()
        pipedClient.newCall(req).execute().use { response ->
          if (!response.isSuccessful) return@use
          val json = org.json.JSONObject(response.body.string())
          val audioStreams = json.optJSONArray("audioStreams") ?: return@use
          val candidates =
            (0 until audioStreams.length()).mapNotNull { idx ->
              val s = audioStreams.optJSONObject(idx) ?: return@mapNotNull null
              val url = s.optString("url").takeIf { it.isNotBlank() } ?: return@mapNotNull null
              val bitrate = s.optInt("bitrate", 0)
              val mimeType = s.optString("mimeType", "audio/webm")
              val contentLength = s.optLong("contentLength", -1L).takeIf { it > 0 }
              Triple(url, bitrate, mimeType to contentLength)
            }
          val sorted =
            if (audioQuality == AudioQuality.LOW) {
              candidates.sortedBy { it.second }
            } else {
              candidates.sortedByDescending { it.second }
            }
          for ((url, bitrate, meta) in sorted) {
            val (mimeType, contentLength) = meta
            if (!validateStatus(url, contentLength, "piped/$base", emptyMap(), false)) continue
            val safeBitrate = if (bitrate > 0) bitrate else 128_000
            return PlaybackData(
              audioConfig = mainResponse?.playerConfig?.audioConfig,
              videoDetails = mainResponse?.videoDetails,
              playbackTracking = mainResponse?.playbackTracking,
              format =
                PlayerResponse.StreamingData.Format(
                  itag = 251,
                  url = url,
                  mimeType = mimeType,
                  bitrate = safeBitrate,
                  width = null,
                  height = null,
                  contentLength = contentLength,
                  quality = if (safeBitrate >= 160_000) "high" else "medium",
                  fps = null,
                  qualityLabel = null,
                  averageBitrate = safeBitrate,
                  audioQuality =
                    if (safeBitrate >= 160_000) "AUDIO_QUALITY_HIGH" else "AUDIO_QUALITY_MEDIUM",
                  approxDurationMs = null,
                  audioSampleRate = 48000,
                  audioChannels = 2,
                  loudnessDb = null,
                  lastModified = null,
                  signatureCipher = null,
                  cipher = null,
                  audioTrack = null,
                ),
              streamUrl = url,
              streamExpiresInSeconds =
                computeExpiresInSeconds(url, mainResponse?.streamingData?.expiresInSeconds),
              headers = emptyMap(),
            )
          }
        }
      } catch (e: Exception) {
        Timber.tag(logTag).w(e, "Piped mirror $base failed for $videoId")
        Fix403.w(reqId, "piped.err", "host=$base msg=${e.message}")
      }
    }
    return null
  }

  internal fun appendQueryParamIfMissing(url: String, key: String, value: String): String {
    if (Regex("[?&]$key=").containsMatchIn(url)) return url
    val sep = if ('?' in url) '&' else '?'
    return "$url$sep$key=${Uri.encode(value)}"
  }

  internal fun computeExpiresInSeconds(url: String, fallbackSeconds: Int?): Int {
    val expireEpoch =
      Regex("[?&]expire=(\\d+)").find(url)?.groupValues?.getOrNull(1)?.toLongOrNull()
    if (expireEpoch != null) {
      val nowSec = System.currentTimeMillis() / 1000L
      val delta = (expireEpoch - nowSec).toInt()
      if (delta > 60) return delta
    }
    return (fallbackSeconds ?: 21600).coerceAtLeast(60)
  }

  suspend fun playerResponseForMetadata(
    videoId: String,
    playlistId: String? = null,
  ): Result<PlayerResponse> {
    Timber.tag(logTag)
      .d(
        "Fetching metadata-only player response for videoId: $videoId using MAIN_CLIENT: ${MAIN_CLIENT.clientName}",
      )
    val mainResult =
      YouTube.player(
          videoId,
          playlistId,
          client = WEB_REMIX,
        )
        .onSuccess { Timber.tag(logTag).d("Successfully fetched metadata") }
        .onFailure { Timber.tag(logTag).e(it, "Failed to fetch metadata") }

    if (mainResult.getOrNull()?.playbackTracking?.videostatsPlaybackUrl?.baseUrl != null) {
      return mainResult
    }

    // WEB_REMIX without a PoToken frequently returns UNPLAYABLE with null playbackTracking,
    // which breaks YouTube Music history sync and episode progress reporting.
    val visitorData = YouTube.visitorData
    if (!visitorData.isNullOrEmpty()) {
      val poToken =
        runCatching { poTokenGenerator.getWebClientPoToken(videoId, visitorData)?.playerRequestPoToken }
          .getOrNull()
      if (!poToken.isNullOrEmpty()) {
        val poTokenResult =
          YouTube.player(
            videoId = videoId,
            playlistId = playlistId,
            client = WEB_REMIX,
            poToken = poToken,
          )
        if (poTokenResult.getOrNull()?.playbackTracking?.videostatsPlaybackUrl?.baseUrl != null) {
          return poTokenResult
        }
      }
    }

    for (fallbackClient in listOf(MOBILE, IOS, VISIONOS)) {
      val fallbackResult =
        YouTube.player(
          videoId = videoId,
          playlistId = playlistId,
          client = fallbackClient,
        )
      if (fallbackResult.getOrNull()?.playbackTracking?.videostatsPlaybackUrl?.baseUrl != null) {
        Timber.tag(logTag)
          .d("Fetched playbackTracking via fallback client: ${fallbackClient.clientName}")
        return fallbackResult
      }
    }

    return mainResult
  }

  internal fun findFormat(
    playerResponse: PlayerResponse,
    audioQuality: AudioQuality,
    connectivityManager: ConnectivityManager,
  ): PlayerResponse.StreamingData.Format? {
    val allAudio =
      (playerResponse.streamingData?.adaptiveFormats.orEmpty() +
          playerResponse.streamingData?.formats.orEmpty())
        .filter {
          it.isAudio &&
            (!it.url.isNullOrEmpty() ||
              !it.signatureCipher.isNullOrEmpty() ||
              !it.cipher.isNullOrEmpty())
        }
    if (allAudio.isEmpty()) return null

    var availableFormats = allAudio.filter { it.isOriginal }.ifEmpty { allAudio }

    // Explicitly force Opus/WebM if enabled and available
    if (forceOpusEnabled) {
      val opusFormats = availableFormats.filter { it.mimeType.contains("audio/webm") }
      if (opusFormats.isNotEmpty()) {
        availableFormats = opusFormats
      }
    }

    val preferLow =
      audioQuality == AudioQuality.LOW ||
        (audioQuality == AudioQuality.AUTO && connectivityManager.isActiveNetworkMetered)
    return if (preferLow) {
      availableFormats.filter { it.bitrate <= 96_000 }.maxByOrNull { it.bitrate }
        ?: availableFormats.minByOrNull { it.bitrate }
    } else {
      availableFormats.maxByOrNull {
        it.bitrate + (if (it.mimeType.startsWith("audio/webm")) 10240 else 0)
      }
    }
  }

  /**
   * Checks if the stream url returns a successful status.
   *
   * **The probe must mirror the request ExoPlayer actually issues.** `MusicService`'s resolver ends
   * with `.subrange(0, CHUNK_LENGTH)`, so the first media request is always `Range:
   * bytes=0-524287`. A Range-*less* probe is a different request, and googlevideo answers it with
   * **403 on every YouTube Music art track** (`- Topic` uploads — i.e. nearly everything this app
   * plays) while serving the ranged GET with 206. Measured:
   * ```
   * videoId       client   HEAD(noRange)  HEAD(Range0-512k)  GET(Range0-512k)
   * Rr1Cdli5nE8   IPADOS   403            206                206   "Like That"
   * phLb_SoPBlA   IPADOS   403            206                206   "Not Like Us"
   * dQw4w9WgXcQ   IPADOS   200            206                206   ordinary video
   * ```
   *
   * Ordinary videos answer 200, which is why a Range-less probe looks fine in casual testing and
   * fails systematically in production. Sending the Range makes a 403 here mean the stream really
   * is forbidden, which in turn makes rejecting it safe.
   *
   * Rules here:
   * - 2xx (200/206) → valid
   * - 405 → treat as valid (HEAD method refused outright; ExoPlayer will GET)
   * - 403/410 → invalid; move on to the next fallback client
   * - IOException (timeout/reset) → treat as valid; ExoPlayer has its own retry and killing the
   *   client here just cascades us down the fallback chain for no reason
   * - other HTTP codes (4xx/5xx) → invalid
   *
   * **The probe must also reach past the preview window.** IOS/IPADOS/old-ANDROID_VR URLs are
   * served only for a fixed prefix of roughly 1 MiB and 403 beyond it (see the
   * [STREAM_FALLBACK_CLIENTS] KDoc for the measured per-video caps). A probe that only asks for
   * `bytes=0-524287` sits entirely inside that window, so it returns 206 for a stream that is
   * guaranteed to die around 60 seconds in — it accepts precisely the URLs we need to reject.
   *
   * So when the format's `contentLength` is known we probe the **last byte of the file** instead: a
   * URL that will serve its final byte is not a truncated preview, and the check is independent of
   * where any particular cap happens to fall. We fall back to the first-chunk probe only when
   * `contentLength` is absent.
   *
   * Remaining known discrepancy: we send `Cookie` here and ExoPlayer does not.
   */
  private fun validateStatus(
    url: String,
    contentLength: Long? = null,
    label: String = "",
    extraHeaders: Map<String, String>? = null,
    includeAuthCookie: Boolean = false,
  ): Boolean {
    Timber.tag(logTag).d("Validating stream URL status")
    try {
      // Last byte when we know the size, else the first chunk ExoPlayer will ask for.
      val range =
        if (contentLength != null && contentLength > 0) {
          "bytes=${contentLength - 1}-${contentLength - 1}"
        } else {
          "bytes=0-${VALIDATION_CHUNK_LENGTH - 1}"
        }
      val requestBuilder = okhttp3.Request.Builder().head().url(url).addHeader("Range", range)
      val headers =
        extraHeaders
          ?: InnerTubeXResolver.headersFor(url)
          ?: PlayerClient.forStreamUrl(url).mediaHeaders()
      for ((k, v) in headers) {
        requestBuilder.header(k, v)
      }

      if (includeAuthCookie) {
        YouTube.cookie?.let { cookie -> requestBuilder.addHeader("Cookie", cookie) }
      }

      val response = httpClient.newCall(requestBuilder.build()).execute()
      response.close()
      val code = response.code
      val accepted = response.isSuccessful || code == 405
      when {
        !accepted ->
          Timber.tag(logTag)
            .w("Stream URL REJECTED: code=$code range=$range $label ${describeStreamUrl(url)}")
        !response.isSuccessful ->
          Timber.tag(logTag)
            .w("Stream URL accepted on non-2xx code=$code (HEAD refused) range=$range $label")
        else ->
          Timber.tag(logTag).d("Stream URL validation: code=$code range=$range accepted $label")
      }
      return accepted
    } catch (e: java.io.IOException) {
      // Network timeout / reset while HEAD-probing. The stream URL itself may still
      // be fine — let ExoPlayer attempt GET rather than burning a fallback client.
      Timber.tag(logTag).w(e, "Stream URL HEAD probe failed (IO); accepting optimistically")
      return true
    } catch (e: Exception) {
      Timber.tag(logTag).e(e, "Stream URL validation failed with exception")
      reportException(e)
    }
    return false
  }

  data class SignatureTimestampResult(val timestamp: Int?, val isAgeRestricted: Boolean)

  private suspend fun getSignatureTimestampOrNull(videoId: String): SignatureTimestampResult {
    Timber.tag(logTag).d("Getting signature timestamp for videoId: $videoId")
    val result = extractionMutex.withLock { NewPipeExtractor.getSignatureTimestamp(videoId) }
    return result.fold(
      onSuccess = { timestamp ->
        Timber.tag(logTag).d("Signature timestamp obtained: $timestamp")
        SignatureTimestampResult(timestamp, isAgeRestricted = false)
      },
      onFailure = { error ->
        val isAgeRestricted =
          error.message?.contains("age-restricted", ignoreCase = true) == true ||
            error.cause?.message?.contains("age-restricted", ignoreCase = true) == true
        if (isAgeRestricted) {
          Timber.tag(logTag).d("Age-restricted content detected from NewPipe")
          Timber.tag(TAG).i("Age-restricted detected early via NewPipe: videoId=$videoId")
        } else {
          Timber.tag(logTag).e(error, "Failed to get signature timestamp")
          reportException(error)
        }
        SignatureTimestampResult(null, isAgeRestricted)
      },
    )
  }

  private suspend fun findUrlOrNull(
    format: PlayerResponse.StreamingData.Format,
    videoId: String,
    playerResponse: PlayerResponse,
    skipNewPipe: Boolean = false,
  ): Pair<String, Map<String, String>?>? {
    val engine = playbackEngine
    Timber.tag(logTag)
      .d(
        "Finding stream URL for format: ${format.mimeType}, videoId: $videoId, engine: $engine, skipNewPipe: $skipNewPipe",
      )

    // First check if format already has a URL
    if (!format.url.isNullOrEmpty()) {
      Timber.tag(logTag).d("Using URL from format directly")
      return format.url!! to null
    }

    // --- InnerTubeX Path ---
    try {
      val extracted = InnerTubeXResolver.extract(videoId, format.bitrate / 1000)
      if (extracted != null) {
        Timber.tag(logTag).d("Stream URL obtained via InnerTubeX (client: ${extracted.clientName})")
        return extracted.url to extracted.headers
      }
    } catch (e: Exception) {
      Timber.tag(logTag).e(e, "InnerTubeX extraction failed")
    }

    // --- PoToken / CipherDeobfuscator path ---
    val useCipher =
      engine == echo.music.iad1tya.constants.PlaybackEngine.POTOKEN ||
        engine == echo.music.iad1tya.constants.PlaybackEngine.AUTO
    if (useCipher) {
      val signatureCipher = format.signatureCipher ?: format.cipher
      if (!signatureCipher.isNullOrEmpty()) {
        Timber.tag(logTag)
          .d("Format has signatureCipher, using custom deobfuscation (engine=$engine)")
        try {
          val customDeobfuscatedUrl =
            CipherDeobfuscator.deobfuscateStreamUrl(signatureCipher, videoId)
          if (customDeobfuscatedUrl != null) {
            Timber.tag(logTag).d("Stream URL obtained via custom cipher deobfuscation")
            return customDeobfuscatedUrl to null
          }
        } catch (e: Exception) {
          Timber.tag(logTag).e(e, "Custom cipher deobfuscation failed")
        }
        Timber.tag(logTag).d("Custom cipher deobfuscation failed or returned null")
      }
    }

    // --- BravePipe / NewPipeExtractor path ---
    val useBravePipe =
      engine == echo.music.iad1tya.constants.PlaybackEngine.BRAVEPIPE ||
        engine == echo.music.iad1tya.constants.PlaybackEngine.AUTO
    if (useBravePipe) {
      if (skipNewPipe) {
        Timber.tag(logTag).d("Skipping NewPipe methods for age-restricted content")
      } else {
        // Try to get URL using NewPipeExtractor signature deobfuscation
        try {
          val deobfuscatedUrl = extractionMutex.withLock {
            NewPipeExtractor.getStreamUrl(format, videoId)
          }
          if (deobfuscatedUrl != null) {
            Timber.tag(logTag).d("Stream URL obtained via NewPipe deobfuscation")
            return deobfuscatedUrl to null
          }
        } catch (e: Exception) {
          Timber.tag(logTag).e(e, "NewPipe deobfuscation failed")
        }

        // Fallback: try to get URL from StreamInfo
        Timber.tag(logTag).d("Trying StreamInfo fallback for URL")
        try {
          val streamUrls = extractionMutex.withLock { YouTube.getNewPipeStreamUrls(videoId) }
          if (streamUrls.isNotEmpty()) {
            val streamUrl = streamUrls.find { it.first == format.itag }?.second
            if (streamUrl != null) {
              Timber.tag(logTag).d("Stream URL obtained from StreamInfo")
              return streamUrl to null
            }

            // If exact itag not found, try to find any audio stream
            val audioStream =
              streamUrls
                .find { urlPair ->
                  playerResponse.streamingData?.adaptiveFormats?.any {
                    it.itag == urlPair.first && it.isAudio
                  } == true
                }
                ?.second

            if (audioStream != null) {
              Timber.tag(logTag).d("Audio stream URL obtained from StreamInfo (different itag)")
              return audioStream to null
            }
          }
        } catch (e: Exception) {
          Timber.tag(logTag).e(e, "StreamInfo fallback failed")
        }
      }
    }

    // --- Emergency Piped API Fallback ---
    Timber.tag(logTag).d("Trying Emergency Piped API Fallback")
    try {
      val pipedUrl = "https://pipedapi.kavin.rocks/streams/$videoId"
      val request = okhttp3.Request.Builder().url(pipedUrl).build()
      httpClient.newCall(request).execute().use { response ->
        if (response.isSuccessful) {
          val body = response.body.string()
          val json = org.json.JSONObject(body)
          val audioStreams = json.optJSONArray("audioStreams")
          if (audioStreams != null && audioStreams.length() > 0) {
            var bestUrl: String? = null
            var bestBitrate = 0
            for (i in 0 until audioStreams.length()) {
              val stream = audioStreams.optJSONObject(i)
              if (stream != null) {
                val url = stream.optString("url").takeIf { it.isNotEmpty() }
                val bitrate = stream.optInt("bitrate", 0)
                if (url != null && bitrate > bestBitrate) {
                  bestBitrate = bitrate
                  bestUrl = url
                }
              }
            }
            if (bestUrl != null) {
              Timber.tag(logTag).d("Stream URL obtained via Emergency Piped API")
              return bestUrl to null
            }
          }
        }
      }
    } catch (e: Exception) {
      Timber.tag(logTag).e(e, "Piped API fallback failed")
    }

    Timber.tag(logTag).e("Failed to get stream URL")
    return null
  }

  fun forceRefreshForVideo(videoId: String) {
    Timber.tag(logTag).d("Force refreshing for videoId: $videoId")
  }
}
