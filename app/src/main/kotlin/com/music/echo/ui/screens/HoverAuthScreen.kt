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
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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

private val HoverCyan = Color(0xFF00E5FF)
private val HoverTeal = Color(0xFF14B8A6)
private val HoverIndigo = Color(0xFF6366F1)
private val HoverCanvasBg = Color(0xFF07090F)
private val HoverCardBg = Color(0xFF111521)
private val HoverFieldBg = Color(0xFF171C2B)

@Composable
fun HoverAuthScreen(
  viewModel: HoverAuthViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsState()
  val sessionState by viewModel.sessionState.collectAsState()
  val context = LocalContext.current
  val activity = context as? Activity

  BackHandler(enabled = uiState.step != HoverAuthStep.LANDING && uiState.step != HoverAuthStep.COMPLETE_PROFILE) {
    when (uiState.step) {
      HoverAuthStep.OTP_VERIFY ->
        viewModel.goToStep(
          if (uiState.activeProvider == "phone") HoverAuthStep.PHONE_FLOW
          else HoverAuthStep.COMPLETE_PROFILE,
        )
      else -> viewModel.goToStep(HoverAuthStep.LANDING)
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(HoverCanvasBg)
        .drawBehind {
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(HoverCyan.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.14f),
                radius = size.width * 0.95f,
              ),
          )
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(HoverIndigo.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.78f),
                radius = size.width * 0.85f,
              ),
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
      label = "hoverAuthStep",
    ) { step ->
      when (step) {
        HoverAuthStep.LANDING ->
          HoverAuthLandingContent(
            isBusy = uiState.isBusy,
            errorMessage = uiState.errorMessage,
            onSignUpEmail = { viewModel.goToStep(HoverAuthStep.EMAIL_FLOW, isEmailSignUp = true) },
            onContinuePhone = { viewModel.goToStep(HoverAuthStep.PHONE_FLOW) },
            onContinueGoogle = { activity?.let { viewModel.continueWithGoogle(it) } },
            onLoginEmail = { viewModel.goToStep(HoverAuthStep.EMAIL_FLOW, isEmailSignUp = false) },
          )

        HoverAuthStep.EMAIL_FLOW ->
          HoverEmailAuthContent(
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

        HoverAuthStep.PHONE_FLOW ->
          HoverPhoneEntryContent(
            uiState = uiState,
            onBack = { viewModel.goToStep(HoverAuthStep.LANDING) },
            onCountryCodeChange = viewModel::updateCountryCode,
            onPhoneChange = viewModel::updatePhoneLocal,
            onUsernameChange = viewModel::updateUsername,
            onSendOtp = { activity?.let { viewModel.requestPhoneOtp(it) } },
          )

        HoverAuthStep.OTP_VERIFY ->
          HoverOtpVerificationContent(
            uiState = uiState,
            onBack = {
              val needsComp = sessionState is HoverAuthSessionState.NeedsCompletion
              viewModel.goToStep(
                if (needsComp && uiState.activeProvider != "phone") HoverAuthStep.COMPLETE_PROFILE
                else HoverAuthStep.PHONE_FLOW,
              )
            },
            onOtpChange = viewModel::updateOtpCode,
            onVerify = viewModel::verifyOtp,
            onResend = { activity?.let { viewModel.requestPhoneOtp(it, forceResend = true) } },
          )

        HoverAuthStep.COMPLETE_PROFILE -> {
          val needs = sessionState as? HoverAuthSessionState.NeedsCompletion
          HoverCompleteProfileContent(
            uiState = uiState,
            phoneAlreadyVerified = needs?.phoneVerified == true,
            existingEmail = needs?.existingEmail.orEmpty(),
            onUsernameChange = viewModel::updateUsername,
            onCountryCodeChange = viewModel::updateCountryCode,
            onPhoneChange = viewModel::updatePhoneLocal,
            onSendOtp = { activity?.let { viewModel.requestPhoneOtp(it) } },
            onFinishUsernameOnly = viewModel::finishUsernameSetup,
            onSwitchAccount = viewModel::signOutAndReset,
          )
        }
      }
    }
  }
}

@Composable
private fun HoverAuthLandingContent(
  isBusy: Boolean,
  errorMessage: String?,
  onSignUpEmail: () -> Unit,
  onContinuePhone: () -> Unit,
  onContinueGoogle: () -> Unit,
  onLoginEmail: () -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Spacer(modifier = Modifier.height(16.dp))

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Surface(
        shape = RoundedCornerShape(30.dp),
        color = Color.Black,
        border = BorderStroke(1.5.dp, HoverCyan.copy(alpha = 0.45f)),
        shadowElevation = 16.dp,
        modifier = Modifier.size(104.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.hover_primary_logo),
          contentDescription = "Hover Music Logo",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      Surface(
        color = HoverCyan.copy(alpha = 0.12f),
        shape = CircleShape,
        border = BorderStroke(1.dp, HoverCyan.copy(alpha = 0.3f)),
      ) {
        Text(
          text = "HOVER MUSIC",
          style =
            MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 2.sp,
            ),
          color = HoverCyan,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      Text(
        text = "Millions of songs.\nMusic, Your Way.",
        style =
          MaterialTheme.typography.headlineLarge.copy(
            fontWeight = FontWeight.ExtraBold,
            fontSize = 32.sp,
            lineHeight = 38.sp,
          ),
        color = Color.White,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = "Sign in to sync your Hover profile, curated mixes, and lossless listening across sessions.",
        style = MaterialTheme.typography.bodyMedium,
        color = Color(0xFF9AA4BD),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 8.dp),
      )
    }

    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      AuthStatusBanner(errorMessage = errorMessage, infoMessage = null)

      // Primary Spotify-style CTA Pill
      Button(
        onClick = onSignUpEmail,
        enabled = !isBusy,
        shape = CircleShape,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = HoverCyan,
            contentColor = Color(0xFF041016),
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
      ) {
        Text(
          text = "Sign up free",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
        )
      }

      // Phone + OTP Pill
      OutlinedButton(
        onClick = onContinuePhone,
        enabled = !isBusy,
        shape = CircleShape,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        colors =
          ButtonDefaults.outlinedButtonColors(
            containerColor = HoverCardBg,
            contentColor = Color.White,
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Phone,
          contentDescription = null,
          tint = HoverCyan,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
          text = "Continue with phone number",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }

      // Continue with Google Pill
      OutlinedButton(
        onClick = onContinueGoogle,
        enabled = !isBusy,
        shape = CircleShape,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        colors =
          ButtonDefaults.outlinedButtonColors(
            containerColor = HoverCardBg,
            contentColor = Color.White,
          ),
        modifier = Modifier.fillMaxWidth().height(54.dp),
      ) {
        if (isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = HoverCyan,
          )
        } else {
          Surface(
            color = Color.White,
            shape = CircleShape,
            modifier = Modifier.size(22.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "G",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                color = Color(0xFF0A0D14),
              )
            }
          }
          Spacer(Modifier.width(10.dp))
          Text(
            text = "Continue with Google",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      TextButton(
        onClick = onLoginEmail,
        enabled = !isBusy,
      ) {
        Text(
          text = "Log in with Email",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
        )
      }

      Text(
        text = "Secured by Firebase • OTP Verification Mandatory",
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFF6B748B),
        modifier = Modifier.padding(bottom = 6.dp),
      )
    }
  }
}

@Composable
private fun HoverEmailAuthContent(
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
        .padding(horizontal = 22.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    AuthTopHeader(
      title = if (uiState.isEmailSignUpMode) "Create your Hover account" else "Welcome back to Hover",
      subtitle =
        if (uiState.isEmailSignUpMode) "Pick a @username, email, password & verify via SMS OTP."
        else "Sign in with your registered email and password.",
      onBack = onBack,
    )

    // Segmented Tab Toggle
    Surface(
      color = HoverCardBg,
      shape = CircleShape,
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(modifier = Modifier.padding(4.dp)) {
        listOf(true to "Sign Up", false to "Log In").forEach { (isSignUp, label) ->
          val selected = uiState.isEmailSignUpMode == isSignUp
          Surface(
            color = if (selected) HoverCyan else Color.Transparent,
            shape = CircleShape,
            modifier =
              Modifier.weight(1f)
                .clip(CircleShape)
                .clickable { onToggleMode(isSignUp) },
          ) {
            Text(
              text = label,
              textAlign = TextAlign.Center,
              fontWeight = FontWeight.Bold,
              color = if (selected) Color(0xFF041016) else Color(0xFFA7B0C6),
              modifier = Modifier.padding(vertical = 11.dp),
            )
          }
        }
      }
    }

    AuthStatusBanner(errorMessage = uiState.errorMessage, infoMessage = uiState.infoMessage)

    Surface(
      color = HoverCardBg,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        AnimatedVisibility(visible = uiState.isEmailSignUpMode) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HoverAuthField(
              value = uiState.username,
              onValueChange = onUsernameChange,
              label = "Username",
              placeholder = "ogrishi",
              leadingIcon = { Icon(Icons.Rounded.AlternateEmail, null, tint = HoverCyan) },
              trailingIcon = {
                when {
                  uiState.isUsernameChecking ->
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = HoverCyan)
                  uiState.usernameIsAvailable == true ->
                    Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF22C55E))
                }
              },
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            uiState.usernameStatusText?.let { status ->
              Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = if (uiState.usernameIsAvailable == true) Color(0xFF4ADE80) else Color(0xFFF87171),
                modifier = Modifier.padding(start = 4.dp),
              )
            }
          }
        }

        HoverAuthField(
          value = uiState.email,
          onValueChange = onEmailChange,
          label = "Email address",
          placeholder = "you@example.com",
          leadingIcon = { Icon(Icons.Rounded.Email, null, tint = HoverCyan) },
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Email,
              imeAction = ImeAction.Next,
            ),
        )

        HoverAuthField(
          value = uiState.password,
          onValueChange = onPasswordChange,
          label = "Password",
          placeholder = if (uiState.isEmailSignUpMode) "At least 6 characters" else "Your password",
          leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = HoverCyan) },
          trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
              Icon(
                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = null,
                tint = Color(0xFF9AA4BD),
              )
            }
          },
          visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.Password,
              imeAction = if (uiState.isEmailSignUpMode) ImeAction.Next else ImeAction.Done,
            ),
          keyboardActions =
            KeyboardActions(
              onDone = {
                focusManager.clearFocus()
                onSubmit()
              },
            ),
        )

        AnimatedVisibility(visible = !uiState.isEmailSignUpMode) {
          Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = onForgotPassword, enabled = !uiState.isBusy) {
              Text("Forgot password?", color = HoverCyan, fontWeight = FontWeight.SemiBold)
            }
          }
        }

        AnimatedVisibility(visible = uiState.isEmailSignUpMode) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Mobile Number (Mandatory OTP Verification)",
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFD2DAF0),
              fontWeight = FontWeight.SemiBold,
            )
            CountryCodeQuickPills(
              selectedCode = uiState.countryCode,
              onSelect = onCountryCodeChange,
            )
            PhoneInputRow(
              countryCode = uiState.countryCode,
              phoneLocal = uiState.phoneLocal,
              onCountryCodeChange = onCountryCodeChange,
              onPhoneChange = onPhoneChange,
              onDone = {
                focusManager.clearFocus()
                onSubmit()
              },
            )
          }
        }
      }
    }

    Button(
      onClick = onSubmit,
      enabled = !uiState.isBusy,
      shape = CircleShape,
      colors = ButtonDefaults.buttonColors(containerColor = HoverCyan, contentColor = Color(0xFF041016)),
      modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
      if (uiState.isBusy) {
        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = Color(0xFF041016))
      } else {
        Text(
          text = if (uiState.isEmailSignUpMode) "Continue & Send OTP" else "Log In",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
        )
      }
    }
  }
}

@Composable
private fun HoverPhoneEntryContent(
  uiState: HoverAuthUiState,
  onBack: () -> Unit,
  onCountryCodeChange: (String) -> Unit,
  onPhoneChange: (String) -> Unit,
  onUsernameChange: (String) -> Unit,
  onSendOtp: () -> Unit,
) {
  val focusManager = LocalFocusManager.current

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    AuthTopHeader(
      title = "Enter your phone number",
      subtitle = "We'll send a 6-digit verification code via SMS to confirm your identity.",
      onBack = onBack,
    )

    AuthStatusBanner(errorMessage = uiState.errorMessage, infoMessage = uiState.infoMessage)

    Surface(
      color = HoverCardBg,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        CountryCodeQuickPills(
          selectedCode = uiState.countryCode,
          onSelect = onCountryCodeChange,
        )

        PhoneInputRow(
          countryCode = uiState.countryCode,
          phoneLocal = uiState.phoneLocal,
          onCountryCodeChange = onCountryCodeChange,
          onPhoneChange = onPhoneChange,
          onDone = {
            focusManager.clearFocus()
            onSendOtp()
          },
        )

        HoverAuthField(
          value = uiState.username,
          onValueChange = onUsernameChange,
          label = "Username (for new accounts)",
          placeholder = "e.g. hover_listener",
          leadingIcon = { Icon(Icons.Rounded.AlternateEmail, null, tint = HoverCyan) },
          trailingIcon = {
            if (uiState.usernameIsAvailable == true) {
              Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF22C55E))
            }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        )
        uiState.usernameStatusText?.let { status ->
          Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = if (uiState.usernameIsAvailable == true) Color(0xFF4ADE80) else Color(0xFFF87171),
          )
        }
      }
    }

    Button(
      onClick = onSendOtp,
      enabled = !uiState.isBusy,
      shape = CircleShape,
      colors = ButtonDefaults.buttonColors(containerColor = HoverCyan, contentColor = Color(0xFF041016)),
      modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
      if (uiState.isBusy) {
        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = Color(0xFF041016))
      } else {
        Text("Send 6-Digit OTP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
      }
    }
  }
}

@Composable
private fun HoverOtpVerificationContent(
  uiState: HoverAuthUiState,
  onBack: () -> Unit,
  onOtpChange: (String) -> Unit,
  onVerify: () -> Unit,
  onResend: () -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    AuthTopHeader(
      title = "Verify 6-digit OTP",
      subtitle = "Enter the SMS code sent to ${uiState.formattedPhoneE164.ifBlank { "your phone" }}.",
      onBack = onBack,
    )

    AuthStatusBanner(errorMessage = uiState.errorMessage, infoMessage = uiState.infoMessage)

    Surface(
      color = HoverCardBg,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, HoverCyan.copy(alpha = 0.25f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Rounded.Security, null, tint = HoverCyan, modifier = Modifier.size(18.dp))
          Text(
            text = "Mandatory Two-Factor Security",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = HoverCyan,
          )
        }

        // Single clean BasicTextField driving 6 individual digit boxes so keyboard + SMS paste never glitches
        BasicTextField(
          value = uiState.otpCode,
          onValueChange = onOtpChange,
          keyboardOptions =
            KeyboardOptions(
              keyboardType = KeyboardType.NumberPassword,
              imeAction = ImeAction.Done,
            ),
          keyboardActions = KeyboardActions(onDone = { onVerify() }),
          cursorBrush = SolidColor(HoverCyan),
          decorationBox = {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
              repeat(6) { idx ->
                val char = uiState.otpCode.getOrNull(idx)?.toString().orEmpty()
                val isFocused = uiState.otpCode.length == idx
                Box(
                  modifier =
                    Modifier.weight(1f)
                      .height(58.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .background(HoverFieldBg)
                      .border(
                        width = if (isFocused || char.isNotEmpty()) 1.5.dp else 1.dp,
                        color =
                          when {
                            isFocused -> HoverCyan
                            char.isNotEmpty() -> HoverTeal.copy(alpha = 0.7f)
                            else -> Color.White.copy(alpha = 0.14f)
                          },
                        shape = RoundedCornerShape(14.dp),
                      ),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = char,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                  )
                }
              }
            }
          },
          modifier = Modifier.fillMaxWidth(),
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
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF9AA4BD),
          )
          TextButton(
            onClick = onResend,
            enabled = !uiState.isBusy && uiState.resendSecondsLeft == 0,
          ) {
            Text(
              text = "Resend OTP",
              fontWeight = FontWeight.Bold,
              color = if (uiState.resendSecondsLeft == 0) HoverCyan else Color(0xFF6B748B),
            )
          }
        }
      }
    }

    Button(
      onClick = onVerify,
      enabled = !uiState.isBusy && HoverAuthValidators.isValidOtp(uiState.otpCode),
      shape = CircleShape,
      colors = ButtonDefaults.buttonColors(containerColor = HoverCyan, contentColor = Color(0xFF041016)),
      modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
      if (uiState.isBusy) {
        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = Color(0xFF041016))
      } else {
        Text("Verify & Enter Hover", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
      }
    }
  }
}

@Composable
private fun HoverCompleteProfileContent(
  uiState: HoverAuthUiState,
  phoneAlreadyVerified: Boolean,
  existingEmail: String,
  onUsernameChange: (String) -> Unit,
  onCountryCodeChange: (String) -> Unit,
  onPhoneChange: (String) -> Unit,
  onSendOtp: () -> Unit,
  onFinishUsernameOnly: () -> Unit,
  onSwitchAccount: () -> Unit,
) {
  val focusManager = LocalFocusManager.current

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    AuthTopHeader(
      title = if (phoneAlreadyVerified) "Choose your @username" else "Finish securing your account",
      subtitle =
        if (phoneAlreadyVerified) "One quick step — pick your unique Hover handle to start listening."
        else "Pick your unique @username and verify your mobile number via SMS OTP.",
      onBack = onSwitchAccount,
    )

    if (existingEmail.isNotBlank()) {
      Surface(
        color = HoverCyan.copy(alpha = 0.1f),
        shape = CircleShape,
        border = BorderStroke(1.dp, HoverCyan.copy(alpha = 0.25f)),
      ) {
        Text(
          text = "Signed in as $existingEmail",
          style = MaterialTheme.typography.labelMedium,
          color = HoverCyan,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
      }
    }

    AuthStatusBanner(errorMessage = uiState.errorMessage, infoMessage = uiState.infoMessage)

    Surface(
      color = HoverCardBg,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        HoverAuthField(
          value = uiState.username,
          onValueChange = onUsernameChange,
          label = "Username",
          placeholder = "choose_your_handle",
          leadingIcon = { Icon(Icons.Rounded.AlternateEmail, null, tint = HoverCyan) },
          trailingIcon = {
            when {
              uiState.isUsernameChecking ->
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = HoverCyan)
              uiState.usernameIsAvailable == true ->
                Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF22C55E))
            }
          },
        )
        uiState.usernameStatusText?.let { status ->
          Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = if (uiState.usernameIsAvailable == true) Color(0xFF4ADE80) else Color(0xFFF87171),
          )
        }

        if (!phoneAlreadyVerified) {
          CountryCodeQuickPills(
            selectedCode = uiState.countryCode,
            onSelect = onCountryCodeChange,
          )
          PhoneInputRow(
            countryCode = uiState.countryCode,
            phoneLocal = uiState.phoneLocal,
            onCountryCodeChange = onCountryCodeChange,
            onPhoneChange = onPhoneChange,
            onDone = {
              focusManager.clearFocus()
              onSendOtp()
            },
          )
        }
      }
    }

    Button(
      onClick = if (phoneAlreadyVerified) onFinishUsernameOnly else onSendOtp,
      enabled = !uiState.isBusy,
      shape = CircleShape,
      colors = ButtonDefaults.buttonColors(containerColor = HoverCyan, contentColor = Color(0xFF041016)),
      modifier = Modifier.fillMaxWidth().height(54.dp),
    ) {
      if (uiState.isBusy) {
        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp, color = Color(0xFF041016))
      } else {
        Text(
          text = if (phoneAlreadyVerified) "Enter Hover Music" else "Send Verification OTP",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
        )
      }
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
      TextButton(onClick = onSwitchAccount) {
        Text("Use a different account", color = Color(0xFF9AA4BD))
      }
    }
  }
}

@Composable
private fun AuthTopHeader(
  title: String,
  subtitle: String,
  onBack: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    IconButton(
      onClick = onBack,
      modifier =
        Modifier.size(40.dp)
          .clip(CircleShape)
          .background(HoverCardBg),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = "Back",
        tint = Color.White,
      )
    }
    Text(
      text = title,
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.ExtraBold,
      color = Color.White,
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = Color(0xFF9AA4BD),
    )
  }
}

@Composable
private fun CountryCodeQuickPills(
  selectedCode: String,
  onSelect: (String) -> Unit,
) {
  val presets = remember { listOf("+91" to "IN +91", "+1" to "US +1", "+44" to "UK +44", "+971" to "UAE +971") }
  Row(
    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    presets.forEach { (code, label) ->
      val selected = selectedCode == code
      FilterChip(
        selected = selected,
        onClick = { onSelect(code) },
        shape = CircleShape,
        label = { Text(label, fontWeight = FontWeight.SemiBold) },
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = HoverCyan.copy(alpha = 0.2f),
            selectedLabelColor = HoverCyan,
            containerColor = HoverFieldBg,
            labelColor = Color(0xFFA7B0C6),
          ),
      )
    }
  }
}

@Composable
private fun PhoneInputRow(
  countryCode: String,
  phoneLocal: String,
  onCountryCodeChange: (String) -> Unit,
  onPhoneChange: (String) -> Unit,
  onDone: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    HoverAuthField(
      value = countryCode,
      onValueChange = onCountryCodeChange,
      label = "Code",
      placeholder = "+91",
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
      modifier = Modifier.width(88.dp),
    )
    HoverAuthField(
      value = phoneLocal,
      onValueChange = onPhoneChange,
      label = "Phone number",
      placeholder = "9876543210",
      leadingIcon = { Icon(Icons.Rounded.Phone, null, tint = HoverCyan) },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
      keyboardActions = KeyboardActions(onDone = { onDone() }),
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun HoverAuthField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  placeholder: String,
  modifier: Modifier = Modifier.fillMaxWidth(),
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  visualTransformation: VisualTransformation = VisualTransformation.None,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    placeholder = { Text(placeholder, color = Color(0xFF6B748B)) },
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    visualTransformation = visualTransformation,
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    singleLine = true,
    shape = RoundedCornerShape(16.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = HoverCyan,
        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
        focusedContainerColor = HoverFieldBg,
        unfocusedContainerColor = HoverFieldBg,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = HoverCyan,
        unfocusedLabelColor = Color(0xFF9AA4BD),
        cursorColor = HoverCyan,
      ),
    modifier = modifier,
  )
}

@Composable
private fun AuthStatusBanner(
  errorMessage: String?,
  infoMessage: String?,
) {
  if (!errorMessage.isNullOrBlank()) {
    Surface(
      color = Color(0xFF2D1218),
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = errorMessage,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFFFCA5A5),
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      )
    }
  } else if (!infoMessage.isNullOrBlank()) {
    Surface(
      color = Color(0xFF0C232B),
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, HoverCyan.copy(alpha = 0.4f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = infoMessage,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFFBAE6FD),
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      )
    }
  }
}
