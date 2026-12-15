package com.ogrishi.hovermusic.subscription

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyPlaybackLimitTest {

  @Test
  fun freeUserHasFiveSongsLimitAndAccurateRemainingCount() {
    val zero = DailyPlaybackLimitStatus(isPremium = false, songsPlayedToday = 0)
    assertEquals(5, zero.remainingSongsToday)
    assertFalse(zero.isLimitReached)

    val four = DailyPlaybackLimitStatus(isPremium = false, songsPlayedToday = 4)
    assertEquals(1, four.remainingSongsToday)
    assertFalse(four.isLimitReached)

    val five = DailyPlaybackLimitStatus(isPremium = false, songsPlayedToday = 5)
    assertEquals(0, five.remainingSongsToday)
    assertTrue(five.isLimitReached)
  }

  @Test
  fun premiumUserHasNoDailyCap() {
    val premium = DailyPlaybackLimitStatus(isPremium = true, songsPlayedToday = 25)
    assertFalse(premium.isLimitReached)
    assertTrue(premium.remainingSongsToday > 1000)
  }
}
