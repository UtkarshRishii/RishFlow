package echo.music.iad1tya.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

enum class AppIconType(val value: Int) {
  DEFAULT(0),
  HOVER_WAVE(26),
  VINYL_NOIR(22),
  HOVER_HEADPHONES(27),
  HOVER_PRISM(28),
  HOVER_GOLD(29),
  HOVER_AMETHYST(30),
  HOVER_EMERALD(31),
  HOVER_CRIMSON(32),
  HOVER_COBALT(33),
}

object IconUtils {
  private val aliasComponents =
    mapOf(
      AppIconType.DEFAULT to "echo.music.iad1tya.MainActivityAlias",
      AppIconType.HOVER_WAVE to "echo.music.iad1tya.MainActivityWave",
      AppIconType.VINYL_NOIR to "echo.music.iad1tya.MainActivityVinyl",
      AppIconType.HOVER_HEADPHONES to "echo.music.iad1tya.MainActivityHeadphones",
      AppIconType.HOVER_PRISM to "echo.music.iad1tya.MainActivityPrism",
      AppIconType.HOVER_GOLD to "echo.music.iad1tya.MainActivityGold",
      AppIconType.HOVER_AMETHYST to "echo.music.iad1tya.MainActivityAmethyst",
      AppIconType.HOVER_EMERALD to "echo.music.iad1tya.MainActivityEmerald",
      AppIconType.HOVER_CRIMSON to "echo.music.iad1tya.MainActivityCrimson",
      AppIconType.HOVER_COBALT to "echo.music.iad1tya.MainActivityCobalt",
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
