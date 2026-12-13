package echo.music.iad1tya.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

enum class AppIconType(val value: Int) {
  DEFAULT(0),
  STATIC(2),
  NEON_GLASS(18),
  APPLE_STYLE(20),
  DISCO(21),
  VINYL_NOIR(22),
  AURORA_MIST(23),
  MINIMAL_MONO(24),
  SUNSET_GOLD(25),
  HOVER_WAVE(26),
  HOVER_HEADPHONES(27),
}

object IconUtils {
  private val aliasComponents =
    mapOf(
      AppIconType.DEFAULT to "echo.music.iad1tya.MainActivityAlias",
      AppIconType.HOVER_WAVE to "echo.music.iad1tya.MainActivityWave",
      AppIconType.VINYL_NOIR to "echo.music.iad1tya.MainActivityVinyl",
      AppIconType.HOVER_HEADPHONES to "echo.music.iad1tya.MainActivityHeadphones",
      AppIconType.APPLE_STYLE to "echo.music.iad1tya.MainActivityApple",
      AppIconType.DISCO to "echo.music.iad1tya.MainActivityDisco",
      AppIconType.NEON_GLASS to "echo.music.iad1tya.MainActivityNeonGlass",
      AppIconType.AURORA_MIST to "echo.music.iad1tya.MainActivityAurora",
      AppIconType.MINIMAL_MONO to "echo.music.iad1tya.MainActivityMono",
      AppIconType.SUNSET_GOLD to "echo.music.iad1tya.MainActivitySunset",
      AppIconType.STATIC to "echo.music.iad1tya.MainActivityStatic",
    )

  fun setIcon(context: Context, iconType: AppIconType) {
    val pm = context.packageManager
    aliasComponents.forEach { (type, className) ->
      pm.setComponentEnabledSetting(
        ComponentName(context, className),
        if (type == iconType) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.DONT_KILL_APP,
      )
    }
  }
}
