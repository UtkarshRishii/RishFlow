package com.music.echo.auth

import android.app.Activity
import android.content.Context
import androidx.datastore.preferences.core.edit
import com.clerk.api.Clerk
import com.clerk.api.network.model.error.ClerkErrorResponse
import com.clerk.api.network.model.error.firstMessage
import com.clerk.api.network.model.verification.Verification
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.network.serialization.errorMessage
import com.clerk.api.network.serialization.shortErrorMessageOrNull
import com.clerk.api.session.GetTokenOptions
import com.clerk.api.signin.SignIn
import com.clerk.api.signin.attemptFirstFactor
import com.clerk.api.signin.attemptSecondFactor
import com.clerk.api.signin.resetPassword
import com.clerk.api.signin.sendEmailCode
import com.clerk.api.signin.sendMfaEmailCode
import com.clerk.api.signup.SignUp
import com.clerk.api.signup.attemptVerification
import com.clerk.api.signup.sendEmailCode
import com.clerk.api.signup.update
import com.clerk.api.sso.OAuthProvider
import com.clerk.api.sso.OAuthResult
import com.clerk.api.user.User
import com.clerk.api.user.update
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.ogrishi.hovermusic.supabase.SupabaseRepository
import com.ogrishi.hovermusic.utils.dataStore
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface HoverAuthEntryPoint {
  fun hoverAuthRepository(): HoverAuthRepository
}

enum class HoverOtpMode {
  SIGNUP_EMAIL,
  SIGNIN_EMAIL_FIRST,
  SIGNIN_SECOND_EMAIL,
}

sealed interface HoverAuthFlowOutcome {
  data object Authenticated : HoverAuthFlowOutcome

  data class NeedsOtp(
    val mode: HoverOtpMode,
    val destinationLabel: String,
  ) : HoverAuthFlowOutcome

  data class NeedsUsername(
    val provider: String,
    val existingEmail: String = "",
    val existingUsername: String = "",
    val missingFields: Set<String> = setOf("username"),
  ) : HoverAuthFlowOutcome
}

@Singleton
class HoverAuthRepository @Inject constructor(
  @ApplicationContext private val context: Context,
  private val supabaseRepository: SupabaseRepository,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _sessionState = MutableStateFlow<HoverAuthSessionState>(HoverAuthSessionState.Loading)
  val sessionState: StateFlow<HoverAuthSessionState> = _sessionState.asStateFlow()

  private var pendingSignIn: SignIn? = null
  private var pendingSignUp: SignUp? = null
  private var resetSignIn: SignIn? = null

  init {
    scope.launch {
      // Optimistic cached session while network/client initializes so returning listeners enter smoothly
      val prefs = context.dataStore.data.first()
      val cachedCompleted = prefs[HoverAuthPreferences.AuthCompletedKey] == true
      val cachedUid = prefs[HoverAuthPreferences.UidKey].orEmpty()
      val cachedUsername = prefs[HoverAuthPreferences.UsernameKey].orEmpty()
      if (cachedCompleted && cachedUid.isNotBlank() && cachedUsername.isNotBlank()) {
        val cachedProfile =
          HoverUserProfile(
            uid = cachedUid,
            username = cachedUsername,
            displayName = prefs[HoverAuthPreferences.DisplayNameKey].orEmpty().ifBlank { cachedUsername },
            email = prefs[HoverAuthPreferences.EmailKey].orEmpty(),
            phoneNumber = prefs[HoverAuthPreferences.PhoneKey].orEmpty(),
            phoneVerified = prefs[HoverAuthPreferences.PhoneKey].orEmpty().isNotBlank(),
            photoUrl = prefs[HoverAuthPreferences.PhotoUrlKey].orEmpty(),
            authProvider = prefs[HoverAuthPreferences.AuthProviderKey].orEmpty().ifBlank { "email" },
          )
        _sessionState.value = HoverAuthSessionState.Authenticated(cachedProfile)
        scope.launch { supabaseRepository.syncAuthenticatedUser(cachedProfile) }
      }

      combine(Clerk.isInitialized, Clerk.userFlow, Clerk.initializationError) { initialized, user, initErr ->
        Triple(initialized, user, initErr)
      }.collect { (initialized, user, initErr) ->
        when {
          user != null -> {
            val resolved = evaluateUser(user)
            _sessionState.value = resolved
          }
          !initialized && initErr == null -> {
            // Preserve optimistic cached state while Clerk finishes hydrating
          }
          else -> {
            // If initialization failed completely while offline and cached profile exists, keep access;
            // if Clerk initialized cleanly with no user, require sign in.
            val current = _sessionState.value
            if (initialized || current !is HoverAuthSessionState.Authenticated) {
              _sessionState.value = HoverAuthSessionState.Unauthenticated
            }
          }
        }
      }
    }
  }

  private suspend fun evaluateUser(user: User): HoverAuthSessionState {
    val email = user.primaryEmailAddress?.emailAddress
      ?: user.emailAddresses?.firstOrNull()?.emailAddress
      ?: ""
    val phone = user.primaryPhoneNumber?.phoneNumber
      ?: user.phoneNumbers.firstOrNull()?.phoneNumber
      ?: ""
    val phoneVerified =
      user.primaryPhoneNumber?.verification?.status == Verification.Status.VERIFIED ||
        user.phoneNumbers.any { it.verification?.status == Verification.Status.VERIFIED }
    val emailVerified =
      user.primaryEmailAddress?.verification?.status == Verification.Status.VERIFIED ||
        user.emailAddresses?.any { it.verification?.status == Verification.Status.VERIFIED } == true

    val provider = inferProvider(user)
    val rawUsername = user.username.orEmpty().trim()
    if (rawUsername.isBlank()) {
      return HoverAuthSessionState.NeedsCompletion(
        uid = user.id,
        provider = provider,
        existingEmail = email,
        existingDisplayName = listOfNotNull(user.firstName, user.lastName).joinToString(" ").trim(),
        existingPhotoUrl = user.imageUrl,
        existingPhone = phone,
        existingUsername = "",
        phoneVerified = phoneVerified,
        emailVerified = emailVerified,
      )
    }

    val displayName =
      listOfNotNull(user.firstName, user.lastName).joinToString(" ").trim().ifBlank { rawUsername }
    val resolvedPhoto =
      supabaseRepository.customAvatarUrl.value?.takeIf { it.isNotBlank() }
        ?: user.imageUrl.orEmpty()
    val profile =
      HoverUserProfile(
        uid = user.id,
        username = rawUsername,
        usernameLower = rawUsername.lowercase(),
        displayName = displayName,
        email = email,
        phoneNumber = phone,
        phoneVerified = phoneVerified,
        photoUrl = resolvedPhoto,
        authProvider = provider,
        createdAt = user.createdAt ?: System.currentTimeMillis(),
        updatedAt = user.updatedAt,
      )
    cacheProfileLocally(profile)
    scope.launch {
      supabaseRepository.syncAuthenticatedUser(profile).onSuccess { serverAvatar ->
        if (!serverAvatar.isNullOrBlank() && serverAvatar != profile.photoUrl) {
          val updatedProfile = profile.copy(photoUrl = serverAvatar)
          cacheProfileLocally(updatedProfile)
          val current = _sessionState.value
          if (current is HoverAuthSessionState.Authenticated && current.profile.uid == profile.uid) {
            _sessionState.value = HoverAuthSessionState.Authenticated(updatedProfile)
          }
        }
      }
    }
    return HoverAuthSessionState.Authenticated(profile)
  }

  suspend fun signUpWithEmailPassword(
    email: String,
    password: String,
    username: String,
  ): Result<HoverAuthFlowOutcome> =
    runCatching {
      val cleanEmail = email.trim()
      val cleanUsername = username.trim()
      require(HoverAuthValidators.isValidUsername(cleanUsername)) {
        "Username must be 3-24 characters (letters, numbers, _)."
      }
      require(HoverAuthValidators.isValidEmail(cleanEmail)) {
        "Please enter a valid email address."
      }
      require(HoverAuthValidators.isStrongPassword(password)) {
        "Password must be at least 8 characters."
      }

      val created =
        Clerk.auth.signUp {
          this.email = cleanEmail
          this.password = password
          this.username = cleanUsername
        }.requireSuccess("Unable to create account.")

      pendingSignUp = created
      pendingSignIn = null

      if (created.status == SignUp.Status.COMPLETE) {
        return@runCatching activateSignUpAndAuthenticate(created)
      }

      val unverified = created.unverifiedFields.map { it.lowercase() }
      if ("email_address" in unverified || created.missingFields.isEmpty()) {
        val prepared = created.sendEmailCode().requireSuccess("Failed to send verification code.")
        pendingSignUp = prepared
        return@runCatching HoverAuthFlowOutcome.NeedsOtp(
          mode = HoverOtpMode.SIGNUP_EMAIL,
          destinationLabel = cleanEmail,
        )
      }

      resolveSignUpState(created)
    }

  suspend fun signInWithEmailPassword(
    identifier: String,
    password: String,
  ): Result<HoverAuthFlowOutcome> =
    runCatching {
      val cleanIdentifier = identifier.trim()
      require(cleanIdentifier.isNotBlank()) { "Please enter your email or username." }
      require(password.isNotEmpty()) { "Please enter your password." }

      val signIn =
        Clerk.auth.signInWithPassword {
          this.identifier = cleanIdentifier
          this.password = password
        }.requireSuccess("Invalid email/username or password.")

      pendingSignIn = signIn
      pendingSignUp = null
      resolveSignInState(signIn, fallbackLabel = cleanIdentifier)
    }

  private suspend fun resolveSignInState(
    signIn: SignIn,
    fallbackLabel: String,
  ): HoverAuthFlowOutcome {
    return when (signIn.status) {
      SignIn.Status.COMPLETE -> {
        pendingSignIn = null
        Clerk.user?.let { _sessionState.value = evaluateUser(it) }
        HoverAuthFlowOutcome.Authenticated
      }
      SignIn.Status.NEEDS_FIRST_FACTOR -> {
        val prepared = signIn.sendEmailCode().requireSuccess("Verification code required to continue.")
        pendingSignIn = prepared
        HoverAuthFlowOutcome.NeedsOtp(
          mode = HoverOtpMode.SIGNIN_EMAIL_FIRST,
          destinationLabel = signIn.identifier ?: fallbackLabel,
        )
      }
      SignIn.Status.NEEDS_SECOND_FACTOR,
      SignIn.Status.NEEDS_CLIENT_TRUST -> {
        val emailAttempt = signIn.sendMfaEmailCode().requireSuccess("Email verification code required to continue.")
        pendingSignIn = emailAttempt
        HoverAuthFlowOutcome.NeedsOtp(
          mode = HoverOtpMode.SIGNIN_SECOND_EMAIL,
          destinationLabel = signIn.identifier ?: fallbackLabel,
        )
      }
      else -> throw IllegalStateException("Please complete email verification to continue.")
    }
  }

  suspend fun requestEmailOtpSignIn(email: String): Result<HoverAuthFlowOutcome> =
    runCatching {
      val cleanEmail = email.trim()
      require(HoverAuthValidators.isValidEmail(cleanEmail)) {
        "Please enter a valid Gmail or email address."
      }

      val attempt = Clerk.auth.signInWithOtp { this.email = cleanEmail }
      if (attempt is ClerkResult.Success) {
        val signIn = attempt.value
        pendingSignIn = signIn
        pendingSignUp = null
        if (signIn.status == SignIn.Status.COMPLETE) {
          Clerk.user?.let { _sessionState.value = evaluateUser(it) }
          return@runCatching HoverAuthFlowOutcome.Authenticated
        }
        return@runCatching HoverAuthFlowOutcome.NeedsOtp(
          mode = HoverOtpMode.SIGNIN_EMAIL_FIRST,
          destinationLabel = signIn.identifier ?: cleanEmail,
        )
      }

      val errMsg =
        when (attempt) {
          is ClerkResult.Failure ->
            (attempt.error?.firstMessage()
                ?: attempt.shortErrorMessageOrNull()
                ?: attempt.errorMessage)
              .lowercase()
          is ClerkResult.Success -> ""
        }
      val notFound =
        errMsg.contains("couldn't find") ||
          errMsg.contains("not found") ||
          errMsg.contains("no account") ||
          errMsg.contains("identifier")
      if (notFound) {
        throw IllegalStateException(
          "No account found for $cleanEmail yet. Switch to Sign Up above to create one and verify via Gmail OTP.",
        )
      }
      attempt.requireSuccess("Unable to send Gmail/Email OTP.")
      throw IllegalStateException("Unable to send Gmail/Email OTP.")
    }

  suspend fun resendOtp(mode: HoverOtpMode, destination: String): Result<Unit> =
    runCatching {
      when (mode) {
        HoverOtpMode.SIGNUP_EMAIL -> {
          val su = pendingSignUp ?: Clerk.auth.currentSignUp
            ?: throw IllegalStateException("Session expired. Please start again.")
          pendingSignUp = su.sendEmailCode().requireSuccess("Unable to resend code.")
        }
        HoverOtpMode.SIGNIN_EMAIL_FIRST -> {
          val si = pendingSignIn ?: Clerk.auth.currentSignIn
          pendingSignIn =
            if (si != null) {
              si.sendEmailCode().requireSuccess("Unable to resend code.")
            } else {
              Clerk.auth.signInWithOtp { this.email = destination }.requireSuccess("Unable to resend code.")
            }
        }
        HoverOtpMode.SIGNIN_SECOND_EMAIL -> {
          val si = pendingSignIn ?: Clerk.auth.currentSignIn
            ?: throw IllegalStateException("Session expired. Please sign in again.")
          pendingSignIn = si.sendMfaEmailCode().requireSuccess("Unable to resend code.")
        }
      }
      Unit
    }

  suspend fun verifyOtp(mode: HoverOtpMode, code: String): Result<HoverAuthFlowOutcome> =
    runCatching {
      val cleanCode = code.trim()
      require(HoverAuthValidators.isValidOtp(cleanCode)) { "Enter the 6-digit verification code." }

      when (mode) {
        HoverOtpMode.SIGNUP_EMAIL -> {
          val su = pendingSignUp ?: Clerk.auth.currentSignUp
            ?: throw IllegalStateException("Verification session expired. Request a new code.")
          val updated =
            su.attemptVerification(SignUp.AttemptVerificationParams.EmailCode(code = cleanCode))
              .requireSuccess("Incorrect verification code.")
          pendingSignUp = updated
          resolveSignUpState(updated)
        }
        HoverOtpMode.SIGNIN_EMAIL_FIRST -> {
          val si = pendingSignIn ?: Clerk.auth.currentSignIn
            ?: throw IllegalStateException("Sign-in session expired. Please try again.")
          val updated =
            si.attemptFirstFactor(SignIn.AttemptFirstFactorParams.EmailCode(code = cleanCode))
              .requireSuccess("Incorrect verification code.")
          pendingSignIn = updated
          resolveSignInState(updated, si.identifier.orEmpty())
        }
        HoverOtpMode.SIGNIN_SECOND_EMAIL -> {
          val si = pendingSignIn ?: Clerk.auth.currentSignIn
            ?: throw IllegalStateException("Sign-in session expired. Please try again.")
          val updated =
            si.attemptSecondFactor(SignIn.AttemptSecondFactorParams.EmailCode(code = cleanCode))
              .requireSuccess("Incorrect verification code.")
          pendingSignIn = updated
          resolveSignInState(updated, si.identifier.orEmpty())
        }
      }
    }

  private suspend fun activateSignUpAndAuthenticate(signUp: SignUp): HoverAuthFlowOutcome {
    pendingSignUp = null
    if (Clerk.user == null) {
      signUp.createdSessionId?.let { sessionId ->
        runCatching { Clerk.auth.setActive(sessionId = sessionId) }
      }
    }
    val signedInUser = Clerk.user ?: Clerk.userFlow.first { it != null }
    signedInUser?.let { _sessionState.value = evaluateUser(it) }
    return HoverAuthFlowOutcome.Authenticated
  }

  private suspend fun resolveSignUpState(
    signUp: SignUp,
    defaultProvider: String? = null,
  ): HoverAuthFlowOutcome {
    if (signUp.status == SignUp.Status.COMPLETE) {
      return activateSignUpAndAuthenticate(signUp)
    }

    val missing = signUp.missingFields.map { it.lowercase() }.toSet()
    val unverified = signUp.unverifiedFields.map { it.lowercase() }.toSet()
    val provider = defaultProvider ?: "email"

    if ("email_address" in unverified && !signUp.emailAddress.isNullOrBlank()) {
      val prepared = signUp.sendEmailCode().requireSuccess("Failed to send email verification code.")
      pendingSignUp = prepared
      return HoverAuthFlowOutcome.NeedsOtp(
        mode = HoverOtpMode.SIGNUP_EMAIL,
        destinationLabel = signUp.emailAddress.orEmpty(),
      )
    }

    if ("phone_number" in missing || "phone_number" in unverified) {
      throw IllegalStateException(
        "Phone number is still required in your auth project settings. Turn OFF 'Required' for Phone Number under User & Authentication so Gmail OTP and Google sign-in can complete directly.",
      )
    }

    return HoverAuthFlowOutcome.NeedsUsername(
      provider = provider,
      existingEmail = signUp.emailAddress.orEmpty(),
      existingUsername = signUp.username.orEmpty(),
      missingFields = if (missing.isEmpty()) setOf("username") else missing,
    )
  }

  suspend fun signInWithGoogle(@Suppress("UNUSED_PARAMETER") activity: Activity): Result<HoverAuthFlowOutcome> =
    runCatching {
      val result =
        Clerk.auth.signInWithOAuth(OAuthProvider.GOOGLE)
          .requireSuccess("Google sign-in failed or was cancelled.")

      when (val outcome = result.outcome) {
        is OAuthResult.Outcome.SignIn -> {
          pendingSignIn = outcome.signIn
          pendingSignUp = null
          resolveSignInState(outcome.signIn, "Google")
        }
        is OAuthResult.Outcome.SignUp -> {
          pendingSignUp = outcome.signUp
          pendingSignIn = null
          resolveSignUpState(outcome.signUp, defaultProvider = "google")
        }
        OAuthResult.Outcome.Empty -> {
          val user = Clerk.user
          if (user != null) {
            val evaluated = evaluateUser(user)
            _sessionState.value = evaluated
            if (evaluated is HoverAuthSessionState.NeedsCompletion) {
              HoverAuthFlowOutcome.NeedsUsername(
                provider = evaluated.provider,
                existingEmail = evaluated.existingEmail,
                existingUsername = evaluated.existingUsername,
                missingFields = setOf("username"),
              )
            } else {
              HoverAuthFlowOutcome.Authenticated
            }
          } else {
            throw IllegalStateException("Google sign-in did not complete. Please try again.")
          }
        }
      }
    }

  suspend fun startPasswordReset(email: String): Result<Unit> =
    runCatching {
      val cleanEmail = email.trim()
      require(HoverAuthValidators.isValidEmail(cleanEmail)) {
        "Enter a valid email address first."
      }
      val signIn =
        SignIn.create(SignIn.CreateParams.Strategy.ResetPasswordEmailCode(identifier = cleanEmail))
          .requireSuccess("Unable to start password reset.")
      resetSignIn = signIn
      Unit
    }

  suspend fun completePasswordReset(code: String, newPassword: String): Result<HoverAuthFlowOutcome> =
    runCatching {
      val cleanCode = code.trim()
      require(HoverAuthValidators.isValidOtp(cleanCode)) { "Enter the 6-digit reset code." }
      require(HoverAuthValidators.isStrongPassword(newPassword)) {
        "Password must be at least 8 characters."
      }
      val si = resetSignIn ?: throw IllegalStateException("Reset session expired. Request a new code.")
      val verified =
        si.attemptFirstFactor(SignIn.AttemptFirstFactorParams.ResetPasswordEmailCode(code = cleanCode))
          .requireSuccess("Invalid reset code.")
      val completed =
        verified.resetPassword(newPassword = newPassword, signOutOfOtherSessions = true)
          .requireSuccess("Unable to update password.")
      resetSignIn = null
      resolveSignInState(completed, completed.identifier.orEmpty())
    }

  suspend fun completeUsernameSetup(
    desiredUsername: String,
    emailOverride: String? = null,
    passwordOverride: String? = null,
  ): Result<HoverAuthFlowOutcome> =
    runCatching {
      val cleanUsername = desiredUsername.trim()
      val cleanEmail = emailOverride?.trim()?.takeIf { it.isNotBlank() }
      val cleanPassword = passwordOverride?.takeIf { it.isNotBlank() }

      val activeUser = Clerk.user
      if (activeUser != null) {
        require(HoverAuthValidators.isValidUsername(cleanUsername)) {
          "Username must be 3-24 characters (letters, numbers, _)."
        }
        val updatedUser =
          activeUser.update(User.UpdateParams(username = cleanUsername))
            .requireSuccess("Unable to save username. Try another handle.")
        val evaluated = evaluateUser(updatedUser)
        _sessionState.value = evaluated
        if (evaluated !is HoverAuthSessionState.Authenticated) {
          throw IllegalStateException("Profile update incomplete.")
        }
        return@runCatching HoverAuthFlowOutcome.Authenticated
      }

      val su = pendingSignUp ?: Clerk.auth.currentSignUp
        ?: throw IllegalStateException("Sign-up session missing. Please sign in again.")

      val missing = su.missingFields.map { it.lowercase() }.toSet()
      if ("phone_number" in missing) {
        throw IllegalStateException(
          "Phone number is still required in your auth project settings. Turn OFF 'Required' for Phone Number under User & Authentication so Gmail OTP and Google sign-in can complete directly.",
        )
      }
      if ("username" in missing || cleanUsername.isNotBlank()) {
        require(HoverAuthValidators.isValidUsername(cleanUsername)) {
          "Username must be 3-24 characters (letters, numbers, _)."
        }
      }
      if ("email_address" in missing && su.emailAddress.isNullOrBlank()) {
        require(HoverAuthValidators.isValidEmail(cleanEmail.orEmpty())) {
          "Please enter a valid email address to continue."
        }
      }
      if ("password" in missing) {
        require(HoverAuthValidators.isStrongPassword(cleanPassword.orEmpty())) {
          "Please create a password (at least 8 characters) to continue."
        }
      }

      val usernameParam = cleanUsername.takeIf { it.isNotBlank() && it != su.username }
      val emailParam = cleanEmail.takeIf { !it.isNullOrBlank() && it != su.emailAddress }
      val passwordParam = cleanPassword

      val nextSignUp =
        if (usernameParam == null && emailParam == null && passwordParam == null) {
          su
        } else {
          su.update(
            SignUp.SignUpUpdateParams.Standard(
              emailAddress = emailParam,
              password = passwordParam,
              username = usernameParam,
            ),
          ).requireSuccess("Unable to update your profile.")
        }

      pendingSignUp = nextSignUp
      resolveSignUpState(nextSignUp)
    }

  suspend fun updateUsername(desiredUsername: String): Result<HoverUserProfile> =
    runCatching {
      val cleanUsername = desiredUsername.trim()
      require(HoverAuthValidators.isValidUsername(cleanUsername)) {
        "Username must be 3-24 characters (letters, numbers, _)."
      }
      val activeUser = Clerk.user ?: throw IllegalStateException("Please sign in again.")
      val updatedUser =
        activeUser.update(User.UpdateParams(username = cleanUsername))
          .requireSuccess("Unable to save username. Try another handle.")
      val evaluated = evaluateUser(updatedUser)
      _sessionState.value = evaluated
      (evaluated as? HoverAuthSessionState.Authenticated)?.profile
        ?: throw IllegalStateException("Profile update incomplete.")
    }

  suspend fun getSessionJwt(forceRefresh: Boolean = false): String? =
    when (val res = runCatching { Clerk.auth.getToken(GetTokenOptions(skipCache = forceRefresh)) }.getOrNull()) {
      is ClerkResult.Success -> res.value.takeIf { it.isNotBlank() }
      else -> null
    }

  suspend fun updateAvatarBytes(jpegBytes: ByteArray): Result<String> {
    val activeState = _sessionState.value as? HoverAuthSessionState.Authenticated
    val uid =
      Clerk.user?.id
        ?: activeState?.profile?.uid
        ?: context.dataStore.data.first()[HoverAuthPreferences.UidKey].orEmpty()
    return supabaseRepository.uploadAvatarAndSync(uid, jpegBytes).onSuccess { publicUrl ->
      val currentProfile =
        activeState?.profile
          ?: run {
            val prefs = context.dataStore.data.first()
            val uname = prefs[HoverAuthPreferences.UsernameKey].orEmpty()
            if (uid.isNotBlank() && uname.isNotBlank()) {
              HoverUserProfile(
                uid = uid,
                username = uname,
                displayName = prefs[HoverAuthPreferences.DisplayNameKey].orEmpty().ifBlank { uname },
                email = prefs[HoverAuthPreferences.EmailKey].orEmpty(),
                photoUrl = publicUrl,
                authProvider = prefs[HoverAuthPreferences.AuthProviderKey].orEmpty().ifBlank { "email" },
              )
            } else {
              null
            }
          }
      if (currentProfile != null) {
        val nextProfile = currentProfile.copy(photoUrl = publicUrl)
        cacheProfileLocally(nextProfile)
        _sessionState.value = HoverAuthSessionState.Authenticated(nextProfile)
      }
    }
  }

  suspend fun signOut() {
    pendingSignIn = null
    pendingSignUp = null
    resetSignIn = null
    runCatching { Clerk.auth.signOut() }
    runCatching { supabaseRepository.clearLocalUserCaches() }
    context.dataStore.edit { prefs ->
      prefs[HoverAuthPreferences.AuthCompletedKey] = false
      prefs.remove(HoverAuthPreferences.UidKey)
      prefs.remove(HoverAuthPreferences.UsernameKey)
      prefs.remove(HoverAuthPreferences.DisplayNameKey)
      prefs.remove(HoverAuthPreferences.EmailKey)
      prefs.remove(HoverAuthPreferences.PhoneKey)
      prefs.remove(HoverAuthPreferences.PhotoUrlKey)
      prefs.remove(HoverAuthPreferences.AuthProviderKey)
    }
    _sessionState.value = HoverAuthSessionState.Unauthenticated
  }

  private suspend fun cacheProfileLocally(profile: HoverUserProfile) {
    context.dataStore.edit { prefs ->
      prefs[HoverAuthPreferences.AuthCompletedKey] = true
      prefs[HoverAuthPreferences.UidKey] = profile.uid
      prefs[HoverAuthPreferences.UsernameKey] = profile.username
      prefs[HoverAuthPreferences.DisplayNameKey] = profile.displayName
      prefs[HoverAuthPreferences.EmailKey] = profile.email
      prefs[HoverAuthPreferences.PhoneKey] = profile.phoneNumber
      prefs[HoverAuthPreferences.PhotoUrlKey] = profile.photoUrl
      prefs[HoverAuthPreferences.AuthProviderKey] = profile.authProvider
    }
  }

  private fun inferProvider(user: User): String {
    val googleAccount = user.externalAccounts?.any { it.provider.contains("google", ignoreCase = true) } == true
    return when {
      googleAccount -> "google"
      user.primaryPhoneNumber != null && user.primaryEmailAddress == null -> "phone"
      else -> "email"
    }
  }
}

private fun <T : Any> ClerkResult<T, ClerkErrorResponse>.requireSuccess(fallbackMessage: String): T =
  when (this) {
    is ClerkResult.Success -> value
    is ClerkResult.Failure -> {
      val msg =
        error?.firstMessage()
          ?: shortErrorMessageOrNull()
          ?: errorMessage.takeIf { it.isNotBlank() }
          ?: throwable?.localizedMessage
          ?: fallbackMessage
      val friendlyMsg =
        when {
          msg.contains("native api disabled", ignoreCase = true) ->
            "Clerk Native API is disabled on clerk.hovermusic.space. Enable Native API in Clerk Dashboard -> Configure -> Developers -> Native applications."
          msg.contains("oauth", ignoreCase = true) && msg.contains("disabled", ignoreCase = true) ->
            "Google Sign-In needs a Google OAuth Client ID & Secret in Clerk Production Dashboard, or continue with Gmail / Email OTP."
          else -> msg
        }
      throw IllegalStateException(friendlyMsg, throwable)
    }
  }
