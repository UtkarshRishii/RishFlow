package com.music.echo.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.music.echo.auth.HoverAuthSessionState
import com.music.echo.auth.HoverAuthStep
import com.music.echo.auth.HoverAuthUiState
import com.music.echo.auth.HoverAuthValidators
import com.music.echo.auth.HoverAuthViewModel
import echo.music.iad1tya.R
import echo.music.iad1tya.ui.component.hoverFrostedGlass

private val ObsidianBase = Color(0xFF09090B)
private val ObsidianElevated = Color(0xFF14151A)
private val IvoryPrimary = Color(0xFFF4F4F6)
private val MutedSlate = Color(0xFF9CA3AF)
private val SubtleHairline = Color(0x26FFFFFF)
private val SuccessMint = Color(0xFF34D399)
private val ErrorRose = Color(0xFFFCA5A5)

private val CountryPresets =
  listOf(
    "+91" to "IN +91",
    "+1" to "US +1",
    "+44" to "UK +44",
    "+61" to "AU +61",
    "+971" to "AE +971",
  )

@Composable
fun HoverAuthScreen(
  viewModel: HoverAuthViewModel = hiltViewModel(),
) {
  val context = LocalContext.current
  val activity = context as? Activity
  val uiState by viewModel.uiState.collectAsState()
  val sessionState by viewModel.sessionState.collectAsState()

  BackHandler(enabled = uiState.step != HoverAuthStep.LANDING) {
    when (uiState.step) {
      HoverAuthStep.OTP_VERIFY ->
        viewModel.goToStep(
          if (uiState.activeProvider == "email" && uiState.isEmailSignUpMode) HoverAuthStep.EMAIL_FLOW
          else HoverAuthStep.PHONE_FLOW,
        )
      HoverAuthStep.COMPLETE_PROFILE -> viewModel.signOutAndReset()
      else -> viewModel.goToStep(HoverAuthStep.LANDING)
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(ObsidianBase)
        .drawBehind {
          // Architectural dark studio ambient lighting — subtle warm/indigo diffusion, zero neon slop
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0xFF27272E).copy(alpha = 0.55f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.14f),
                radius = size.maxDimension * 0.62f,
              ),
            radius = size.maxDimension * 0.62f,
            center = Offset(size.width * 0.5f, size.height * 0.14f),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0xFF1C2333).copy(alpha = 0.35f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.85f),
                radius = size.maxDimension * 0.55f,
              ),
            radius = size.maxDimension * 0.55f,
            center = Offset(size.width * 0.85f, size.height * 0.85f),
          )
        }
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding(),
  ) {
    AnimatedContent(
      targetState = uiState.step,
      transitionSpec = {
        (fadeIn() + slideInHorizontally { it / 14 }) togetherWith
          (fadeOut() + slideOutHorizontally { -it / 14 })
      },
      label = "HoverAuthTransition",
    ) { step ->
      when (step) {
        HoverAuthStep.LANDING -> {
          HoverAuthLanding(
            uiState = uiState,
            onSignUpClick = { viewModel.goToStep(HoverAuthStep.EMAIL_FLOW, isEmailSignUp = true) },
            onPhoneClick = { viewModel.goToStep(HoverAuthStep.PHONE_FLOW) },
            onGoogleClick = { activity?.let { viewModel.continueWithGoogle(it) } },
            onLoginClick = { viewModel.goToStep(HoverAuthStep.EMAIL_FLOW, isEmailSignUp = false) },
          )
        }

        HoverAuthStep.EMAIL_FLOW -> {
          HoverAuthEmailStep(
            uiState = uiState,
            onBack = { viewModel.goToStep(HoverAuthStep.LANDING) },
            onToggleMode = { signUp ->
              viewModel.goToStep(HoverAuthStep.EMAIL_FLOW, isEmailSignUp = signUp)
            },
            onUsernameChange = viewModel::updateUsername,
            onEmailChange = viewModel::updateEmail,
            onPasswordChange = viewModel::updatePassword,
            onCountryCodeChange = viewModel::updateCountryCode,
            onPhoneChange = viewModel::updatePhoneLocal,
            onForgotPassword = viewModel::sendPasswordReset,
            onSubmit = { activity?.let { viewModel.submitEmailFlow(it) } },
          )
        }

        HoverAuthStep.PHONE_FLOW -> {
          HoverAuthPhoneStep(
            uiState = uiState,
            onBack = { viewModel.goToStep(HoverAuthStep.LANDING) },
            onCountryCodeChange = viewModel::updateCountryCode,
            onPhoneChange = viewModel::updatePhoneLocal,
            onSendOtp = { activity?.let { viewModel.requestPhoneOtp(it) } },
          )
        }

        HoverAuthStep.OTP_VERIFY -> {
          HoverAuthOtpStep(
            uiState = uiState,
            onBack = {
              viewModel.goToStep(
                if (uiState.activeProvider == "email" && uiState.isEmailSignUpMode) {
                  HoverAuthStep.EMAIL_FLOW
                } else {
                  HoverAuthStep.PHONE_FLOW
                },
              )
            },
            onOtpChange = viewModel::updateOtpCode,
            onVerifyOtp = viewModel::verifyOtp,
            onResendOtp = { activity?.let { viewModel.requestPhoneOtp(it, forceResend = true) } },
          )
        }

        HoverAuthStep.COMPLETE_PROFILE -> {
          val pendingSession = sessionState as? HoverAuthSessionState.NeedsCompletion
          HoverAuthCompleteProfileStep(
            uiState = uiState,
            phoneVerifiedAlready = pendingSession?.phoneVerified ?: false,
            onUsernameChange = viewModel::updateUsername,
            onEmailChange = viewModel::updateEmail,
            onCountryCodeChange = viewModel::updateCountryCode,
            onPhoneChange = viewModel::updatePhoneLocal,
            onSendOtp = { activity?.let { viewModel.requestPhoneOtp(it) } },
            onFinishSetup = viewModel::finishUsernameSetup,
            onSignOut = viewModel::signOutAndReset,
          )
        }
      }
    }
  }
}

@Composable
private fun HoverAuthLanding(
  uiState: HoverAuthUiState,
  onSignUpClick: () -> Unit,
  onPhoneClick: () -> Unit,
  onGoogleClick: () -> Unit,
  onLoginClick: () -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Spacer(modifier = Modifier.height(28.dp))

    // Hero Identity Block
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Black,
        border = BorderStroke(1.dp, SubtleHairline),
        shadowElevation = 18.dp,
        modifier = Modifier.size(92.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.hover_primary_logo),
          contentDescription = "Hover Music",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Spacer(modifier = Modifier.height(26.dp))

      Text(
        text = "Hover Music",
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp,
        fontWeight = FontWeight.Bold,
        color = IvoryPrimary,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "Music, Your Way.",
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        color = MutedSlate,
        textAlign = TextAlign.Center,
      )
    }

    Spacer(modifier = Modifier.height(36.dp))

    // Liquid Glass Action Deck
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(28.dp), elevated = true)
          .padding(horizontal = 20.dp, vertical = 22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AuthFeedbackBanner(error = uiState.errorMessage, info = uiState.infoMessage)

      Button(
        onClick = onSignUpClick,
        enabled = !uiState.isBusy,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = IvoryPrimary,
            contentColor = Color(0xFF0A0A0D),
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
      ) {
        if (uiState.isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = Color(0xFF0A0A0D),
          )
        } else {
          Text(
            text = "Create account",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      OutlinedButton(
        onClick = onPhoneClick,
        enabled = !uiState.isBusy,
        shape = CircleShape,
        border = BorderStroke(1.dp, SubtleHairline),
        colors =
          ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White.copy(alpha = 0.05f),
            contentColor = IvoryPrimary,
          ),
        modifier = Modifier.fillMaxWidth().height(52.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Phone,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "Continue with phone number",
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }

      OutlinedButton(
        onClick = onGoogleClick,
        enabled = !uiState.isBusy,
        shape = CircleShape,
        border = BorderStroke(1.dp, SubtleHairline),
        colors =
          ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White.copy(alpha = 0.05f),
            contentColor = IvoryPrimary,
          ),
        modifier = Modifier.fillMaxWidth().height(52.dp),
      ) {
        GoogleMark(modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = "Continue with Google",
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = "Already have a profile?",
          fontSize = 13.sp,
          color = MutedSlate,
        )
        TextButton(
          onClick = onLoginClick,
          enabled = !uiState.isBusy,
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
          Text(
            text = "Sign in",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = IvoryPrimary,
          )
        }
      }
    }

    Text(
      text = "Hover Music by OG RISHI",
      fontSize = 12.sp,
      color = MutedSlate.copy(alpha = 0.7f),
      modifier = Modifier.padding(top = 18.dp),
    )
  }
}

@Composable
private fun HoverAuthEmailStep(
  uiState: HoverAuthUiState,
  onBack: () -> Unit,
  onToggleMode: (Boolean) -> Unit,
  onUsernameChange: (String) -> Unit,
  onEmailChange: (String) -> Unit,
  onPasswordChange: (String) -> Unit,
  onCountryCodeChange: (String) -> Unit,
  onPhoneChange: (String) -> Unit,
  onForgotPassword: () -> Unit,
  onSubmit: () -> Unit,
) {
  var passwordVisible by remember { mutableStateOf(false) }
  val focusManager = LocalFocusManager.current

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 12.dp),
  ) {
    AuthTopNavBar(
      title = if (uiState.isEmailSignUpMode) "Create account" else "Sign in",
      onBack = onBack,
    )

    Spacer(modifier = Modifier.height(10.dp))

    // Mode Segmented Switcher
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = CircleShape)
          .padding(4.dp),
    ) {
      ModeSegmentPill(
        label = "Sign up",
        selected = uiState.isEmailSignUpMode,
        onClick = { onToggleMode(true) },
        modifier = Modifier.weight(1f),
      )
      ModeSegmentPill(
        label = "Sign in",
        selected = !uiState.isEmailSignUpMode,
        onClick = { onToggleMode(false) },
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(18.dp))

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(26.dp), elevated = true)
          .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text =
          if (uiState.isEmailSignUpMode) {
            "Claim your Hover handle and verify your phone number."
          } else {
            "Enter your email and password to open your library."
          },
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = MutedSlate,
      )

      AuthFeedbackBanner(error = uiState.errorMessage, info = uiState.infoMessage)

      if (uiState.isEmailSignUpMode) {
        HoverGlassTextField(
          value = uiState.username,
          onValueChange = onUsernameChange,
          label = "Username",
          placeholder = "e.g. rishi_og",
          leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
        UsernameAvailabilityRow(uiState)
      }

      HoverGlassTextField(
        value = uiState.email,
        onValueChange = onEmailChange,
        label = "Email address",
        placeholder = "you@domain.com",
        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
        keyboardOptions =
          KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
      )

      HoverGlassTextField(
        value = uiState.password,
        onValueChange = onPasswordChange,
        label = "Password",
        placeholder = if (uiState.isEmailSignUpMode) "At least 6 characters" else "Your password",
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        trailingIcon = {
          IconButton(onClick = { passwordVisible = !passwordVisible }) {
            Icon(
              imageVector =
                if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
              contentDescription = null,
              tint = MutedSlate,
            )
          }
        },
        visualTransformation =
          if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions =
          KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = if (uiState.isEmailSignUpMode) ImeAction.Next else ImeAction.Done,
          ),
        keyboardActions =
          KeyboardActions(
            onDone = {
              focusManager.clearFocus()
              if (!uiState.isEmailSignUpMode) onSubmit()
            },
          ),
      )

      if (!uiState.isEmailSignUpMode) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onForgotPassword, enabled = !uiState.isBusy) {
            Text(
              text = "Forgot password?",
              color = IvoryPrimary,
              fontWeight = FontWeight.Medium,
              fontSize = 13.sp,
            )
          }
        }
      } else {
        PhoneNumberInputGroup(
          countryCode = uiState.countryCode,
          phoneLocal = uiState.phoneLocal,
          onCountryCodeChange = onCountryCodeChange,
          onPhoneChange = onPhoneChange,
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Button(
        onClick = onSubmit,
        enabled = !uiState.isBusy,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = IvoryPrimary,
            contentColor = Color(0xFF0A0A0D),
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
      ) {
        if (uiState.isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = Color(0xFF0A0A0D),
          )
        } else {
          Text(
            text = if (uiState.isEmailSignUpMode) "Send OTP & Continue" else "Sign in",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun HoverAuthPhoneStep(
  uiState: HoverAuthUiState,
  onBack: () -> Unit,
  onCountryCodeChange: (String) -> Unit,
  onPhoneChange: (String) -> Unit,
  onSendOtp: () -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 12.dp),
  ) {
    AuthTopNavBar(title = "Phone verification", onBack = onBack)

    Spacer(modifier = Modifier.height(14.dp))

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(26.dp), elevated = true)
          .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "We will send a 6-digit one-time SMS passcode to verify your device.",
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = MutedSlate,
      )

      AuthFeedbackBanner(error = uiState.errorMessage, info = uiState.infoMessage)

      PhoneNumberInputGroup(
        countryCode = uiState.countryCode,
        phoneLocal = uiState.phoneLocal,
        onCountryCodeChange = onCountryCodeChange,
        onPhoneChange = onPhoneChange,
      )

      Spacer(modifier = Modifier.height(2.dp))

      Button(
        onClick = onSendOtp,
        enabled = !uiState.isBusy,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = IvoryPrimary,
            contentColor = Color(0xFF0A0A0D),
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
      ) {
        if (uiState.isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = Color(0xFF0A0A0D),
          )
        } else {
          Text(
            text = "Send 6-digit code",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun HoverAuthOtpStep(
  uiState: HoverAuthUiState,
  onBack: () -> Unit,
  onOtpChange: (String) -> Unit,
  onVerifyOtp: () -> Unit,
  onResendOtp: () -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 12.dp),
  ) {
    AuthTopNavBar(title = "Verify code", onBack = onBack)

    Spacer(modifier = Modifier.height(14.dp))

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(26.dp), elevated = true)
          .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Enter the 6-digit code sent to ${uiState.formattedPhoneE164}",
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = IvoryPrimary,
        fontWeight = FontWeight.Medium,
      )

      AuthFeedbackBanner(error = uiState.errorMessage, info = uiState.infoMessage)

      SixDigitOtpBoxes(
        code = uiState.otpCode,
        onCodeChange = onOtpChange,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            if (uiState.resendSecondsLeft > 0) "Resend in ${uiState.resendSecondsLeft}s"
            else "Didn't receive the SMS?",
          fontSize = 13.sp,
          color = MutedSlate,
        )
        TextButton(
          onClick = onResendOtp,
          enabled = uiState.resendSecondsLeft == 0 && !uiState.isBusy,
        ) {
          Text(
            text = "Resend code",
            color =
              if (uiState.resendSecondsLeft == 0) IvoryPrimary else MutedSlate.copy(alpha = 0.5f),
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Button(
        onClick = onVerifyOtp,
        enabled = !uiState.isBusy && HoverAuthValidators.isValidOtp(uiState.otpCode),
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = IvoryPrimary,
            contentColor = Color(0xFF0A0A0D),
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
      ) {
        if (uiState.isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = Color(0xFF0A0A0D),
          )
        } else {
          Text("Verify & Continue", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
      }
    }
  }
}

@Composable
private fun HoverAuthCompleteProfileStep(
  uiState: HoverAuthUiState,
  phoneVerifiedAlready: Boolean,
  onUsernameChange: (String) -> Unit,
  onEmailChange: (String) -> Unit,
  onCountryCodeChange: (String) -> Unit,
  onPhoneChange: (String) -> Unit,
  onSendOtp: () -> Unit,
  onFinishSetup: () -> Unit,
  onSignOut: () -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Finish your profile",
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        color = IvoryPrimary,
      )
      TextButton(onClick = onSignOut) {
        Text("Switch account", color = MutedSlate, fontSize = 13.sp)
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(26.dp), elevated = true)
          .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text =
          if (phoneVerifiedAlready) {
            "Choose a unique @username for your Hover profile."
          } else {
            "Choose your @username and confirm a phone number via OTP."
          },
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = MutedSlate,
      )

      AuthFeedbackBanner(error = uiState.errorMessage, info = uiState.infoMessage)

      HoverGlassTextField(
        value = uiState.username,
        onValueChange = onUsernameChange,
        label = "Username",
        placeholder = "e.g. rishi_og",
        leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
      )
      UsernameAvailabilityRow(uiState)

      HoverGlassTextField(
        value = uiState.email,
        onValueChange = onEmailChange,
        label = "Email (optional)",
        placeholder = "you@domain.com",
        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      )

      if (!phoneVerifiedAlready) {
        PhoneNumberInputGroup(
          countryCode = uiState.countryCode,
          phoneLocal = uiState.phoneLocal,
          onCountryCodeChange = onCountryCodeChange,
          onPhoneChange = onPhoneChange,
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Button(
        onClick = { if (phoneVerifiedAlready) onFinishSetup() else onSendOtp() },
        enabled = !uiState.isBusy,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = IvoryPrimary,
            contentColor = Color(0xFF0A0A0D),
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
      ) {
        if (uiState.isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = Color(0xFF0A0A0D),
          )
        } else {
          Text(
            text = if (phoneVerifiedAlready) "Enter Hover Music" else "Verify phone via OTP",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun AuthTopNavBar(
  title: String,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Surface(
      onClick = onBack,
      shape = CircleShape,
      color = Color.White.copy(alpha = 0.08f),
      border = BorderStroke(1.dp, SubtleHairline),
      modifier = Modifier.size(40.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Back",
          tint = IvoryPrimary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
    Spacer(modifier = Modifier.width(14.dp))
    Text(
      text = title,
      fontSize = 22.sp,
      fontWeight = FontWeight.Bold,
      color = IvoryPrimary,
    )
  }
}

@Composable
private fun ModeSegmentPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (selected) IvoryPrimary else Color.Transparent,
    modifier = modifier.height(40.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        fontSize = 14.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) Color(0xFF0A0A0D) else MutedSlate,
      )
    }
  }
}

@Composable
private fun AuthFeedbackBanner(
  error: String?,
  info: String?,
) {
  AnimatedVisibility(visible = !error.isNullOrBlank() || !info.isNullOrBlank()) {
    val isError = !error.isNullOrBlank()
    val containerColor =
      if (isError) Color(0xFF3F1519).copy(alpha = 0.85f)
      else Color(0xFF132F25).copy(alpha = 0.85f)
    val borderColor =
      if (isError) ErrorRose.copy(alpha = 0.45f)
      else SuccessMint.copy(alpha = 0.45f)
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = containerColor,
      border = BorderStroke(1.dp, borderColor),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = error ?: info.orEmpty(),
        color = if (isError) Color(0xFFFEE2E2) else Color(0xFFD1FAE5),
        fontSize = 13.sp,
        lineHeight = 18.sp,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
      )
    }
  }
}

@Composable
private fun PhoneNumberInputGroup(
  countryCode: String,
  phoneLocal: String,
  onCountryCodeChange: (String) -> Unit,
  onPhoneChange: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CountryPresets.forEach { (code, label) ->
        val selected = countryCode == code
        Surface(
          onClick = { onCountryCodeChange(code) },
          shape = CircleShape,
          color = if (selected) IvoryPrimary else Color.White.copy(alpha = 0.06f),
          border =
            BorderStroke(
              1.dp,
              if (selected) IvoryPrimary else SubtleHairline,
            ),
        ) {
          Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color(0xFF0A0A0D) else IvoryPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      HoverGlassTextField(
        value = countryCode,
        onValueChange = onCountryCodeChange,
        label = "Code",
        placeholder = "+91",
        keyboardOptions =
          KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
        modifier = Modifier.width(88.dp),
      )
      HoverGlassTextField(
        value = phoneLocal,
        onValueChange = onPhoneChange,
        label = "Mobile number",
        placeholder = "9876543210",
        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
        keyboardOptions =
          KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun HoverGlassTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  placeholder: String,
  modifier: Modifier = Modifier,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    placeholder = { Text(placeholder, color = MutedSlate.copy(alpha = 0.5f)) },
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    singleLine = true,
    visualTransformation = visualTransformation,
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    shape = RoundedCornerShape(16.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = IvoryPrimary.copy(alpha = 0.85f),
        unfocusedBorderColor = SubtleHairline,
        focusedContainerColor = ObsidianElevated.copy(alpha = 0.7f),
        unfocusedContainerColor = ObsidianElevated.copy(alpha = 0.55f),
        focusedTextColor = IvoryPrimary,
        unfocusedTextColor = IvoryPrimary,
        focusedLabelColor = IvoryPrimary,
        unfocusedLabelColor = MutedSlate,
        focusedLeadingIconColor = IvoryPrimary,
        unfocusedLeadingIconColor = MutedSlate,
        cursorColor = IvoryPrimary,
      ),
    modifier = modifier.fillMaxWidth(),
  )
}

@Composable
private fun UsernameAvailabilityRow(uiState: HoverAuthUiState) {
  if (uiState.isUsernameChecking) {
    Text("Checking availability...", fontSize = 12.sp, color = MutedSlate)
  } else if (!uiState.usernameStatusText.isNullOrBlank()) {
    val available = uiState.usernameIsAvailable == true
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (available) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = SuccessMint,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = uiState.usernameStatusText,
        fontSize = 12.sp,
        color = if (available) SuccessMint else ErrorRose,
      )
    }
  }
}

@Composable
private fun SixDigitOtpBoxes(
  code: String,
  onCodeChange: (String) -> Unit,
) {
  BasicTextField(
    value = code,
    onValueChange = onCodeChange,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
    cursorBrush = SolidColor(IvoryPrimary),
    decorationBox = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        repeat(6) { index ->
          val ch = code.getOrNull(index)?.toString() ?: ""
          val focused = code.length == index
          Box(
            modifier =
              Modifier.weight(1f)
                .height(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                  if (focused) Color.White.copy(alpha = 0.12f)
                  else ObsidianElevated.copy(alpha = 0.85f),
                )
                .border(
                  width = if (focused) 1.5.dp else 1.dp,
                  color =
                    if (focused) IvoryPrimary
                    else if (ch.isNotEmpty()) Color.White.copy(alpha = 0.4f)
                    else SubtleHairline,
                  shape = RoundedCornerShape(14.dp),
                ),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = ch,
              fontSize = 22.sp,
              fontWeight = FontWeight.Bold,
              color = IvoryPrimary,
            )
          }
        }
      }
    },
    modifier = Modifier.fillMaxWidth(),
  )
}

@Composable
private fun GoogleMark(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val strokeWidth = size.minDimension * 0.22f
    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
    val style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

    drawArc(
      color = Color(0xFFEA4335),
      startAngle = -140f,
      sweepAngle = 95f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = style,
    )
    drawArc(
      color = Color(0xFFFBBC05),
      startAngle = 140f,
      sweepAngle = 80f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = style,
    )
    drawArc(
      color = Color(0xFF34A853),
      startAngle = 45f,
      sweepAngle = 95f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = style,
    )
    drawArc(
      color = Color(0xFF4285F4),
      startAngle = -5f,
      sweepAngle = 55f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = style,
    )
    drawLine(
      color = Color(0xFF4285F4),
      start = Offset(size.width * 0.52f, size.height * 0.5f),
      end = Offset(size.width * 0.94f, size.height * 0.5f),
      strokeWidth = strokeWidth,
      cap = StrokeCap.Round,
    )
  }
}
