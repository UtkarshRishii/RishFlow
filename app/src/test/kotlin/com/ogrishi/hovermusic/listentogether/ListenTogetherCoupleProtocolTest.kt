package com.ogrishi.hovermusic.listentogether

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListenTogetherCoupleProtocolTest {

  @Test
  fun controlMessagesAreDetectedAndNormalChatIsIgnored() {
    assertTrue(ListenTogetherCoupleProtocol.isControlMessage("[HOVER_COUPLE:HEART]"))
    assertTrue(ListenTogetherCoupleProtocol.isControlMessage("  [HOVER_COUPLE:TOGGLE:1]  "))
    assertFalse(ListenTogetherCoupleProtocol.isControlMessage("Hey love, great song!"))
    assertFalse(ListenTogetherCoupleProtocol.isControlMessage("[HOVER_COUPLE:broken"))
  }

  @Test
  fun heartbeatMoodAndDedicationUpdateCoupleStateAccurately() {
    val initial = HoverCoupleState()

    val toggled =
      ListenTogetherCoupleProtocol.apply(
        current = initial,
        senderUsername = "Rishi",
        rawMessage = ListenTogetherCoupleProtocol.encodeToggle(true),
        timestampMs = 1_000L,
      )
    assertTrue(toggled.coupleModeEnabled)
    assertEquals(1_000L, toggled.sessionStartedAtMs)

    val pulsed =
      ListenTogetherCoupleProtocol.apply(
        current = toggled,
        senderUsername = "Partner",
        rawMessage = ListenTogetherCoupleProtocol.encodeHeartbeat(),
        timestampMs = 2_000L,
      )
    assertEquals(1, pulsed.heartbeatCount)
    assertEquals("Partner", pulsed.lastHeartbeatFrom)
    assertEquals(2_000L, pulsed.lastHeartbeatAtMs)

    val moodUpdated =
      ListenTogetherCoupleProtocol.apply(
        current = pulsed,
        senderUsername = "Partner",
        rawMessage = ListenTogetherCoupleProtocol.encodeMood(HoverCoupleMood.LATE_NIGHT),
        timestampMs = 3_000L,
      )
    assertEquals(HoverCoupleMood.LATE_NIGHT, moodUpdated.partnerMood)
    assertEquals("Partner", moodUpdated.partnerMoodBy)

    val dedicated =
      ListenTogetherCoupleProtocol.apply(
        current = moodUpdated,
        senderUsername = "Rishi",
        rawMessage = ListenTogetherCoupleProtocol.encodeNote("This chorus reminds me of us]\n"),
        timestampMs = 4_000L,
      )
    assertEquals("This chorus reminds me of us", dedicated.dedicationNote)
    assertEquals("Rishi", dedicated.dedicationAuthor)

    val cleared =
      ListenTogetherCoupleProtocol.apply(
        current = dedicated,
        senderUsername = "Rishi",
        rawMessage = ListenTogetherCoupleProtocol.encodeNote("   "),
        timestampMs = 5_000L,
      )
    assertNull(cleared.dedicationNote)
  }
}
