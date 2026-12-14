package com.ogrishi.hovermusic.utils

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
      AppIconType.DEFAULT to "com.ogrishi.hovermusic.MainActivityAlias",
      AppIconType.HOVER_WAVE to "com.ogrishi.hovermusic.MainActivityWave",
      AppIconType.VINYL_NOIR to "com.ogrishi.hovermusic.MainActivityVinyl",
      AppIconType.HOVER_HEADPHONES to "com.ogrishi.hovermusic.MainActivityHeadphones",
      AppIconType.HOVER_PRISM to "com.ogrishi.hovermusic.MainActivityPrism",
      AppIconType.HOVER_GOLD to "com.ogrishi.hovermusic.MainActivityGold",
      AppIconType.HOVER_AMETHYST to "com.ogrishi.hovermusic.MainActivityAmethyst",
      AppIconType.HOVER_EMERALD to "com.ogrishi.hovermusic.MainActivityEmerald",
      AppIconType.HOVER_CRIMSON to "com.ogrishi.hovermusic.MainActivityCrimson",
      AppIconType.HOVER_COBALT to "com.ogrishi.hovermusic.MainActivityCobalt",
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
