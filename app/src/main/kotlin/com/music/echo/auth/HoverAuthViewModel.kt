package com.music.echo.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
  PHONE_FLOW,
  OTP_VERIFY,
  RESET_PASSWORD,
  COMPLETE_PROFILE,
}

data class HoverAuthUiState(
  val step: HoverAuthStep = HoverAuthStep.LANDING,
  val isEmailSignUpMode: Boolean = true,
  val username: String = "",
  val email: String = "",
  val password: String = "",
  val newPassword: String = "",
  val countryCode: String = "+91",
  val phoneLocal: String = "",
  val otpDestination: String = "",
  val otpMode: HoverOtpMode = HoverOtpMode.SIGNUP_EMAIL,
  val otpCode: String = "",
  val resendSecondsLeft: Int = 0,
  val isBusy: Boolean = false,
  val errorMessage: String? = null,
  val infoMessage: String? = null,
  val activeProvider: String = "email",
  val missingFields: Set<String> = setOf("username"),
)

@HiltViewModel
class HoverAuthViewModel @Inject constructor(
  private val repository: HoverAuthRepository,
) : ViewModel() {

  val sessionState: StateFlow<HoverAuthSessionState> = repository.sessionState

  private val _uiState = MutableStateFlow(HoverAuthUiState())
  val uiState: StateFlow<HoverAuthUiState> = _uiState.asStateFlow()

  private var countdownJob: Job? = null

  init {
    viewModelScope.launch {
      repository.sessionState.collect { session ->
        if (session is HoverAuthSessionState.NeedsCompletion) {
          _uiState.update { cur ->
            if (cur.isBusy || cur.step == HoverAuthStep.OTP_VERIFY || cur.step == HoverAuthStep.RESET_PASSWORD) {
              cur
            } else {
              cur.copy(
                step = HoverAuthStep.COMPLETE_PROFILE,
                activeProvider = session.provider,
                email = cur.email.ifBlank { session.existingEmail },
                username = cur.username.ifBlank { session.existingUsername },
                missingFields = setOf("username"),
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
    _uiState.update { it.copy(username = filtered, errorMessage = null) }
  }

  fun updateEmail(value: String) {
    _uiState.update { it.copy(email = value, errorMessage = null) }
  }

  fun updatePassword(value: String) {
    _uiState.update { it.copy(password = value, errorMessage = null) }
  }

  fun updateNewPassword(value: String) {
    _uiState.update { it.copy(newPassword = value, errorMessage = null) }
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
        .onSuccess { outcome -> handleFlowOutcome(outcome, provider = "google") }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun submitEmailFlow() {
    val state = _uiState.value
    if (!state.isEmailSignUpMode) {
      if (state.email.trim().isBlank()) {
        _uiState.update { it.copy(errorMessage = "Please enter your email or username.") }
        return
      }
      if (state.password.isBlank()) {
        _uiState.update { it.copy(errorMessage = "Please enter your password.") }
        return
      }
      _uiState.update { it.copy(isBusy = true, errorMessage = null, activeProvider = "email") }
      viewModelScope.launch {
        repository
          .signInWithEmailPassword(state.email, state.password)
          .onSuccess { outcome -> handleFlowOutcome(outcome, provider = "email") }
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
    if (!HoverAuthValidators.isValidEmail(state.email)) {
      _uiState.update { it.copy(errorMessage = "Please enter a valid email address.") }
      return
    }
    if (!HoverAuthValidators.isStrongPassword(state.password)) {
      _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
      return
    }

    _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null, activeProvider = "email") }
    viewModelScope.launch {
      repository
        .signUpWithEmailPassword(
          email = state.email,
          password = state.password,
          username = state.username,
        )
        .onSuccess { outcome -> handleFlowOutcome(outcome, provider = "email") }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun startPasswordReset() {
    val email = _uiState.value.email.trim()
    if (!HoverAuthValidators.isValidEmail(email)) {
      _uiState.update { it.copy(errorMessage = "Type your email above first, then tap Forgot Password.") }
      return
    }
    _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
    viewModelScope.launch {
      repository
        .startPasswordReset(email)
        .onSuccess {
          _uiState.update {
            it.copy(
              isBusy = false,
              step = HoverAuthStep.RESET_PASSWORD,
              otpCode = "",
              newPassword = "",
              infoMessage = "6-digit password reset code sent to $email.",
            )
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun submitPasswordReset() {
    val state = _uiState.value
    if (!HoverAuthValidators.isValidOtp(state.otpCode)) {
      _uiState.update { it.copy(errorMessage = "Enter the 6-digit code from your email.") }
      return
    }
    if (!HoverAuthValidators.isStrongPassword(state.newPassword)) {
      _uiState.update { it.copy(errorMessage = "New password must be at least 6 characters.") }
      return
    }
    _uiState.update { it.copy(isBusy = true, errorMessage = null) }
    viewModelScope.launch {
      repository
        .completePasswordReset(state.otpCode, state.newPassword)
        .onSuccess { outcome -> handleFlowOutcome(outcome, provider = "email") }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun requestPhoneOtp() {
    val state = _uiState.value
    val e164 = HoverAuthValidators.formatPhoneE164(state.countryCode, state.phoneLocal)
    if (!HoverAuthValidators.isValidPhoneE164(e164)) {
      _uiState.update { it.copy(errorMessage = "Please enter a valid mobile number (e.g. 9876543210).") }
      return
    }
    _uiState.update {
      it.copy(
        isBusy = true,
        errorMessage = null,
        infoMessage = null,
        activeProvider = "phone",
      )
    }
    viewModelScope.launch {
      repository
        .requestPhoneOtp(e164)
        .onSuccess { outcome -> handleFlowOutcome(outcome, provider = "phone") }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun verifyOtp() {
    val state = _uiState.value
    if (!HoverAuthValidators.isValidOtp(state.otpCode)) {
      _uiState.update { it.copy(errorMessage = "Please enter the 6-digit verification code.") }
      return
    }
    _uiState.update { it.copy(isBusy = true, errorMessage = null) }
    viewModelScope.launch {
      repository
        .verifyOtp(state.otpMode, state.otpCode)
        .onSuccess { outcome -> handleFlowOutcome(outcome, provider = state.activeProvider) }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun resendOtp() {
    val state = _uiState.value
    _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
    viewModelScope.launch {
      repository
        .resendOtp(state.otpMode, state.otpDestination)
        .onSuccess {
          startResendCountdown()
          _uiState.update {
            it.copy(
              isBusy = false,
              infoMessage = "Fresh 6-digit code sent to ${state.otpDestination}.",
            )
          }
        }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun finishUsernameSetup() {
    val cur = _uiState.value
    val needsUsername = "username" in cur.missingFields || cur.missingFields.isEmpty()
    val needsPassword = "password" in cur.missingFields
    val needsPhone = "phone_number" in cur.missingFields
    val needsEmail = "email_address" in cur.missingFields

    if (needsUsername && !HoverAuthValidators.isValidUsername(cur.username)) {
      _uiState.update { it.copy(errorMessage = "Username must be 3-24 characters (letters, numbers, _).") }
      return
    }
    if (needsEmail && !HoverAuthValidators.isValidEmail(cur.email)) {
      _uiState.update { it.copy(errorMessage = "Please enter a valid email address.") }
      return
    }
    if (needsPassword && !HoverAuthValidators.isStrongPassword(cur.password)) {
      _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
      return
    }
    val phoneE164 =
      if (needsPhone) {
        val formatted = HoverAuthValidators.formatPhoneE164(cur.countryCode, cur.phoneLocal)
        if (!HoverAuthValidators.isValidPhoneE164(formatted)) {
          _uiState.update { it.copy(errorMessage = "Please enter a valid mobile number (e.g. 9876543210).") }
          return
        }
        formatted
      } else {
        null
      }

    _uiState.update { it.copy(isBusy = true, errorMessage = null) }
    viewModelScope.launch {
      repository
        .completeUsernameSetup(
          desiredUsername = cur.username,
          emailOverride = cur.email,
          passwordOverride = cur.password.takeIf { needsPassword },
          phoneE164Override = phoneE164,
        )
        .onSuccess { outcome -> handleFlowOutcome(outcome, provider = cur.activeProvider) }
        .onFailure { err ->
          _uiState.update { it.copy(isBusy = false, errorMessage = err.message) }
        }
    }
  }

  fun signOutAndReset() {
    countdownJob?.cancel()
    viewModelScope.launch {
      repository.signOut()
      _uiState.value = HoverAuthUiState()
    }
  }

  private fun handleFlowOutcome(outcome: HoverAuthFlowOutcome, provider: String) {
    when (outcome) {
      HoverAuthFlowOutcome.Authenticated -> {
        countdownJob?.cancel()
        _uiState.update { it.copy(isBusy = false, errorMessage = null) }
      }
      is HoverAuthFlowOutcome.NeedsOtp -> {
        startResendCountdown()
        _uiState.update {
          it.copy(
            isBusy = false,
            activeProvider = provider,
            otpMode = outcome.mode,
            otpDestination = outcome.destinationLabel,
            otpCode = "",
            step = HoverAuthStep.OTP_VERIFY,
            infoMessage = "6-digit verification code sent to ${outcome.destinationLabel}.",
          )
        }
      }
      is HoverAuthFlowOutcome.NeedsUsername -> {
        countdownJob?.cancel()
        val missingLabels =
          buildList {
            if ("username" in outcome.missingFields) add("@username")
            if ("email_address" in outcome.missingFields) add("email")
            if ("phone_number" in outcome.missingFields) add("mobile number")
            if ("password" in outcome.missingFields) add("password")
          }.ifEmpty { listOf("@username") }
        _uiState.update {
          it.copy(
            isBusy = false,
            activeProvider = outcome.provider,
            email = it.email.ifBlank { outcome.existingEmail },
            username = it.username.ifBlank { outcome.existingUsername },
            phoneLocal = it.phoneLocal.ifBlank { outcome.existingPhone },
            missingFields = outcome.missingFields,
            step = HoverAuthStep.COMPLETE_PROFILE,
            infoMessage = "Complete ${missingLabels.joinToString(", ")} to finish setting up your account.",
          )
        }
      }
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
