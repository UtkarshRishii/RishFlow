package com.ogrishi.hovermusic.utils

object HoverShareLinks {
  const val DOMAIN = "hovermusic.space"
  const val BASE_URL = "https://hovermusic.space"

  fun watchUrl(videoId: String): String = "$BASE_URL/watch?v=$videoId"

  fun playlistUrl(listId: String): String = "$BASE_URL/playlist?list=$listId"

  fun channelUrl(channelId: String): String = "$BASE_URL/channel/$channelId"

  fun browseUrl(browseId: String): String = "$BASE_URL/browse/$browseId"

  fun listenTogetherUrl(roomCode: String): String = "$BASE_URL/listen?code=$roomCode"
}
