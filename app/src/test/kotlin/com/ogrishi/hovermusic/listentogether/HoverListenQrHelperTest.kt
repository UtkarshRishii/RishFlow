package com.ogrishi.hovermusic.listentogether

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HoverListenQrHelperTest {

  @Test
  fun encodeRoomQrUrl_normalizesCaseAndWhitespace() {
    assertEquals(
      "https://hovermusic.space/listen?code=AB12CD34",
      HoverListenQrHelper.encodeRoomQrUrl("  ab12cd34 "),
    )
  }

  @Test
  fun extractRoomCode_parsesHttpsQueryAndCustomScheme() {
    assertEquals(
      "HOVER999",
      HoverListenQrHelper.extractRoomCode("https://hovermusic.space/listen?code=hover999"),
    )
    assertEquals(
      "ROOM1234",
      HoverListenQrHelper.extractRoomCode("hovermusic://listen?room=room1234"),
    )
    assertEquals(
      "ABCD5678",
      HoverListenQrHelper.extractRoomCode("https://hovermusic.space/listen/abcd5678"),
    )
    assertEquals(
      "ZXCV1234",
      HoverListenQrHelper.extractRoomCode("  zxcv1234 "),
    )
  }

  @Test
  fun extractRoomCode_rejectsInvalidOrMalformedInputs() {
    assertNull(HoverListenQrHelper.extractRoomCode(null))
    assertNull(HoverListenQrHelper.extractRoomCode(""))
    assertNull(HoverListenQrHelper.extractRoomCode("https://hovermusic.space/listen"))
    assertNull(HoverListenQrHelper.extractRoomCode("ab"))
  }
}
