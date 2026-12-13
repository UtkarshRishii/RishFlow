package com.music.echo.auth

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object HoverAuthPreferences {
  val AuthCompletedKey = booleanPreferencesKey("hover_auth_completed")
  val UidKey = stringPreferencesKey("hover_uid")
  val UsernameKey = stringPreferencesKey("hover_username")
  val DisplayNameKey = stringPreferencesKey("hover_display_name")
  val EmailKey = stringPreferencesKey("hover_email")
  val PhoneKey = stringPreferencesKey("hover_phone")
  val PhotoUrlKey = stringPreferencesKey("hover_photo_url")
  val AuthProviderKey = stringPreferencesKey("hover_auth_provider")
}

object HoverAuthValidators {
  private val USERNAME_REGEX = Regex("^[A-Za-z0-9_]{3,24}$")
  private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
  private val PHONE_E164_REGEX = Regex("^\\+[1-9][0-9]{6,15}$")

  fun isValidUsername(raw: String): Boolean = USERNAME_REGEX.matches(raw.trim())

  fun normalizeUsername(raw: String): String = raw.trim().lowercase()

  fun isValidEmail(raw: String): Boolean = EMAIL_REGEX.matches(raw.trim())

  fun formatPhoneE164(countryCode: String, phoneInput: String): String {
    val trimmed = phoneInput.trim()
    if (trimmed.startsWith("+")) {
      val digits = trimmed.drop(1).filter { it.isDigit() }
      return if (digits.isNotEmpty()) "+$digits" else ""
    }
    val ccDigits = countryCode.filter { it.isDigit() }
    val localDigits = trimmed.filter { it.isDigit() }.trimStart('0')
    if (ccDigits.isEmpty() || localDigits.isEmpty()) return ""
    return "+$ccDigits$localDigits"
  }

  fun isValidPhoneE164(phoneE164: String): Boolean = PHONE_E164_REGEX.matches(phoneE164.trim())

  fun isStrongPassword(password: String): Boolean = password.length >= 6

  fun isValidOtp(code: String): Boolean = code.trim().length == 6 && code.trim().all { it.isDigit() }
}

data class HoverUserProfile(
  val uid: String,
  val username: String,
  val usernameLower: String = username.lowercase(),
  val displayName: String = username,
  val email: String = "",
  val phoneNumber: String = "",
  val phoneVerified: Boolean = false,
  val photoUrl: String = "",
  val authProvider: String = "email",
  val role: String = "listener",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
) {
  fun toFirestoreMap(): Map<String, Any> =
    mapOf(
      "uid" to uid,
      "username" to username,
      "usernameLower" to username.lowercase(),
      "displayName" to displayName,
      "email" to email,
      "phoneNumber" to phoneNumber,
      "phoneVerified" to phoneVerified,
      "photoUrl" to photoUrl,
      "authProvider" to authProvider,
      "role" to role,
      "createdAt" to createdAt,
      "updatedAt" to updatedAt,
    )

  companion object {
    fun fromMap(uid: String, data: Map<String, Any?>?): HoverUserProfile? {
      if (data == null) return null
      val username = (data["username"] as? String).orEmpty()
      val phoneNumber = (data["phoneNumber"] as? String).orEmpty()
      val phoneVerified = (data["phoneVerified"] as? Boolean) ?: false
      return HoverUserProfile(
        uid = (data["uid"] as? String)?.ifBlank { uid } ?: uid,
        username = username,
        usernameLower = (data["usernameLower"] as? String)?.ifBlank { username.lowercase() }
          ?: username.lowercase(),
        displayName = (data["displayName"] as? String).orEmpty().ifBlank { username },
        email = (data["email"] as? String).orEmpty(),
        phoneNumber = phoneNumber,
        phoneVerified = phoneVerified,
        photoUrl = (data["photoUrl"] as? String).orEmpty(),
        authProvider = (data["authProvider"] as? String).orEmpty().ifBlank { "email" },
        role = (data["role"] as? String).orEmpty().ifBlank { "listener" },
        createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
        updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
      )
    }
  }
}

sealed interface HoverAuthSessionState {
  data object Loading : HoverAuthSessionState

  data object Unauthenticated : HoverAuthSessionState

  data class NeedsCompletion(
    val uid: String,
    val provider: String,
    val existingEmail: String = "",
    val existingDisplayName: String = "",
    val existingPhotoUrl: String = "",
    val existingPhone: String = "",
    val existingUsername: String = "",
    val phoneVerified: Boolean = false,
    val emailVerified: Boolean = false,
  ) : HoverAuthSessionState

  data class Authenticated(val profile: HoverUserProfile) : HoverAuthSessionState
}
