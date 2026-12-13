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
import com.clerk.api.signin.SignIn
import com.clerk.api.signin.attemptFirstFactor
import com.clerk.api.signin.attemptSecondFactor
import com.clerk.api.signin.resetPassword
import com.clerk.api.signin.sendEmailCode
import com.clerk.api.signin.sendMfaEmailCode
import com.clerk.api.signin.sendMfaPhoneCode
import com.clerk.api.signup.SignUp
import com.clerk.api.signup.attemptVerification
import com.clerk.api.signup.sendEmailCode
import com.clerk.api.signup.sendPhoneCode
import com.clerk.api.signup.update
import com.clerk.api.sso.OAuthProvider
import com.clerk.api.sso.OAuthResult
import com.clerk.api.user.User
import com.clerk.api.user.update
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import echo.music.iad1tya.utils.dataStore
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
  SIGNUP_PHONE,
  SIGNIN_EMAIL_FIRST,
  SIGNIN_PHONE_FIRST,
  SIGNIN_SECOND_EMAIL,
  SIGNIN_SECOND_PHONE,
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
    val existingPhone: String = "",
    val missingFields: Set<String> = setOf("username"),
  ) : HoverAuthFlowOutcome
}

@Singleton
class HoverAuthRepository @Inject constructor(
  @ApplicationContext private val context: Context,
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
        _sessionState.value =
          HoverAuthSessionState.Authenticated(
            HoverUserProfile(
              uid = cachedUid,
              username = cachedUsername,
              displayName = prefs[HoverAuthPreferences.DisplayNameKey].orEmpty().ifBlank { cachedUsername },
              email = prefs[HoverAuthPreferences.EmailKey].orEmpty(),
              phoneNumber = prefs[HoverAuthPreferences.PhoneKey].orEmpty(),
              phoneVerified = prefs[HoverAuthPreferences.PhoneKey].orEmpty().isNotBlank(),
              photoUrl = prefs[HoverAuthPreferences.PhotoUrlKey].orEmpty(),
              authProvider = prefs[HoverAuthPreferences.AuthProviderKey].orEmpty().ifBlank { "email" },
            ),
          )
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
    val profile =
      HoverUserProfile(
        uid = user.id,
        username = rawUsername,
        usernameLower = rawUsername.lowercase(),
        displayName = displayName,
        email = email,
        phoneNumber = phone,
        phoneVerified = phoneVerified,
        photoUrl = user.imageUrl,
        authProvider = provider,
        createdAt = user.createdAt ?: System.currentTimeMillis(),
        updatedAt = user.updatedAt,
      )
    cacheProfileLocally(profile)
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
        "Password must be at least 6 characters."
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
        val emailAttempt = signIn.sendMfaEmailCode()
        if (emailAttempt is ClerkResult.Success) {
          pendingSignIn = emailAttempt.value
          HoverAuthFlowOutcome.NeedsOtp(
            mode = HoverOtpMode.SIGNIN_SECOND_EMAIL,
            destinationLabel = signIn.identifier ?: fallbackLabel,
          )
        } else {
          val phonePrepared =
            signIn.sendMfaPhoneCode().requireSuccess("Two-factor verification code required.")
          pendingSignIn = phonePrepared
          HoverAuthFlowOutcome.NeedsOtp(
            mode = HoverOtpMode.SIGNIN_SECOND_PHONE,
            destinationLabel = signIn.identifier ?: fallbackLabel,
          )
        }
      }
      else -> throw IllegalStateException("Please complete sign-in verification to continue.")
    }
  }

  suspend fun requestPhoneOtp(phoneE164: String): Result<HoverAuthFlowOutcome> =
    runCatching {
      require(HoverAuthValidators.isValidPhoneE164(phoneE164)) {
        "Please enter a valid mobile number with country code."
      }

      val signInAttempt = Clerk.auth.signInWithOtp { phone = phoneE164 }
      if (signInAttempt is ClerkResult.Success) {
        val signIn = signInAttempt.value
        pendingSignIn = signIn
        pendingSignUp = null
        if (signIn.status == SignIn.Status.COMPLETE) {
          Clerk.user?.let { _sessionState.value = evaluateUser(it) }
          return@runCatching HoverAuthFlowOutcome.Authenticated
        }
        return@runCatching HoverAuthFlowOutcome.NeedsOtp(
          mode = HoverOtpMode.SIGNIN_PHONE_FIRST,
          destinationLabel = phoneE164,
        )
      }

      val signInErr =
        when (signInAttempt) {
          is ClerkResult.Failure ->
            (signInAttempt.error?.firstMessage()
                ?: signInAttempt.shortErrorMessageOrNull()
                ?: signInAttempt.errorMessage)
              .lowercase()
          is ClerkResult.Success -> ""
        }
      val notFound =
        signInErr.contains("couldn't find") ||
          signInErr.contains("not found") ||
          signInErr.contains("no account") ||
          signInErr.contains("identifier")
      if (!notFound) {
        if (signInErr.contains("unsupported country code") || signInErr.contains("country code")) {
          throw IllegalStateException(
            "SMS for this country code isn't enabled in your auth project yet. Enable this country's SMS region in your dashboard, or sign in with Google or Email.",
          )
        }
        signInAttempt.requireSuccess("Unable to send verification code.")
      }

      val createdResult = Clerk.auth.signUp { phone = phoneE164 }
      if (createdResult is ClerkResult.Failure) {
        val rawErr =
          (createdResult.error?.firstMessage()
              ?: createdResult.shortErrorMessageOrNull()
              ?: createdResult.errorMessage)
            .lowercase()
        if (rawErr.contains("unsupported country code") || rawErr.contains("country code")) {
          throw IllegalStateException(
            "SMS for this country code isn't enabled in your auth project yet. Enable this country's SMS region in your dashboard, or sign in with Google or Email.",
          )
        }
      }
      val created = createdResult.requireSuccess("Unable to register this phone number.")

      pendingSignUp = created
      pendingSignIn = null

      if (created.status == SignUp.Status.COMPLETE) {
        return@runCatching activateSignUpAndAuthenticate(created)
      }

      val prepared = created.sendPhoneCode().requireSuccess("Failed to send SMS verification code.")
      pendingSignUp = prepared
      HoverAuthFlowOutcome.NeedsOtp(
        mode = HoverOtpMode.SIGNUP_PHONE,
        destinationLabel = phoneE164,
      )
    }

  suspend fun resendOtp(mode: HoverOtpMode, destination: String): Result<Unit> =
    runCatching {
      when (mode) {
        HoverOtpMode.SIGNUP_EMAIL -> {
          val su = pendingSignUp ?: Clerk.auth.currentSignUp
            ?: throw IllegalStateException("Session expired. Please start again.")
          pendingSignUp = su.sendEmailCode().requireSuccess("Unable to resend code.")
        }
        HoverOtpMode.SIGNUP_PHONE -> {
          val su = pendingSignUp ?: Clerk.auth.currentSignUp
            ?: throw IllegalStateException("Session expired. Please start again.")
          pendingSignUp = su.sendPhoneCode().requireSuccess("Unable to resend SMS code.")
        }
        HoverOtpMode.SIGNIN_EMAIL_FIRST -> {
          val si = pendingSignIn ?: Clerk.auth.currentSignIn
            ?: throw IllegalStateException("Session expired. Please sign in again.")
          pendingSignIn = si.sendEmailCode().requireSuccess("Unable to resend code.")
        }
        HoverOtpMode.SIGNIN_PHONE_FIRST -> {
          val si = Clerk.auth.signInWithOtp { phone = destination }.requireSuccess("Unable to resend SMS code.")
          pendingSignIn = si
        }
        HoverOtpMode.SIGNIN_SECOND_EMAIL -> {
          val si = pendingSignIn ?: Clerk.auth.currentSignIn
            ?: throw IllegalStateException("Session expired. Please sign in again.")
          pendingSignIn = si.sendMfaEmailCode().requireSuccess("Unable to resend code.")
        }
        HoverOtpMode.SIGNIN_SECOND_PHONE -> {
          val si = pendingSignIn ?: Clerk.auth.currentSignIn
            ?: throw IllegalStateException("Session expired. Please sign in again.")
          pendingSignIn = si.sendMfaPhoneCode().requireSuccess("Unable to resend SMS code.")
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
        HoverOtpMode.SIGNUP_PHONE -> {
          val su = pendingSignUp ?: Clerk.auth.currentSignUp
            ?: throw IllegalStateException("Verification session expired. Request a new code.")
          val updated =
            su.attemptVerification(SignUp.AttemptVerificationParams.PhoneCode(code = cleanCode))
              .requireSuccess("Incorrect SMS verification code.")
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
        HoverOtpMode.SIGNIN_PHONE_FIRST -> {
          val si = pendingSignIn ?: Clerk.auth.currentSignIn
            ?: throw IllegalStateException("Sign-in session expired. Please try again.")
          val updated =
            si.attemptFirstFactor(SignIn.AttemptFirstFactorParams.PhoneCode(code = cleanCode))
              .requireSuccess("Incorrect SMS verification code.")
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
        HoverOtpMode.SIGNIN_SECOND_PHONE -> {
          val si = pendingSignIn ?: Clerk.auth.currentSignIn
            ?: throw IllegalStateException("Sign-in session expired. Please try again.")
          val updated =
            si.attemptSecondFactor(SignIn.AttemptSecondFactorParams.PhoneCode(code = cleanCode))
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
    val provider = defaultProvider ?: if (!signUp.phoneNumber.isNullOrBlank()) "phone" else "email"

    if ("email_address" in unverified && !signUp.emailAddress.isNullOrBlank()) {
      val prepared = signUp.sendEmailCode().requireSuccess("Failed to send email verification code.")
      pendingSignUp = prepared
      return HoverAuthFlowOutcome.NeedsOtp(
        mode = HoverOtpMode.SIGNUP_EMAIL,
        destinationLabel = signUp.emailAddress.orEmpty(),
      )
    }

    if ("phone_number" in unverified && !signUp.phoneNumber.isNullOrBlank()) {
      val preparedResult = signUp.sendPhoneCode()
      if (preparedResult is ClerkResult.Failure) {
        val rawErr =
          (preparedResult.error?.firstMessage()
              ?: preparedResult.shortErrorMessageOrNull()
              ?: preparedResult.errorMessage)
            .lowercase()
        if (rawErr.contains("unsupported country code") || rawErr.contains("country code")) {
          throw IllegalStateException(
            "SMS for this country code isn't enabled in your auth project yet. Enable this country's SMS region in your dashboard, or use an allowed country.",
          )
        }
      }
      val prepared = preparedResult.requireSuccess("Failed to send SMS verification code.")
      pendingSignUp = prepared
      return HoverAuthFlowOutcome.NeedsOtp(
        mode = HoverOtpMode.SIGNUP_PHONE,
        destinationLabel = signUp.phoneNumber.orEmpty(),
      )
    }

    return HoverAuthFlowOutcome.NeedsUsername(
      provider = provider,
      existingEmail = signUp.emailAddress.orEmpty(),
      existingUsername = signUp.username.orEmpty(),
      existingPhone = signUp.phoneNumber.orEmpty(),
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
                existingPhone = evaluated.existingPhone,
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
        "Password must be at least 6 characters."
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
    phoneE164Override: String? = null,
  ): Result<HoverAuthFlowOutcome> =
    runCatching {
      val cleanUsername = desiredUsername.trim()
      val cleanEmail = emailOverride?.trim()?.takeIf { it.isNotBlank() }
      val cleanPassword = passwordOverride?.takeIf { it.isNotBlank() }
      val cleanPhone = phoneE164Override?.trim()?.takeIf { it.isNotBlank() }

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
          "Please create a password (at least 6 characters) to continue."
        }
      }
      if ("phone_number" in missing && su.phoneNumber.isNullOrBlank()) {
        require(HoverAuthValidators.isValidPhoneE164(cleanPhone.orEmpty())) {
          "Please enter a valid mobile number with country code to continue."
        }
      }

      val usernameParam = cleanUsername.takeIf { it.isNotBlank() && it != su.username }
      val emailParam = cleanEmail.takeIf { !it.isNullOrBlank() && it != su.emailAddress }
      val passwordParam = cleanPassword
      val phoneParam = cleanPhone.takeIf { !it.isNullOrBlank() && it != su.phoneNumber }

      val nextSignUp =
        if (
          usernameParam == null &&
          emailParam == null &&
          passwordParam == null &&
          phoneParam == null
        ) {
          su
        } else {
          val updateResult =
            su.update(
              SignUp.SignUpUpdateParams.Standard(
                emailAddress = emailParam,
                password = passwordParam,
                username = usernameParam,
                phoneNumber = phoneParam,
              ),
            )
          if (updateResult is ClerkResult.Failure) {
            val rawErr =
              (updateResult.error?.firstMessage()
                  ?: updateResult.shortErrorMessageOrNull()
                  ?: updateResult.errorMessage)
                .lowercase()
            if (rawErr.contains("unsupported country code") || rawErr.contains("country code")) {
              throw IllegalStateException(
                "SMS for this country code isn't enabled in your auth project yet. Enable this country's SMS region in your dashboard, or disable mandatory Phone Number under Sign-up settings.",
              )
            }
          }
          updateResult.requireSuccess("Unable to update your profile.")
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

  suspend fun signOut() {
    pendingSignIn = null
    pendingSignUp = null
    resetSignIn = null
    runCatching { Clerk.auth.signOut() }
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
      throw IllegalStateException(msg, throwable)
    }
  }
