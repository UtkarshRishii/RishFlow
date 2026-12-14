package com.ogrishi.hovermusic.lyrics

import android.content.Context
import com.ogrishi.hovermusic.betterlyrics.BetterLyrics
import com.ogrishi.hovermusic.constants.EnableBetterLyricsKey
import com.ogrishi.hovermusic.utils.dataStore
import com.ogrishi.hovermusic.utils.get

object BetterLyricsProvider : LyricsProvider {
  override val name = "BetterLyrics"

  override fun isEnabled(context: Context): Boolean =
    context.dataStore[EnableBetterLyricsKey] ?: true

  override suspend fun getLyrics(
    id: String,
    title: String,
    artist: String,
    duration: Int,
    album: String?,
  ): Result<String> = BetterLyrics.getLyrics(title, artist, duration, album)

  override suspend fun getAllLyrics(
    id: String,
    title: String,
    artist: String,
    duration: Int,
    album: String?,
    callback: (String) -> Unit,
  ) {
    BetterLyrics.getAllLyrics(title, artist, duration, album, callback)
  }
}
