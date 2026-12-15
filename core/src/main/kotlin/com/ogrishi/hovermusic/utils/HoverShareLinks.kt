package com.ogrishi.hovermusic.utils

import java.net.URLEncoder

object HoverShareLinks {
  const val DOMAIN = "hovermusic.space"
  const val BASE_URL = "https://hovermusic.space"

  fun watchUrl(videoId: String): String = "$BASE_URL/watch?v=$videoId"

  fun playlistUrl(listId: String): String = "$BASE_URL/playlist?list=$listId"

  fun sharedPlaylistUrl(shareId: String): String = "$BASE_URL/playlist?shared=$shareId"

  fun compactPlaylistFallbackUrl(title: String, trackIds: List<String>): String {
    val cleanIds = trackIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(40)
    val encodedTitle = URLEncoder.encode(title.ifBlank { "Hover Playlist" }.take(60), "UTF-8")
    val encodedIds = URLEncoder.encode(cleanIds.joinToString(","), "UTF-8")
    return "$BASE_URL/playlist?title=$encodedTitle&ids=$encodedIds"
  }

  fun channelUrl(channelId: String): String = "$BASE_URL/channel/$channelId"

  fun browseUrl(browseId: String): String = "$BASE_URL/browse/$browseId"

  fun listenTogetherUrl(roomCode: String): String = "$BASE_URL/listen?code=$roomCode"
}
