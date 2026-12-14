package com.ogrishi.hovermusic.musicflow

import androidx.datastore.preferences.core.Preferences
import com.ogrishi.hovermusic.constants.CanvasThumbnailAnimationKey
import com.ogrishi.hovermusic.constants.DataSaverEnabledKey
import com.ogrishi.hovermusic.constants.MusicFlowAnimatedBackgroundKey
import com.ogrishi.hovermusic.constants.MusicFlowAutoNextKey
import com.ogrishi.hovermusic.constants.MusicFlowAutoplayKey
import com.ogrishi.hovermusic.constants.MusicFlowCellularPrefetchKey
import com.ogrishi.hovermusic.constants.MusicFlowEnabledKey
import com.ogrishi.hovermusic.constants.MusicFlowHideRecentKey
import com.ogrishi.hovermusic.constants.MusicFlowLyricsKey

data class MusicFlowPreferences(
  val enabled: Boolean = true,
  val autoplay: Boolean = true,
  val autoNext: Boolean = true,
  val animatedBackground: Boolean = false,
  val lyrics: Boolean = true,
  val cellularPrefetch: Boolean = true,
  val hideRecent: Boolean = true,
  val dataSaver: Boolean = false,
) {
  companion object {
    fun from(preferences: Preferences) =
      MusicFlowPreferences(
        enabled = preferences[MusicFlowEnabledKey] ?: true,
        autoplay = preferences[MusicFlowAutoplayKey] ?: true,
        autoNext = preferences[MusicFlowAutoNextKey] ?: true,
        animatedBackground =
          preferences[MusicFlowAnimatedBackgroundKey]
            ?: preferences[CanvasThumbnailAnimationKey]
            ?: false,
        lyrics = preferences[MusicFlowLyricsKey] ?: true,
        cellularPrefetch = preferences[MusicFlowCellularPrefetchKey] ?: true,
        hideRecent = preferences[MusicFlowHideRecentKey] ?: true,
        dataSaver = preferences[DataSaverEnabledKey] ?: false,
      )
  }
}
