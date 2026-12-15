package com.ogrishi.hovermusic.widget.hover

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat
import com.ogrishi.hovermusic.MainActivity
import com.ogrishi.hovermusic.playback.MusicService
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import timber.log.Timber

@EntryPoint
@InstallIn(SingletonComponent::class)
interface HoverWidgetEntryPoint {
  fun hoverWidgetUpdater(): HoverWidgetUpdater
}

abstract class BaseHoverWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    super.onUpdate(context, appWidgetManager, appWidgetIds)
    triggerSafeRefresh(context)
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    triggerSafeRefresh(context)
  }

  override fun onEnabled(context: Context) {
    super.onEnabled(context)
    triggerSafeRefresh(context)
  }

  private fun triggerSafeRefresh(context: Context) {
    runCatching {
      val updater =
        EntryPointAccessors.fromApplication(
          context.applicationContext,
          HoverWidgetEntryPoint::class.java,
        ).hoverWidgetUpdater()
      updater.refreshFromPersistedState()
    }.onFailure { err ->
      Timber.d(err, "HoverWidget refresh fallback skipped")
    }
  }
}

class CompactHoverWidgetProvider : BaseHoverWidgetProvider()

class StandardHoverWidgetProvider : BaseHoverWidgetProvider()

class LargeHoverWidgetProvider : BaseHoverWidgetProvider()

/**
 * Unexported internal receiver handling playback control clicks from Hover Home-Screen Widgets.
 * Protects playback actions from external package invocation and delegates cleanly to [MusicService].
 */
class HoverWidgetActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val allowedActions =
      setOf(
        HoverWidgetActions.ACTION_PLAY_PAUSE,
        HoverWidgetActions.ACTION_NEXT,
        HoverWidgetActions.ACTION_PREVIOUS,
        HoverWidgetActions.ACTION_SHUFFLE,
        HoverWidgetActions.ACTION_REPEAT,
        HoverWidgetActions.ACTION_LIKE,
      )
    if (action !in allowedActions) return

    if (!MusicService.isRunning && !MusicService.canHandleMediaButton()) {
      // No active queue in dead process: open Hover Music so user can pick a track cleanly
      val launchIntent =
        Intent(context, MainActivity::class.java).apply {
          this.action = MainActivity.ACTION_NOW_PLAYING
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
      runCatching { context.startActivity(launchIntent) }
      return
    }

    val serviceIntent =
      Intent(context, MusicService::class.java).apply {
        this.action = action
      }
    runCatching {
      if (MusicService.isRunning) {
        context.startService(serviceIntent)
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ContextCompat.startForegroundService(context, serviceIntent)
      } else {
        context.startService(serviceIntent)
      }
    }.onFailure { err ->
      Timber.w(err, "Unable to dispatch Hover Widget command: $action")
    }
  }
}

/**
 * Restores persisted widget playback state ("Nothing playing" or paused track info) after
 * device boot or APK upgrade.
 */
class HoverWidgetRestoreReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
      runCatching {
        val updater =
          EntryPointAccessors.fromApplication(
            context.applicationContext,
            HoverWidgetEntryPoint::class.java,
          ).hoverWidgetUpdater()
        updater.refreshFromPersistedState()
      }
    }
  }
}
