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
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.music.echo.auth.HoverAuthStep
import com.music.echo.auth.HoverAuthUiState
import com.music.echo.auth.HoverAuthValidators
import com.music.echo.auth.HoverAuthViewModel
import com.music.echo.auth.HoverOtpMode
import echo.music.iad1tya.R
import echo.music.iad1tya.ui.component.hoverFrostedGlass

private val AppleDarkBg = Color(0xFF000000)
private val AppleCrimson = Color(0xFFFA2D48)
private val AppleLabelPrimary = Color(0xFFF5F5F7)
private val AppleLabelSecondary = Color(0xFF9898A2)
private val AppleHairline = Color(0x22FFFFFF)
private val AppleGlassFill = Color(0xFF1C1C1E)
private val AppleSuccessGreen = Color(0xFF30D158)
private val AppleErrorRed = Color(0xFFFF453A)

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

  BackHandler(enabled = uiState.step != HoverAuthStep.LANDING) {
    when (uiState.step) {
      HoverAuthStep.OTP_VERIFY ->
        viewModel.goToStep(
          if (uiState.otpMode == HoverOtpMode.SIGNUP_EMAIL || uiState.otpMode == HoverOtpMode.SIGNIN_EMAIL_FIRST || uiState.otpMode == HoverOtpMode.SIGNIN_SECOND_EMAIL) {
            HoverAuthStep.EMAIL_FLOW
          } else {
            HoverAuthStep.PHONE_FLOW
          },
        )
      HoverAuthStep.RESET_PASSWORD -> viewModel.goToStep(HoverAuthStep.EMAIL_FLOW, isEmailSignUp = false)
      HoverAuthStep.COMPLETE_PROFILE -> viewModel.signOutAndReset()
      else -> viewModel.goToStep(HoverAuthStep.LANDING)
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(AppleDarkBg)
        .drawBehind {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(AppleCrimson.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.16f),
                radius = size.maxDimension * 0.58f,
              ),
            radius = size.maxDimension * 0.58f,
            center = Offset(size.width * 0.5f, size.height * 0.16f),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0xFF282034).copy(alpha = 0.42f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.86f),
                radius = size.maxDimension * 0.52f,
              ),
            radius = size.maxDimension * 0.52f,
            center = Offset(size.width * 0.85f, size.height * 0.86f),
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
      label = "HoverAuthFlow",
    ) { step ->
      when (step) {
        HoverAuthStep.LANDING -> {
          AppleAuthLanding(
            uiState = uiState,
            onSignUpClick = { viewModel.goToStep(HoverAuthStep.EMAIL_FLOW, isEmailSignUp = true) },
            onPhoneClick = { viewModel.goToStep(HoverAuthStep.PHONE_FLOW) },
            onGoogleClick = { activity?.let { viewModel.continueWithGoogle(it) } },
            onLoginClick = { viewModel.goToStep(HoverAuthStep.EMAIL_FLOW, isEmailSignUp = false) },
          )
        }

        HoverAuthStep.EMAIL_FLOW -> {
          AppleAuthEmailStep(
            uiState = uiState,
            onBack = { viewModel.goToStep(HoverAuthStep.LANDING) },
            onToggleMode = { signUp ->
              viewModel.goToStep(HoverAuthStep.EMAIL_FLOW, isEmailSignUp = signUp)
            },
            onUsernameChange = viewModel::updateUsername,
            onEmailChange = viewModel::updateEmail,
            onPasswordChange = viewModel::updatePassword,
            onForgotPassword = viewModel::startPasswordReset,
            onSubmit = viewModel::submitEmailFlow,
          )
        }

        HoverAuthStep.PHONE_FLOW -> {
          AppleAuthPhoneStep(
            uiState = uiState,
            onBack = { viewModel.goToStep(HoverAuthStep.LANDING) },
            onCountryCodeChange = viewModel::updateCountryCode,
            onPhoneChange = viewModel::updatePhoneLocal,
            onSendOtp = viewModel::requestPhoneOtp,
          )
        }

        HoverAuthStep.OTP_VERIFY -> {
          AppleAuthOtpStep(
            uiState = uiState,
            onBack = {
              viewModel.goToStep(
                if (uiState.otpMode == HoverOtpMode.SIGNUP_EMAIL || uiState.otpMode == HoverOtpMode.SIGNIN_EMAIL_FIRST || uiState.otpMode == HoverOtpMode.SIGNIN_SECOND_EMAIL) {
                  HoverAuthStep.EMAIL_FLOW
                } else {
                  HoverAuthStep.PHONE_FLOW
                },
              )
            },
            onOtpChange = viewModel::updateOtpCode,
            onVerifyOtp = viewModel::verifyOtp,
            onResendOtp = viewModel::resendOtp,
          )
        }

        HoverAuthStep.RESET_PASSWORD -> {
          AppleAuthResetPasswordStep(
            uiState = uiState,
            onBack = { viewModel.goToStep(HoverAuthStep.EMAIL_FLOW, isEmailSignUp = false) },
            onOtpChange = viewModel::updateOtpCode,
            onNewPasswordChange = viewModel::updateNewPassword,
            onSubmitReset = viewModel::submitPasswordReset,
          )
        }

        HoverAuthStep.COMPLETE_PROFILE -> {
          AppleAuthCompleteProfileStep(
            uiState = uiState,
            onUsernameChange = viewModel::updateUsername,
            onEmailChange = viewModel::updateEmail,
            onPasswordChange = viewModel::updatePassword,
            onCountryCodeChange = viewModel::updateCountryCode,
            onPhoneChange = viewModel::updatePhoneLocal,
            onFinishSetup = viewModel::finishUsernameSetup,
            onSignOut = viewModel::signOutAndReset,
          )
        }
      }
    }
  }
}

@Composable
private fun AppleAuthLanding(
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
    Spacer(modifier = Modifier.height(34.dp))

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Black,
        border = BorderStroke(1.dp, AppleHairline),
        shadowElevation = 24.dp,
        modifier = Modifier.size(96.dp),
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
        letterSpacing = (-0.9).sp,
        fontWeight = FontWeight.Bold,
        color = AppleLabelPrimary,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "Music, Your Way.",
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        color = AppleLabelSecondary,
        textAlign = TextAlign.Center,
      )
    }

    Spacer(modifier = Modifier.height(32.dp))

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(
            shape = RoundedCornerShape(28.dp),
            elevated = true,
            accentTint = AppleCrimson,
          )
          .padding(horizontal = 20.dp, vertical = 22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      AuthFeedbackBanner(error = uiState.errorMessage, info = uiState.infoMessage)

      Button(
        onClick = onSignUpClick,
        enabled = !uiState.isBusy,
        shape = RoundedCornerShape(16.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = AppleCrimson,
            contentColor = Color.White,
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
      ) {
        if (uiState.isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = Color.White,
          )
        } else {
          Text(
            text = "Continue with Email",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      AppleGlassSecondaryButton(
        text = "Continue with Phone",
        enabled = !uiState.isBusy,
        onClick = onPhoneClick,
        leadingContent = {
          Icon(
            imageVector = Icons.Rounded.Phone,
            contentDescription = null,
            tint = AppleLabelPrimary,
            modifier = Modifier.size(18.dp),
          )
        },
      )

      AppleGlassSecondaryButton(
        text = "Continue with Google",
        enabled = !uiState.isBusy,
        onClick = onGoogleClick,
        leadingContent = { GoogleMark(modifier = Modifier.size(18.dp)) },
      )

      Spacer(modifier = Modifier.height(2.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = "Already have an account?",
          fontSize = 14.sp,
          color = AppleLabelSecondary,
        )
        TextButton(
          onClick = onLoginClick,
          enabled = !uiState.isBusy,
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
          Text(
            text = "Sign In",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppleCrimson,
          )
        }
      }
    }

    Text(
      text = "OG RISHI",
      fontSize = 12.sp,
      letterSpacing = 1.2.sp,
      fontWeight = FontWeight.Medium,
      color = AppleLabelSecondary.copy(alpha = 0.65f),
      modifier = Modifier.padding(top = 18.dp),
    )
  }
}

@Composable
private fun AppleAuthEmailStep(
  uiState: HoverAuthUiState,
  onBack: () -> Unit,
  onToggleMode: (Boolean) -> Unit,
  onUsernameChange: (String) -> Unit,
  onEmailChange: (String) -> Unit,
  onPasswordChange: (String) -> Unit,
  onForgotPassword: () -> Unit,
  onSubmit: () -> Unit,
) {
  var passwordVisible by remember { mutableStateOf(false) }
  val focusManager = LocalFocusManager.current

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
  ) {
    AppleNavHeader(
      title = if (uiState.isEmailSignUpMode) "Create Account" else "Sign In",
      onBack = onBack,
    )

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(14.dp))
          .padding(3.dp),
    ) {
      AppleSegmentTab(
        label = "Sign Up",
        selected = uiState.isEmailSignUpMode,
        onClick = { onToggleMode(true) },
        modifier = Modifier.weight(1f),
      )
      AppleSegmentTab(
        label = "Sign In",
        selected = !uiState.isEmailSignUpMode,
        onClick = { onToggleMode(false) },
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(16.dp))

    AuthFeedbackBanner(error = uiState.errorMessage, info = uiState.infoMessage)
    if (!uiState.errorMessage.isNullOrBlank() || !uiState.infoMessage.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(12.dp))
    }

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(20.dp), elevated = true),
    ) {
      if (uiState.isEmailSignUpMode) {
        AppleGroupedTextField(
          value = uiState.username,
          onValueChange = onUsernameChange,
          placeholder = "Username (e.g. rishi_og)",
          leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
        AppleHairlineDivider()
      }

      AppleGroupedTextField(
        value = uiState.email,
        onValueChange = onEmailChange,
        placeholder = if (uiState.isEmailSignUpMode) "Email address" else "Email or username",
        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
        keyboardOptions =
          KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
      )
      AppleHairlineDivider()

      AppleGroupedTextField(
        value = uiState.password,
        onValueChange = onPasswordChange,
        placeholder = if (uiState.isEmailSignUpMode) "Password (6+ chars)" else "Password",
        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
        trailingIcon = {
          IconButton(onClick = { passwordVisible = !passwordVisible }) {
            Icon(
              imageVector =
                if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
              contentDescription = null,
              tint = AppleLabelSecondary,
            )
          }
        },
        visualTransformation =
          if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions =
          KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
          ),
        keyboardActions =
          KeyboardActions(
            onDone = {
              focusManager.clearFocus()
              onSubmit()
            },
          ),
      )
    }

    if (!uiState.isEmailSignUpMode) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(onClick = onForgotPassword, enabled = !uiState.isBusy) {
          Text(
            text = "Forgot Password?",
            color = AppleCrimson,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(18.dp))

    Button(
      onClick = onSubmit,
      enabled = !uiState.isBusy,
      shape = RoundedCornerShape(16.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = AppleCrimson,
          contentColor = Color.White,
        ),
      modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
      if (uiState.isBusy) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.dp,
          color = Color.White,
        )
      } else {
        Text(
          text = if (uiState.isEmailSignUpMode) "Create Account" else "Sign In",
          fontWeight = FontWeight.SemiBold,
          fontSize = 16.sp,
        )
      }
    }
  }
}

@Composable
private fun AppleAuthPhoneStep(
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
        .padding(horizontal = 20.dp, vertical = 12.dp),
  ) {
    AppleNavHeader(title = "Phone Sign In", onBack = onBack)

    Spacer(modifier = Modifier.height(12.dp))

    Text(
      text = "Enter your mobile number to receive a 6-digit verification code.",
      fontSize = 14.sp,
      lineHeight = 20.sp,
      color = AppleLabelSecondary,
      modifier = Modifier.padding(horizontal = 4.dp),
    )

    Spacer(modifier = Modifier.height(16.dp))

    AuthFeedbackBanner(error = uiState.errorMessage, info = uiState.infoMessage)
    if (!uiState.errorMessage.isNullOrBlank() || !uiState.infoMessage.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(12.dp))
    }

    CountryCodeStrip(
      countryCode = uiState.countryCode,
      onCountryCodeChange = onCountryCodeChange,
    )

    Spacer(modifier = Modifier.height(12.dp))

    Row(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(18.dp), elevated = true),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.width(86.dp)) {
        AppleGroupedTextField(
          value = uiState.countryCode,
          onValueChange = onCountryCodeChange,
          placeholder = "+91",
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
        )
      }
      Box(modifier = Modifier.width(0.5.dp).height(34.dp).background(AppleHairline))
      Box(modifier = Modifier.weight(1f)) {
        AppleGroupedTextField(
          value = uiState.phoneLocal,
          onValueChange = onPhoneChange,
          placeholder = "9876543210",
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
        )
      }
    }

    Spacer(modifier = Modifier.height(20.dp))

    Button(
      onClick = onSendOtp,
      enabled = !uiState.isBusy,
      shape = RoundedCornerShape(16.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = AppleCrimson,
          contentColor = Color.White,
        ),
      modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
      if (uiState.isBusy) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.dp,
          color = Color.White,
        )
      } else {
        Text("Send Code", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
      }
    }
  }
}

@Composable
private fun AppleAuthOtpStep(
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
        .padding(horizontal = 20.dp, vertical = 12.dp),
  ) {
    AppleNavHeader(title = "Verification Code", onBack = onBack)

    Spacer(modifier = Modifier.height(14.dp))

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(24.dp), elevated = true)
          .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Sent to ${uiState.otpDestination}",
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = AppleLabelPrimary,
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
            else "Didn't receive the code?",
          fontSize = 13.sp,
          color = AppleLabelSecondary,
        )
        TextButton(
          onClick = onResendOtp,
          enabled = uiState.resendSecondsLeft == 0 && !uiState.isBusy,
        ) {
          Text(
            text = "Resend",
            color =
              if (uiState.resendSecondsLeft == 0) AppleCrimson
              else AppleLabelSecondary.copy(alpha = 0.5f),
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Button(
        onClick = onVerifyOtp,
        enabled = !uiState.isBusy && HoverAuthValidators.isValidOtp(uiState.otpCode),
        shape = RoundedCornerShape(16.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = AppleCrimson,
            contentColor = Color.White,
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
      ) {
        if (uiState.isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = Color.White,
          )
        } else {
          Text("Verify & Continue", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
      }
    }
  }
}

@Composable
private fun AppleAuthResetPasswordStep(
  uiState: HoverAuthUiState,
  onBack: () -> Unit,
  onOtpChange: (String) -> Unit,
  onNewPasswordChange: (String) -> Unit,
  onSubmitReset: () -> Unit,
) {
  var passwordVisible by remember { mutableStateOf(false) }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
  ) {
    AppleNavHeader(title = "Reset Password", onBack = onBack)

    Spacer(modifier = Modifier.height(14.dp))

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(24.dp), elevated = true)
          .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Enter the 6-digit code sent to ${uiState.email.trim()} and choose a new password.",
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = AppleLabelSecondary,
      )

      AuthFeedbackBanner(error = uiState.errorMessage, info = uiState.infoMessage)

      SixDigitOtpBoxes(
        code = uiState.otpCode,
        onCodeChange = onOtpChange,
      )

      Column(
        modifier =
          Modifier.fillMaxWidth()
            .hoverFrostedGlass(shape = RoundedCornerShape(16.dp)),
      ) {
        AppleGroupedTextField(
          value = uiState.newPassword,
          onValueChange = onNewPasswordChange,
          placeholder = "New password (6+ chars)",
          leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
          trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
              Icon(
                imageVector =
                  if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = null,
                tint = AppleLabelSecondary,
              )
            }
          },
          visualTransformation =
            if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        )
      }

      Button(
        onClick = onSubmitReset,
        enabled =
          !uiState.isBusy &&
            HoverAuthValidators.isValidOtp(uiState.otpCode) &&
            HoverAuthValidators.isStrongPassword(uiState.newPassword),
        shape = RoundedCornerShape(16.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = AppleCrimson,
            contentColor = Color.White,
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
      ) {
        if (uiState.isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = Color.White,
          )
        } else {
          Text("Update Password", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
      }
    }
  }
}

@Composable
private fun AppleAuthCompleteProfileStep(
  uiState: HoverAuthUiState,
  onUsernameChange: (String) -> Unit,
  onEmailChange: (String) -> Unit,
  onPasswordChange: (String) -> Unit,
  onCountryCodeChange: (String) -> Unit,
  onPhoneChange: (String) -> Unit,
  onFinishSetup: () -> Unit,
  onSignOut: () -> Unit,
) {
  var passwordVisible by remember { mutableStateOf(false) }
  val needsEmail = uiState.email.isNotBlank() || "email_address" in uiState.missingFields
  val needsPassword = "password" in uiState.missingFields
  val needsPhone = "phone_number" in uiState.missingFields

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Your Profile",
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        color = AppleLabelPrimary,
      )
      TextButton(onClick = onSignOut) {
        Text("Switch Account", color = AppleCrimson, fontSize = 14.sp)
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Text(
      text =
        if (needsPhone || needsPassword) {
          "Complete your Hover profile details to verify and finish setting up your account."
        } else {
          "Choose a unique Hover @username to finish setting up your profile."
        },
      fontSize = 14.sp,
      color = AppleLabelSecondary,
    )

    Spacer(modifier = Modifier.height(16.dp))

    AuthFeedbackBanner(error = uiState.errorMessage, info = uiState.infoMessage)
    if (!uiState.errorMessage.isNullOrBlank() || !uiState.infoMessage.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(12.dp))
    }

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(20.dp), elevated = true),
    ) {
      AppleGroupedTextField(
        value = uiState.username,
        onValueChange = onUsernameChange,
        placeholder = "Username (e.g. rishi_og)",
        leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
      )
      if (needsEmail) {
        AppleHairlineDivider()
        AppleGroupedTextField(
          value = uiState.email,
          onValueChange = onEmailChange,
          placeholder = "Email address",
          leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
      }
      if (needsPassword) {
        AppleHairlineDivider()
        AppleGroupedTextField(
          value = uiState.password,
          onValueChange = onPasswordChange,
          placeholder = "Create password (6+ chars)",
          leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
          trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
              Icon(
                imageVector =
                  if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = null,
                tint = AppleLabelSecondary,
              )
            }
          },
          visualTransformation =
            if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
        )
      }
    }

    if (needsPhone) {
      Spacer(modifier = Modifier.height(14.dp))
      CountryCodeStrip(
        countryCode = uiState.countryCode,
        onCountryCodeChange = onCountryCodeChange,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .hoverFrostedGlass(shape = RoundedCornerShape(18.dp), elevated = true),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.width(86.dp)) {
          AppleGroupedTextField(
            value = uiState.countryCode,
            onValueChange = onCountryCodeChange,
            placeholder = "+91",
            keyboardOptions =
              KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
          )
        }
        Box(modifier = Modifier.width(0.5.dp).height(34.dp).background(AppleHairline))
        Box(modifier = Modifier.weight(1f)) {
          AppleGroupedTextField(
            value = uiState.phoneLocal,
            onValueChange = onPhoneChange,
            placeholder = "Mobile number",
            keyboardOptions =
              KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(20.dp))

    Button(
      onClick = onFinishSetup,
      enabled = !uiState.isBusy,
      shape = RoundedCornerShape(16.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = AppleCrimson,
          contentColor = Color.White,
        ),
      modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
      if (uiState.isBusy) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.dp,
          color = Color.White,
        )
      } else {
        Text(
          text = if (needsPhone) "Continue & Verify Phone" else "Enter Hover Music",
          fontWeight = FontWeight.SemiBold,
          fontSize = 16.sp,
        )
      }
    }
  }
}

@Composable
private fun AppleNavHeader(
  title: String,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier =
        Modifier.clip(RoundedCornerShape(10.dp))
          .clickable(onClick = onBack)
          .padding(horizontal = 4.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
        contentDescription = "Back",
        tint = AppleCrimson,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = "Back",
        color = AppleCrimson,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = title,
      fontSize = 22.sp,
      fontWeight = FontWeight.Bold,
      color = AppleLabelPrimary,
    )
  }
}

@Composable
private fun AppleGlassSecondaryButton(
  text: String,
  enabled: Boolean,
  onClick: () -> Unit,
  leadingContent: @Composable () -> Unit,
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(16.dp),
    color = AppleGlassFill.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, AppleHairline),
    modifier = Modifier.fillMaxWidth().height(52.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      leadingContent()
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = text,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = AppleLabelPrimary,
      )
    }
  }
}

@Composable
private fun AppleSegmentTab(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(11.dp),
    color = if (selected) Color(0xFF2C2C32) else Color.Transparent,
    modifier = modifier.height(36.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        fontSize = 14.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = if (selected) AppleLabelPrimary else AppleLabelSecondary,
      )
    }
  }
}

@Composable
private fun CountryCodeStrip(
  countryCode: String,
  onCountryCodeChange: (String) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    CountryPresets.forEach { (code, label) ->
      val selected = countryCode == code
      Surface(
        onClick = { onCountryCodeChange(code) },
        shape = CircleShape,
        color = if (selected) AppleCrimson else AppleGlassFill.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, if (selected) AppleCrimson else AppleHairline),
      ) {
        Text(
          text = label,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun AppleHairlineDivider() {
  HorizontalDivider(
    thickness = 0.5.dp,
    color = AppleHairline,
    modifier = Modifier.padding(start = 52.dp),
  )
}

@Composable
private fun AppleGroupedTextField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
  TextField(
    value = value,
    onValueChange = onValueChange,
    placeholder = {
      Text(
        text = placeholder,
        color = AppleLabelSecondary.copy(alpha = 0.65f),
        fontSize = 15.sp,
      )
    },
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    singleLine = true,
    visualTransformation = visualTransformation,
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    colors =
      TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        focusedTextColor = AppleLabelPrimary,
        unfocusedTextColor = AppleLabelPrimary,
        focusedLeadingIconColor = AppleCrimson,
        unfocusedLeadingIconColor = AppleLabelSecondary,
        cursorColor = AppleCrimson,
      ),
    modifier = Modifier.fillMaxWidth(),
  )
}

@Composable
private fun AuthFeedbackBanner(
  error: String?,
  info: String?,
) {
  AnimatedVisibility(visible = !error.isNullOrBlank() || !info.isNullOrBlank()) {
    val isError = !error.isNullOrBlank()
    val containerColor =
      if (isError) Color(0xFF3A1216).copy(alpha = 0.9f)
      else Color(0xFF102E21).copy(alpha = 0.9f)
    val borderColor =
      if (isError) AppleErrorRed.copy(alpha = 0.55f)
      else AppleSuccessGreen.copy(alpha = 0.55f)
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = containerColor,
      border = BorderStroke(1.dp, borderColor),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = error ?: info.orEmpty(),
        color = if (isError) Color(0xFFFFD8D6) else Color(0xFFD3F9E3),
        fontSize = 13.sp,
        lineHeight = 18.sp,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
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
    cursorBrush = SolidColor(AppleCrimson),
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
                .height(54.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                  if (focused) Color.White.copy(alpha = 0.14f)
                  else AppleGlassFill.copy(alpha = 0.85f),
                )
                .border(
                  width = if (focused) 1.5.dp else 1.dp,
                  color =
                    if (focused) AppleCrimson
                    else if (ch.isNotEmpty()) Color.White.copy(alpha = 0.35f)
                    else AppleHairline,
                  shape = RoundedCornerShape(13.dp),
                ),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = ch,
              fontSize = 22.sp,
              fontWeight = FontWeight.Bold,
              color = AppleLabelPrimary,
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
