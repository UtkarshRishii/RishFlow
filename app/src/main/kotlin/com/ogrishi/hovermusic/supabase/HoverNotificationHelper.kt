package com.ogrishi.hovermusic.supabase

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ogrishi.hovermusic.MainActivity
import com.ogrishi.hovermusic.R
import timber.log.Timber

object HoverNotificationHelper {
  private const val BROADCAST_CHANNEL_ID = "hover_broadcasts"
  private const val SUBSCRIPTION_CHANNEL_ID = "hover_subscription_alerts"
  const val ACTION_OPEN_PREMIUM = "com.ogrishi.hovermusic.action.OPEN_PREMIUM"

  fun showBroadcastNotification(context: Context, broadcast: AppBroadcastDto) {
    ensureChannel(
      context = context,
      channelId = BROADCAST_CHANNEL_ID,
      name = "Hover Announcements",
      description = "Live announcements and important alerts from Hover Music",
      importance = NotificationManager.IMPORTANCE_HIGH,
    )
    postNotification(
      context = context,
      channelId = BROADCAST_CHANNEL_ID,
      notificationId = ("broadcast_${broadcast.id}").hashCode(),
      title = broadcast.title.ifBlank { "Hover Music Announcement" },
      body = broadcast.message.ifBlank { "Tap to read the latest update in Hover Music." },
    )
  }

  fun showSubscriptionAlertNotification(
    context: Context,
    alertKey: String,
    title: String,
    body: String,
  ) {
    ensureChannel(
      context = context,
      channelId = SUBSCRIPTION_CHANNEL_ID,
      name = "Hover Premium Alerts",
      description = "Reminders when your Hover Premium trial or plan is expiring",
      importance = NotificationManager.IMPORTANCE_DEFAULT,
    )
    postNotification(
      context = context,
      channelId = SUBSCRIPTION_CHANNEL_ID,
      notificationId = ("sub_$alertKey").hashCode(),
      title = title,
      body = body,
      action = ACTION_OPEN_PREMIUM,
    )
  }

  private fun ensureChannel(
    context: Context,
    channelId: String,
    name: String,
    description: String,
    importance: Int,
  ) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = context.getSystemService(NotificationManager::class.java) ?: return
    val channel =
      NotificationChannel(channelId, name, importance).apply {
        this.description = description
      }
    nm.createNotificationChannel(channel)
  }

  private fun postNotification(
    context: Context,
    channelId: String,
    notificationId: Int,
    title: String,
    body: String,
    action: String? = null,
  ) {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      return
    }
    runCatching {
      val launchIntent =
        Intent(context, MainActivity::class.java).apply {
          if (!action.isNullOrBlank()) {
            this.action = action
          }
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
      val pending =
        PendingIntent.getActivity(
          context,
          notificationId,
          launchIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      val notification =
        NotificationCompat.Builder(context, channelId)
          .setSmallIcon(R.drawable.ic_launcher_nobg)
          .setContentTitle(title)
          .setContentText(body)
          .setStyle(NotificationCompat.BigTextStyle().bigText(body))
          .setContentIntent(pending)
          .setAutoCancel(true)
          .setPriority(NotificationCompat.PRIORITY_HIGH)
          .build()
      NotificationManagerCompat.from(context).notify(notificationId, notification)
    }.onFailure { err ->
      Timber.d(err, "Unable to post local notification")
    }
  }
}
