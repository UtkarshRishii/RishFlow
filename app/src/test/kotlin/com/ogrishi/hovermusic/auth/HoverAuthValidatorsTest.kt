package com.ogrishi.hovermusic.auth

import com.music.echo.auth.HoverAuthValidators
import com.music.echo.auth.HoverUserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoverAuthValidatorsTest {
  @Test
  fun `username validation enforces 3 to 24 alphanumeric underscore chars`() {
    assertTrue(HoverAuthValidators.isValidUsername("og_rishi"))
    assertTrue(HoverAuthValidators.isValidUsername("HoverMusic2026"))
    assertFalse(HoverAuthValidators.isValidUsername("ab"))
    assertFalse(HoverAuthValidators.isValidUsername("has space"))
    assertFalse(HoverAuthValidators.isValidUsername("bad@char"))
    assertEquals("og_rishi", HoverAuthValidators.normalizeUsername("  OG_Rishi "))
  }

  @Test
  fun `phone formatting produces valid E164 across formats`() {
    val e164 = HoverAuthValidators.formatPhoneE164("+91", "09876543210")
    assertEquals("+919876543210", e164)
    assertTrue(HoverAuthValidators.isValidPhoneE164(e164))

    val directPlus = HoverAuthValidators.formatPhoneE164("+91", "+1 (415) 555-2671")
    assertEquals("+14155552671", directPlus)
    assertTrue(HoverAuthValidators.isValidPhoneE164(directPlus))

    assertFalse(HoverAuthValidators.isValidPhoneE164("+0123"))
    assertFalse(HoverAuthValidators.isValidPhoneE164("123"))
  }

  @Test
  fun `otp, email, password, and profile defaults preserve validation rules`() {
    assertTrue(HoverAuthValidators.isValidOtp("123456"))
    assertFalse(HoverAuthValidators.isValidOtp("12345"))
    assertFalse(HoverAuthValidators.isValidOtp("12a456"))

    assertTrue(HoverAuthValidators.isValidEmail("workwithmrrishi@gmail.com"))
    assertFalse(HoverAuthValidators.isValidEmail("invalid-email"))

    assertTrue(HoverAuthValidators.isStrongPassword("secret12"))
    assertFalse(HoverAuthValidators.isStrongPassword("1234567"))

    val profile =
      HoverUserProfile(
        uid = "uid-1",
        username = "OgRishi",
        email = "workwithmrrishi@gmail.com",
        phoneNumber = "+919876543210",
        phoneVerified = true,
        authProvider = "google",
      )
    assertEquals("listener", profile.role)
    assertEquals("ogrishi", profile.usernameLower)
    assertEquals("OgRishi", profile.displayName)
    assertEquals("+919876543210", profile.phoneNumber)
    assertTrue(profile.phoneVerified)
    assertEquals("google", profile.authProvider)
  }
}
