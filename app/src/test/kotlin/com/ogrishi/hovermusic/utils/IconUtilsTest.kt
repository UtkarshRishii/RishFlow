package com.ogrishi.hovermusic.utils

import com.ogrishi.hovermusic.extensions.toEnum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IconUtilsTest {
  @Test
  fun `hover music icon suite has 10 official glass icons and no legacy clutter`() {
    val names = AppIconType.entries.map { it.name }.toSet()

    val expected =
      listOf(
        "DEFAULT",
        "HOVER_WAVE",
        "VINYL_NOIR",
        "HOVER_HEADPHONES",
        "HOVER_PRISM",
        "HOVER_GOLD",
        "HOVER_AMETHYST",
        "HOVER_EMERALD",
        "HOVER_CRIMSON",
        "HOVER_COBALT",
      )
    expected.forEach { assertTrue("Missing Hover icon $it", names.contains(it)) }
    assertEquals(10, AppIconType.entries.size)

    val removed =
      listOf(
        "APPLE_STYLE",
        "DISCO",
        "STATIC",
        "NEON_GLASS",
        "AURORA_MIST",
        "MINIMAL_MONO",
        "SUNSET_GOLD",
        "ECHO_CAT",
        "CAT",
        "LEGACY",
        "BILLIE_EILISH",
        "SABRINA_CARPENTER",
      )
    removed.forEach { oldName ->
      assertFalse("Unexpected removed icon $oldName", names.contains(oldName))
      assertEquals(
        "Legacy saved preference $oldName should fall back safely to DEFAULT",
        AppIconType.DEFAULT,
        oldName.toEnum(defaultValue = AppIconType.DEFAULT),
      )
    }
  }
}
