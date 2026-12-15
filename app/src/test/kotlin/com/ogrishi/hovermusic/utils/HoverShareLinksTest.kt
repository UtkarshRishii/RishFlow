package com.ogrishi.hovermusic.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class HoverShareLinksTest {

  @Test
  fun watchPlaylistChannelBrowseAndListenLinksUseHoverDomain() {
    assertEquals("https://hovermusic.space/watch?v=dQw4w9WgXcQ", HoverShareLinks.watchUrl("dQw4w9WgXcQ"))
    assertEquals("https://hovermusic.space/playlist?list=PL123", HoverShareLinks.playlistUrl("PL123"))
    assertEquals("https://hovermusic.space/channel/UC999", HoverShareLinks.channelUrl("UC999"))
    assertEquals("https://hovermusic.space/browse/MPREb_1", HoverShareLinks.browseUrl("MPREb_1"))
    assertEquals("https://hovermusic.space/listen?code=ABCD12", HoverShareLinks.listenTogetherUrl("ABCD12"))
  }
}
