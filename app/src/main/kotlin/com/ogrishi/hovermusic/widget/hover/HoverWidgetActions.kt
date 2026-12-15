package com.ogrishi.hovermusic.widget.hover

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.ogrishi.hovermusic.MainActivity

object HoverWidgetActions {
  const val ACTION_PLAY_PAUSE = "com.ogrishi.hovermusic.widget.PLAY_PAUSE"
  const val ACTION_NEXT = "com.ogrishi.hovermusic.widget.NEXT"
  const val ACTION_PREVIOUS = "com.ogrishi.hovermusic.widget.PREVIOUS"
  const val ACTION_SHUFFLE = "com.ogrishi.hovermusic.widget.SHUFFLE"
  const val ACTION_REPEAT = "com.ogrishi.hovermusic.widget.REPEAT"
  const val ACTION_LIKE = "com.ogrishi.hovermusic.widget.LIKE"
  const val ACTION_UPDATE_WIDGET = "com.ogrishi.hovermusic.widget.UPDATE_WIDGET"

  private const val REQ_BASE = 72_000

  fun actionPendingIntent(
    context: Context,
    action: String,
    requestCodeOffset: Int,
  ): PendingIntent {
    val intent =
      Intent(action).apply {
        component = ComponentName(context, HoverWidgetActionReceiver::class.java)
        `package` = context.packageName
      }
    return PendingIntent.getBroadcast(
      context,
      REQ_BASE + requestCodeOffset,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  fun openAppPendingIntent(context: Context): PendingIntent {
    val intent =
      Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_NOW_PLAYING
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    return PendingIntent.getActivity(
      context,
      REQ_BASE + 99,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
