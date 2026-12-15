package com.ogrishi.hovermusic.widget.hover

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.util.LruCache
import android.widget.RemoteViews
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.ogrishi.hovermusic.R
import com.ogrishi.hovermusic.hoverlive.HoverLiveRepository
import com.ogrishi.hovermusic.hoverlive.HoverLiveSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Singleton
class HoverWidgetUpdater
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val hoverLiveRepository: HoverLiveRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private data class CachedWidgetArt(
    val bitmap: Bitmap,
    val accentColor: Int,
  )

  private val artworkCache =
    object : LruCache<String, CachedWidgetArt>(12 * 1024 * 1024) {
      override fun sizeOf(key: String, value: CachedWidgetArt): Int = value.bitmap.allocationByteCount
    }

  private var lastStateFingerprint: String = ""
  private var lastDispatchAtMs: Long = 0L

  fun publishAndRefresh(snapshot: HoverLiveSnapshot, forceImmediate: Boolean = false) {
    hoverLiveRepository.publishState(snapshot, forcePersist = forceImmediate)
    val fingerprint =
      "${snapshot.mediaId}|${snapshot.isPlaying}|${snapshot.stage}|${snapshot.isLiked}|${snapshot.shuffleEnabled}|${snapshot.repeatMode}"
    val now = System.currentTimeMillis()
    if (!forceImmediate && fingerprint == lastStateFingerprint && now - lastDispatchAtMs < 900L) {
      return
    }
    lastStateFingerprint = fingerprint
    lastDispatchAtMs = now
    scope.launch { updateAllWidgets(snapshot) }
  }

  fun refreshFromPersistedState() {
    val snapshot = hoverLiveRepository.snapshot.value
    scope.launch { updateAllWidgets(snapshot) }
  }

  suspend fun updateAllWidgets(snapshot: HoverLiveSnapshot) {
    val appWidgetManager = AppWidgetManager.getInstance(context)
    val compactIds =
      appWidgetManager.getAppWidgetIds(ComponentName(context, CompactHoverWidgetProvider::class.java))
    val standardIds =
      appWidgetManager.getAppWidgetIds(ComponentName(context, StandardHoverWidgetProvider::class.java))
    val largeIds =
      appWidgetManager.getAppWidgetIds(ComponentName(context, LargeHoverWidgetProvider::class.java))

    if (compactIds.isEmpty() && standardIds.isEmpty() && largeIds.isEmpty()) {
      return
    }

    val artEntry = resolveRoundedArtwork(snapshot.artworkUri)
    val roundedArt = artEntry?.bitmap
    val accentColor = artEntry?.accentColor ?: DEFAULT_ACCENT_COLOR

    compactIds.forEach { widgetId ->
      val views = buildCompactRemoteViews(snapshot, roundedArt, accentColor)
      appWidgetManager.updateAppWidget(widgetId, views)
    }
    standardIds.forEach { widgetId ->
      val views = buildStandardRemoteViews(snapshot, roundedArt, accentColor)
      appWidgetManager.updateAppWidget(widgetId, views)
    }
    largeIds.forEach { widgetId ->
      val options = appWidgetManager.getAppWidgetOptions(widgetId)
      val views = buildLargeRemoteViews(snapshot, roundedArt, accentColor, options)
      appWidgetManager.updateAppWidget(widgetId, views)
    }
  }

  private fun buildCompactRemoteViews(
    snapshot: HoverLiveSnapshot,
    artwork: Bitmap?,
    accentColor: Int,
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.hover_widget_compact)
    bindCommonHeader(views, snapshot, artwork)
    views.setImageViewResource(
      R.id.hover_widget_play_pause,
      if (snapshot.isPlaying) R.drawable.ic_widget_pause_bold_white
      else R.drawable.ic_widget_play_bold_white,
    )
    views.setInt(
      R.id.hover_widget_play_pause,
      "setColorFilter",
      if (snapshot.isPlaying) accentColor else android.graphics.Color.WHITE,
    )
    views.setOnClickPendingIntent(
      R.id.hover_widget_play_pause,
      HoverWidgetActions.actionPendingIntent(context, HoverWidgetActions.ACTION_PLAY_PAUSE, 1),
    )
    views.setOnClickPendingIntent(
      R.id.hover_widget_next,
      HoverWidgetActions.actionPendingIntent(context, HoverWidgetActions.ACTION_NEXT, 2),
    )
    return views
  }

  private fun buildStandardRemoteViews(
    snapshot: HoverLiveSnapshot,
    artwork: Bitmap?,
    accentColor: Int,
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.hover_widget_standard)
    bindCommonHeader(views, snapshot, artwork)
    views.setProgressBar(R.id.hover_widget_progress, 1000, snapshot.progressPercent, false)
    views.setImageViewResource(
      R.id.hover_widget_play_pause,
      if (snapshot.isPlaying) R.drawable.ic_widget_pause_bold_white
      else R.drawable.ic_widget_play_bold_white,
    )
    views.setInt(
      R.id.hover_widget_play_pause,
      "setColorFilter",
      if (snapshot.isPlaying) accentColor else android.graphics.Color.WHITE,
    )
    views.setOnClickPendingIntent(
      R.id.hover_widget_previous,
      HoverWidgetActions.actionPendingIntent(context, HoverWidgetActions.ACTION_PREVIOUS, 3),
    )
    views.setOnClickPendingIntent(
      R.id.hover_widget_play_pause,
      HoverWidgetActions.actionPendingIntent(context, HoverWidgetActions.ACTION_PLAY_PAUSE, 1),
    )
    views.setOnClickPendingIntent(
      R.id.hover_widget_next,
      HoverWidgetActions.actionPendingIntent(context, HoverWidgetActions.ACTION_NEXT, 2),
    )
    return views
  }

  private fun buildLargeRemoteViews(
    snapshot: HoverLiveSnapshot,
    artwork: Bitmap?,
    accentColor: Int,
    options: Bundle,
  ): RemoteViews {
    val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180)
    if (minHeightDp < 140) {
      return buildStandardRemoteViews(snapshot, artwork, accentColor)
    }

    val views = RemoteViews(context.packageName, R.layout.hover_widget_large)
    bindCommonHeader(views, snapshot, artwork)
    views.setTextColor(R.id.hover_widget_live_badge, accentColor)
    views.setProgressBar(R.id.hover_widget_progress, 1000, snapshot.progressPercent, false)
    views.setTextViewText(R.id.hover_widget_position, formatWidgetTime(snapshot.positionMs))
    views.setTextViewText(R.id.hover_widget_duration, formatWidgetTime(snapshot.durationMs))

    views.setImageViewResource(
      R.id.hover_widget_play_pause,
      if (snapshot.isPlaying) R.drawable.ic_widget_pause_bold_white
      else R.drawable.ic_widget_play_bold_white,
    )
    views.setInt(
      R.id.hover_widget_play_pause,
      "setColorFilter",
      if (snapshot.isPlaying) accentColor else android.graphics.Color.WHITE,
    )
    views.setImageViewResource(
      R.id.hover_widget_like,
      if (snapshot.isLiked) R.drawable.ic_widget_heart_filled_clean
      else R.drawable.ic_widget_heart_clean,
    )
    views.setInt(
      R.id.hover_widget_like,
      "setColorFilter",
      if (snapshot.isLiked) DEFAULT_ACCENT_COLOR else 0xFFD2D7E3.toInt(),
    )
    views.setImageViewResource(
      R.id.hover_widget_shuffle,
      if (snapshot.shuffleEnabled) R.drawable.ic_widget_shuffle_on
      else R.drawable.ic_widget_shuffle_off,
    )
    views.setInt(
      R.id.hover_widget_shuffle,
      "setColorFilter",
      if (snapshot.shuffleEnabled) accentColor else 0xFFB8BDC9.toInt(),
    )
    views.setImageViewResource(
      R.id.hover_widget_repeat,
      when (snapshot.repeatMode) {
        Player.REPEAT_MODE_ONE -> R.drawable.ic_widget_repeat_one
        Player.REPEAT_MODE_ALL -> R.drawable.ic_widget_repeat_all
        else -> R.drawable.ic_widget_repeat_off
      },
    )
    views.setInt(
      R.id.hover_widget_repeat,
      "setColorFilter",
      if (snapshot.repeatMode != Player.REPEAT_MODE_OFF) accentColor else 0xFFB8BDC9.toInt(),
    )

    views.setOnClickPendingIntent(
      R.id.hover_widget_like,
      HoverWidgetActions.actionPendingIntent(context, HoverWidgetActions.ACTION_LIKE, 4),
    )
    views.setOnClickPendingIntent(
      R.id.hover_widget_shuffle,
      HoverWidgetActions.actionPendingIntent(context, HoverWidgetActions.ACTION_SHUFFLE, 5),
    )
    views.setOnClickPendingIntent(
      R.id.hover_widget_previous,
      HoverWidgetActions.actionPendingIntent(context, HoverWidgetActions.ACTION_PREVIOUS, 3),
    )
    views.setOnClickPendingIntent(
      R.id.hover_widget_play_pause,
      HoverWidgetActions.actionPendingIntent(context, HoverWidgetActions.ACTION_PLAY_PAUSE, 1),
    )
    views.setOnClickPendingIntent(
      R.id.hover_widget_next,
      HoverWidgetActions.actionPendingIntent(context, HoverWidgetActions.ACTION_NEXT, 2),
    )
    views.setOnClickPendingIntent(
      R.id.hover_widget_repeat,
      HoverWidgetActions.actionPendingIntent(context, HoverWidgetActions.ACTION_REPEAT, 6),
    )
    return views
  }

  private fun bindCommonHeader(
    views: RemoteViews,
    snapshot: HoverLiveSnapshot,
    artwork: Bitmap?,
  ) {
    val displayTitle =
      if (snapshot.hasActiveTrack && snapshot.title.isNotBlank()) snapshot.title
      else context.getString(R.string.hover_widget_nothing_playing)
    val displayArtist =
      if (snapshot.hasActiveTrack && snapshot.artist.isNotBlank()) snapshot.artist
      else context.getString(R.string.hover_widget_tap_to_open)

    views.setTextViewText(R.id.hover_widget_title, displayTitle)
    views.setTextViewText(R.id.hover_widget_artist, displayArtist)
    if (artwork != null) {
      views.setImageViewBitmap(R.id.hover_widget_artwork, artwork)
    } else {
      views.setImageViewResource(R.id.hover_widget_artwork, R.drawable.hover_primary_logo)
    }

    val openIntent = HoverWidgetActions.openAppPendingIntent(context)
    views.setOnClickPendingIntent(R.id.hover_widget_root, openIntent)
    views.setOnClickPendingIntent(R.id.hover_widget_artwork, openIntent)
  }

  private suspend fun resolveRoundedArtwork(uri: String?): CachedWidgetArt? {
    val cleanUri = uri?.trim()?.takeIf { it.isNotBlank() } ?: return null
    artworkCache.get(cleanUri)?.let { cached ->
      if (!cached.bitmap.isRecycled) return cached
    }
    return withContext(Dispatchers.IO) {
      runCatching {
        val request =
          ImageRequest.Builder(context)
            .data(cleanUri)
            .size(280)
            .allowHardware(false)
            .build()
        val drawable = context.imageLoader.execute(request).image ?: return@runCatching null
        val raw = drawable.toBitmap(280, 280)
        val rounded = roundCorners(raw, 40f)
        val accent = extractAccentColor(raw)
        CachedWidgetArt(rounded, accent).also { artworkCache.put(cleanUri, it) }
      }.getOrNull()
    }
  }

  private fun extractAccentColor(bitmap: Bitmap): Int {
    val palette = runCatching { Palette.from(bitmap).maximumColorCount(12).generate() }.getOrNull()
    val rawColor =
      palette?.getLightVibrantColor(
        palette.getVibrantColor(palette.getLightMutedColor(DEFAULT_ACCENT_COLOR)),
      ) ?: DEFAULT_ACCENT_COLOR
    return ensureBrightAccent(rawColor)
  }

  private fun ensureBrightAccent(color: Int): Int {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color, hsv)
    if (hsv[2] < 0.72f) hsv[2] = 0.85f
    if (hsv[1] < 0.25f) hsv[1] = 0.45f
    return android.graphics.Color.HSVToColor(hsv)
  }

  private companion object {
    const val DEFAULT_ACCENT_COLOR = 0xFFFF4D67.toInt()
  }

  private fun roundCorners(source: Bitmap, radiusPx: Float): Bitmap {
    val size = minOf(source.width, source.height).coerceAtLeast(1)
    val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rect = Rect(0, 0, size, size)
    val srcRect =
      Rect(
        (source.width - size) / 2,
        (source.height - size) / 2,
        (source.width + size) / 2,
        (source.height + size) / 2,
      )
    canvas.drawRoundRect(RectF(rect), radiusPx, radiusPx, paint)
    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    canvas.drawBitmap(source, srcRect, rect, paint)
    return output
  }

  internal fun formatWidgetTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = (ms / 1000L).toInt()
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
      String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
      String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
  }
}
