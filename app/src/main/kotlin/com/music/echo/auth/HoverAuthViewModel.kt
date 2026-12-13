package com.music.echo.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HoverAuthStep {
  LANDING,
  EMAIL_FLOW,
  EMAIL_VERIFY,
  PHONE_FLOW,
  OTP_VERIFY,
  COMPLETE_PROFILE,
}

data class HoverAuthUiState(
  val step: HoverAuthStep = HoverAuthStep.LANDING,
  val isEmailSignUpMode: Boolean = true,
  val username: String = "",
  val email: String = "",
  val password: String = "",
  val countryCode: String = "+91",
  val phoneLocal: String = "",
  val formattedPhoneE164: String = "",
  val otpCode: String = "",
  val verificationId: String? = null,
  val resendSecondsLeft: Int = 0,
  val isBusy: Boolean = false,
  val isUsernameChecking: Boolean = false,
  val usernameStatusText: String? = null,
  val usernameIsAvailable: Boolean? = null,
  val errorMessage: String? = null,
  val infoMessage: String? = null,
  val activeProvider: String = "email",
)

@HiltViewModel
class HoverAuthViewModel @Inject constructor(
  private val repository: HoverAuthRepository,
) : ViewModel() {

  val sessionState: StateFlow<HoverAuthSessionState> = repository.sessionState

  private val _uiState = MutableStateFlow(HoverAuthUiState())
  val uiState: StateFlow<HoverAuthUiState> = _uiState.asStateFlow()

  private var resendToken: PhoneAuthProvider.ForceResendingToken? = null
  private var countdownJob: Job? = null
  private var usernameCheckJob: Job? = null

  init {
    viewModelScope.launch {
      repository.sessionState.collect { session ->
        if (session is HoverAuthSessionState.NeedsCompletion) {
          _uiState.update { cur ->
            if (cur.isBusy || cur.step == HoverAuthStep.OTP_VERIFY || cur.step == HoverAuthStep.EMAIL_FLOW || cur.step == HoverAuthStep.EMAIL_VERIFY) {
              cur
            } else {
              val nextStep =
                if (session.provider == "email" && !session.emailVerified) {
                  HoverAuthStep.EMAIL_VERIFY
                } else {
                  HoverAuthStep.COMPLETE_PROFILE
                }
              cur.copy(
                step = nextStep,
                activeProvider = session.provider,
                email = cur.email.ifBlank { session.existingEmail },
                username = cur.username.ifBlank { session.existingUsername },
                isBusy = false,
              )
            }
          }
        }
      }
    }
  }

  fun goToStep(step: HoverAuthStep, isEmailSignUp: Boolean? = null) {
    _uiState.update { cur ->
      cur.copy(
        step = step,
        isEmailSignUpMode = isEmailSignUp ?: cur.isEmailSignUpMode,
        errorMessage = null,
        infoMessage = null,
      )
    }
  }

  fun updateUsername(value: String) {
    val filtered = value.filter { it.isLetterOrDigit() || it == '_' }.take(24)
    _uiState.update {
      it.copy(
        username = filtered,
        usernameStatusText = null,
        usernameIsAvailable = null,
        errorMessage = null,
      )
    }
    usernameCheckJob?.cancel()
    if (filtered.length >= 3) {
      val uid = (sessionState.value as? HoverAuthSessionState.NeedsCompletion)?.uid
      usernameCheckJob =
        viewModelScope.launch {
          delay(350)
          _uiState.update { it.copy(isUsernameChecking = true) }
          repository
            .isUsernameAvailable(filtered, currentUid = uid)
            .onSuccess { available ->
              _uiState.update {
                it.copy(
                  isUsernameChecking = false,
                  usernameIsAvailable = available,
                  usernameStatusText =
                    if (available) "@$filtered is available" else "@$filtered is already taken",
                )
              }
            }
            .onFailure {
              _uiState.update { it.copy(isUsernameChecking = false) }
            }
        }
    }
  }

  fun updateEmail(value: String) {
    _uiState.update { it.copy(email = value, errorMessage = null) }
  }

  fun updatePassword(value: String) {
    _uiState.update { it.copy(password = value, errorMessage = null) }
  }

  fun updateCountryCode(value: String) {
    val clean = "+" + value.filter { it.isDigit() }.take(4)
    _uiState.update { it.copy(countryCode = if (clean == "+") "+" else clean, errorMessage = null) }
  }

  fun updatePhoneLocal(value: String) {
    val clean = value.filter { it.isDigit() || it == '+' }.take(16)
    _uiState.update { it.copy(phoneLocal = clean, errorMessage = null) }
  }

  fun updateOtpCode(value: String) {
    val clean = value.filter { it.isDigit() }.take(6)
    _uiState.update { it.copy(otpCode = clean, errorMessage = null) }
  }

  fun continueWithGoogle(activity: Activity) {
    _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
    viewModelScope.launch {
      repository
        .signInWithGoogle(activity)
        .onSuccess { newState ->
          when (newState) {
            is HoverAuthSessionState.NeedsCompletion -> {
              _uiState.update {
                it.copy(
                  isBusy = false,
                  step = HoverAuthStep.COMPLETE_PROFILE,
                  activeProvider = "google",
                  email = newState.existingEmail,
                  username = newState.existingUsername,
                  infoMessage = "Pick your Hover @username to enter Hover Music.",
                )
              }
            }
            else -> _uiState.update { it.copy(isBusy = false) }
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun submitEmailFlow(activity: Activity) {
    val state = _uiState.value
    if (!HoverAuthValidators.isValidEmail(state.email)) {
      _uiState.update { it.copy(errorMessage = "Please enter a valid email address.") }
      return
    }

    if (!state.isEmailSignUpMode) {
      if (state.password.isBlank()) {
        _uiState.update { it.copy(errorMessage = "Please enter your password.") }
        return
      }
      _uiState.update { it.copy(isBusy = true, errorMessage = null) }
      viewModelScope.launch {
        repository
          .signInWithEmailPassword(state.email, state.password)
          .onSuccess { newState ->
            when (newState) {
              is HoverAuthSessionState.NeedsCompletion -> {
                val targetStep =
                  if (!newState.emailVerified) HoverAuthStep.EMAIL_VERIFY
                  else HoverAuthStep.COMPLETE_PROFILE
                _uiState.update {
                  it.copy(
                    isBusy = false,
                    step = targetStep,
                    activeProvider = "email",
                    username = newState.existingUsername,
                    infoMessage =
                      if (targetStep == HoverAuthStep.EMAIL_VERIFY) {
                        "Verify the email link sent to ${state.email.trim()}, then tap Continue."
                      } else {
                        "Pick your Hover @username to complete setup."
                      },
                  )
                }
              }
              else -> _uiState.update { it.copy(isBusy = false) }
            }
          }
          .onFailure { err ->
            _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
          }
      }
      return
    }

    if (!HoverAuthValidators.isValidUsername(state.username)) {
      _uiState.update { it.copy(errorMessage = "Username must be 3-24 characters (letters, numbers, _).") }
      return
    }
    if (!HoverAuthValidators.isStrongPassword(state.password)) {
      _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
      return
    }

    _uiState.update {
      it.copy(
        isBusy = true,
        errorMessage = null,
        infoMessage = null,
        activeProvider = "email",
      )
    }
    viewModelScope.launch {
      repository
        .signUpWithEmailPassword(
          email = state.email,
          password = state.password,
          username = state.username,
        )
        .onSuccess {
          startResendCountdown()
          _uiState.update {
            it.copy(
              isBusy = false,
              step = HoverAuthStep.EMAIL_VERIFY,
              infoMessage = "Verification link sent to ${state.email.trim()}.",
            )
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun resendEmailVerification() {
    _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
    viewModelScope.launch {
      repository
        .resendEmailVerification()
        .onSuccess {
          startResendCountdown()
          _uiState.update {
            it.copy(
              isBusy = false,
              infoMessage = "Fresh verification link sent to ${it.email.trim()}.",
            )
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun confirmEmailVerified() {
    val cur = _uiState.value
    _uiState.update { it.copy(isBusy = true, errorMessage = null) }
    viewModelScope.launch {
      repository
        .checkEmailVerifiedAndComplete(cur.username)
        .onSuccess {
          countdownJob?.cancel()
          _uiState.update { it.copy(isBusy = false) }
        }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun sendPasswordReset() {
    val email = _uiState.value.email
    if (!HoverAuthValidators.isValidEmail(email)) {
      _uiState.update { it.copy(errorMessage = "Type your email above first, then tap Forgot Password.") }
      return
    }
    _uiState.update { it.copy(isBusy = true, errorMessage = null) }
    viewModelScope.launch {
      repository
        .sendPasswordReset(email)
        .onSuccess {
          _uiState.update {
            it.copy(
              isBusy = false,
              infoMessage = "Password reset link sent to ${email.trim()}.",
            )
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun requestPhoneOtp(activity: Activity, forceResend: Boolean = false) {
    val state = _uiState.value
    val e164 =
      if (state.step == HoverAuthStep.OTP_VERIFY && state.formattedPhoneE164.isNotBlank()) {
        state.formattedPhoneE164
      } else {
        HoverAuthValidators.formatPhoneE164(state.countryCode, state.phoneLocal)
      }

    if (!HoverAuthValidators.isValidPhoneE164(e164)) {
      _uiState.update { it.copy(errorMessage = "Please enter a valid mobile number (e.g. 9876543210).") }
      return
    }

    if (state.step == HoverAuthStep.COMPLETE_PROFILE && !HoverAuthValidators.isValidUsername(state.username)) {
      _uiState.update { it.copy(errorMessage = "Pick your Hover username (3-24 chars) before verifying OTP.") }
      return
    }

    _uiState.update {
      it.copy(
        isBusy = true,
        errorMessage = null,
        infoMessage = null,
        formattedPhoneE164 = e164,
      )
    }
    sendOtpInternal(activity, e164, forceResend = forceResend)
  }

  private fun sendOtpInternal(activity: Activity, phoneE164: String, forceResend: Boolean) {
    val callbacks =
      object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
          // Instant / SMS auto-retrieval: complete verification & profile automatically if username ready
          val cur = _uiState.value
          if (cur.username.isBlank() && cur.step == HoverAuthStep.PHONE_FLOW) {
            _uiState.update {
              it.copy(
                isBusy = false,
                otpCode = credential.smsCode.orEmpty(),
                step = HoverAuthStep.OTP_VERIFY,
                infoMessage = "Phone verified automatically! Confirm your username to enter Hover Music.",
              )
            }
          }
          verifyCredential(autoCredential = credential)
        }

        override fun onVerificationFailed(e: FirebaseException) {
          val raw = e.localizedMessage.orEmpty()
          val friendly =
            when {
              raw.contains("BILLING_NOT_ENABLED", ignoreCase = true) ->
                "Phone SMS OTP requires Firebase Blaze billing (or a Test Phone Number) on project 'hovermusic'. Use Continue with Email or Google on the free Spark plan."
              raw.contains("certificate hash", ignoreCase = true) || raw.contains("17028") ->
                "Firebase requires this app's SHA-1 / SHA-256 fingerprint registered in Project Settings -> com.ogrishi.hovermusic, and Phone Auth enabled."
              else -> raw.ifBlank { "Failed to send SMS OTP. Check Firebase Phone Auth settings." }
            }
          _uiState.update {
            it.copy(
              isBusy = false,
              errorMessage = friendly,
            )
          }
        }

        override fun onCodeSent(
          verificationId: String,
          token: PhoneAuthProvider.ForceResendingToken,
        ) {
          resendToken = token
          startResendCountdown()
          _uiState.update {
            it.copy(
              isBusy = false,
              verificationId = verificationId,
              step = HoverAuthStep.OTP_VERIFY,
              otpCode = "",
              infoMessage = "6-digit OTP sent to $phoneE164",
            )
          }
        }
      }

    repository.startPhoneNumberVerification(
      activity = activity,
      phoneE164 = phoneE164,
      forceResendToken = if (forceResend) resendToken else null,
      callbacks = callbacks,
    )
  }

  fun verifyOtp() {
    val cur = _uiState.value
    if (!HoverAuthValidators.isValidOtp(cur.otpCode)) {
      _uiState.update { it.copy(errorMessage = "Please enter the 6-digit OTP code.") }
      return
    }
    if (cur.verificationId.isNullOrBlank()) {
      _uiState.update { it.copy(errorMessage = "OTP session missing. Please request a new code.") }
      return
    }
    verifyCredential(autoCredential = null)
  }

  private fun verifyCredential(autoCredential: PhoneAuthCredential?) {
    val cur = _uiState.value
    _uiState.update { it.copy(isBusy = true, errorMessage = null) }
    viewModelScope.launch {
      repository
        .verifyOtpAndComplete(
          verificationId = cur.verificationId,
          smsCode = cur.otpCode,
          autoCredential = autoCredential,
          desiredUsername = cur.username,
          emailOverride = cur.email,
          passwordToLink = if (cur.isEmailSignUpMode && cur.activeProvider == "email") cur.password else null,
          providerHint = cur.activeProvider,
        )
        .onSuccess { session ->
          countdownJob?.cancel()
          when (session) {
            is HoverAuthSessionState.NeedsCompletion -> {
              _uiState.update {
                it.copy(
                  isBusy = false,
                  step = HoverAuthStep.COMPLETE_PROFILE,
                  activeProvider = session.provider,
                  email = it.email.ifBlank { session.existingEmail },
                  infoMessage = "Phone verified! Pick a unique @username to enter Hover Music.",
                )
              }
            }
            else -> _uiState.update { it.copy(isBusy = false) }
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun finishUsernameSetup() {
    val cur = _uiState.value
    if (!HoverAuthValidators.isValidUsername(cur.username)) {
      _uiState.update { it.copy(errorMessage = "Username must be 3-24 characters (letters, numbers, _).") }
      return
    }
    _uiState.update { it.copy(isBusy = true, errorMessage = null) }
    viewModelScope.launch {
      repository
        .completeUsernameSetup(cur.username, cur.email)
        .onFailure { err -> _uiState.update { it.copy(isBusy = false, errorMessage = err.message) } }
    }
  }

  fun signOutAndReset() {
    countdownJob?.cancel()
    viewModelScope.launch {
      repository.signOut()
      _uiState.value = HoverAuthUiState()
    }
  }

  private fun startResendCountdown() {
    countdownJob?.cancel()
    countdownJob =
      viewModelScope.launch {
        for (sec in 60 downTo 0) {
          _uiState.update { it.copy(resendSecondsLeft = sec) }
          if (sec > 0) delay(1000)
        }
      }
  }
}
