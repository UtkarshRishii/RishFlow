package echo.music.iad1tya.utils

import echo.music.iad1tya.extensions.toEnum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IconUtilsTest {
  @Test
  fun `curated icon set includes apple style and disco without legacy echo or celebrity clutter`() {
    val names = AppIconType.entries.map { it.name }.toSet()

    assertTrue(names.contains("DEFAULT"))
    assertTrue(names.contains("HOVER_WAVE"))
    assertTrue(names.contains("VINYL_NOIR"))
    assertTrue(names.contains("HOVER_HEADPHONES"))
    assertTrue(names.contains("APPLE_STYLE"))
    assertTrue(names.contains("DISCO"))
    assertTrue(names.contains("NEON_GLASS"))
    assertTrue(names.contains("AURORA_MIST"))
    assertTrue(names.contains("MINIMAL_MONO"))
    assertTrue(names.contains("SUNSET_GOLD"))
    assertTrue(names.contains("STATIC"))

    assertEquals(11, AppIconType.entries.size)

    val removed =
      listOf(
        "ECHO_CAT",
        "CAT",
        "LEGACY",
        "CRAZY_BLUE",
        "POOKIE",
        "SKY",
        "CRAFT",
        "SADIE",
        "BILLIE_EILISH",
        "SABRINA_CARPENTER",
        "SABRINA_CARPENTER_2",
        "MILLIE_BOBBY_BROWN",
      )
    removed.forEach { oldName ->
      assertFalse("Unexpected legacy icon $oldName", names.contains(oldName))
      assertEquals(
        "Legacy saved preference $oldName should fall back safely to DEFAULT",
        AppIconType.DEFAULT,
        oldName.toEnum(defaultValue = AppIconType.DEFAULT),
      )
    }
  }
}
