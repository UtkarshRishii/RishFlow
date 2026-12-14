package com.ogrishi.hovermusic.playback

import com.ogrishi.hovermusic.db.entities.SongEntity

interface ISyncUtils {
  fun likeSong(song: SongEntity)
}
