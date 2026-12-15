package com.ogrishi.hovermusic.listentogether

enum class HoverCoupleMood(
  val code: String,
  val label: String,
  val badge: String,
) {
  VIBING(code = "vibing", label = "Vibing Together", badge = "Vibe"),
  MISSING_YOU(code = "missing", label = "Missing You", badge = "Close"),
  LATE_NIGHT(code = "night", label = "Late Night", badge = "Night"),
  JUST_US(code = "duo", label = "Just Us Two", badge = "Duo");

  companion object {
    fun fromCode(raw: String): HoverCoupleMood? = entries.firstOrNull { it.code.equals(raw.trim(), ignoreCase = true) }
  }
}

data class HoverCoupleState(
  val coupleModeEnabled: Boolean = false,
  val heartbeatCount: Int = 0,
  val lastHeartbeatFrom: String? = null,
  val lastHeartbeatAtMs: Long = 0L,
  val partnerMood: HoverCoupleMood? = null,
  val partnerMoodBy: String? = null,
  val dedicationNote: String? = null,
  val dedicationAuthor: String? = null,
  val sessionStartedAtMs: Long = 0L,
  val syncedTracksCount: Int = 0,
)

object ListenTogetherCoupleProtocol {
  private const val PREFIX = "[HOVER_COUPLE:"
  private const val SUFFIX = "]"

  fun isControlMessage(raw: String): Boolean = raw.trim().startsWith(PREFIX) && raw.trim().endsWith(SUFFIX)

  fun encodeToggle(enabled: Boolean): String = "${PREFIX}TOGGLE:${if (enabled) "1" else "0"}$SUFFIX"

  fun encodeHeartbeat(): String = "${PREFIX}HEART$SUFFIX"

  fun encodeMood(mood: HoverCoupleMood): String = "${PREFIX}MOOD:${mood.code}$SUFFIX"

  fun encodeNote(note: String): String {
    val sanitized = note.replace("\n", " ").replace("]", "").trim().take(120)
    return "${PREFIX}NOTE:$sanitized$SUFFIX"
  }

  fun apply(
    current: HoverCoupleState,
    senderUsername: String,
    rawMessage: String,
    timestampMs: Long,
  ): HoverCoupleState {
    val trimmed = rawMessage.trim()
    if (!isControlMessage(trimmed)) return current
    val payload = trimmed.removePrefix(PREFIX).removeSuffix(SUFFIX)
    val sender = senderUsername.ifBlank { "Partner" }
    return when {
      payload.startsWith("TOGGLE:") -> {
        val enabled = payload.removePrefix("TOGGLE:") == "1"
        current.copy(
          coupleModeEnabled = enabled,
          sessionStartedAtMs =
            if (enabled && current.sessionStartedAtMs == 0L) timestampMs else current.sessionStartedAtMs,
        )
      }
      payload == "HEART" ->
        current.copy(
          coupleModeEnabled = true,
          heartbeatCount = current.heartbeatCount + 1,
          lastHeartbeatFrom = sender,
          lastHeartbeatAtMs = timestampMs,
          sessionStartedAtMs =
            if (current.sessionStartedAtMs == 0L) timestampMs else current.sessionStartedAtMs,
        )
      payload.startsWith("MOOD:") -> {
        val mood = HoverCoupleMood.fromCode(payload.removePrefix("MOOD:"))
        current.copy(
          coupleModeEnabled = true,
          partnerMood = mood ?: current.partnerMood,
          partnerMoodBy = sender,
          sessionStartedAtMs =
            if (current.sessionStartedAtMs == 0L) timestampMs else current.sessionStartedAtMs,
        )
      }
      payload.startsWith("NOTE:") -> {
        val note = payload.removePrefix("NOTE:").trim()
        current.copy(
          coupleModeEnabled = true,
          dedicationNote = note.takeIf { it.isNotBlank() },
          dedicationAuthor = if (note.isNotBlank()) sender else null,
          sessionStartedAtMs =
            if (current.sessionStartedAtMs == 0L) timestampMs else current.sessionStartedAtMs,
        )
      }
      else -> current
    }
  }
}
