package com.ogrishi.hovermusic.payment

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.ogrishi.hovermusic.LocalPlayerAwareWindowInsets
import com.ogrishi.hovermusic.R
import com.ogrishi.hovermusic.ui.component.IconButton
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass
import com.ogrishi.hovermusic.ui.utils.backToMain

private val CheckoutCrimson = Color(0xFFFA2D48)
private val CheckoutGreen = Color(0xFF30D158)
private val CheckoutAmber = Color(0xFFFF9F0A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentStatusScreen(
  navController: NavController,
  planCode: String,
  paymentViewModel: PaymentViewModel = hiltViewModel(),
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val scrollState = rememberScrollState()
  val uiState by paymentViewModel.uiState.collectAsState()

  LaunchedEffect(planCode) {
    paymentViewModel.initiateOrder(planCode)
  }

  // Re-verify with backend cleanly whenever the user returns from an external UPI app
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        paymentViewModel.checkStatusNow()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  fun launchExternalUri(url: String) {
    if (url.isBlank()) return
    paymentViewModel.markWaitingForExternalApp()
    runCatching {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("UPI Checkout", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(
            onClick = {
              paymentViewModel.cancelCheckout()
              navController.navigateUp()
            },
            onLongClick = navController::backToMain,
          ) {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
      )
    },
  ) { padding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(padding)
          .windowInsetsPadding(
            LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal),
          )
          .verticalScroll(scrollState)
          .padding(horizontal = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Spacer(modifier = Modifier.height(6.dp))

      when (val state = uiState) {
        PaymentUiState.Idle,
        is PaymentUiState.Loading -> {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(24.dp), elevated = true),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(32.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              CircularProgressIndicator(color = CheckoutCrimson)
              Text(
                text = "Generating Gram UPI QR...",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Creating a single-use 5-minute payment session verified by server.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        is PaymentUiState.QRReady,
        is PaymentUiState.WaitingForPayment -> {
          val order =
            when (state) {
              is PaymentUiState.QRReady -> state.order
              is PaymentUiState.WaitingForPayment -> state.order
              else -> error("unreachable")
            }
          val remainingSec =
            when (state) {
              is PaymentUiState.QRReady -> state.remainingSeconds
              is PaymentUiState.WaitingForPayment -> state.remainingSeconds
              else -> 0L
            }
          val isWaitingApp = state is PaymentUiState.WaitingForPayment

          val mm = (remainingSec / 60).toString().padStart(2, '0')
          val ss = (remainingSec % 60).toString().padStart(2, '0')

          // Amount + Countdown Pill
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
            modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(24.dp), elevated = true),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = "Pay Exactly",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = "₹${order.amount}",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CheckoutCrimson,
                  )
                }

                Surface(
                  shape = CircleShape,
                  color =
                    if (remainingSec <= 45) CheckoutAmber.copy(alpha = 0.18f)
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.HourglassBottom,
                      contentDescription = null,
                      tint = if (remainingSec <= 45) CheckoutAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = "$mm:$ss",
                      fontWeight = FontWeight.Bold,
                      color = if (remainingSec <= 45) CheckoutAmber else MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }

              // QR Code Frame (bright white card for reliable camera scanning)
              if (order.qrUrl.isNotBlank()) {
                Box(
                  modifier =
                    Modifier.size(232.dp)
                      .clip(RoundedCornerShape(20.dp))
                      .background(Color.White)
                      .padding(12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  AsyncImage(
                    model = order.qrUrl,
                    contentDescription = "Scan UPI QR code",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
              } else {
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = MaterialTheme.colorScheme.surfaceContainer,
                  modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                ) {
                  Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null)
                    Text("Use the UPI app buttons below to complete payment.")
                  }
                }
              }

              if (!order.upiId.isNullOrBlank()) {
                Text(
                  text = "UPI ID: ${order.upiId}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Text(
                text =
                  if (isWaitingApp) "Waiting for UPI app confirmation • Verifying every 5s..."
                  else "Scan from another phone or tap below to pay on this device • Verifies every 5s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )

              if (order.paymentUrl.isNotBlank()) {
                Button(
                  onClick = { launchExternalUri(order.paymentUrl) },
                  shape = RoundedCornerShape(14.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = CheckoutCrimson, contentColor = Color.White),
                  modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                  Text("Open Hosted UPI Checkout", fontWeight = FontWeight.Bold)
                  Spacer(modifier = Modifier.width(6.dp))
                  Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                }
              }

              val hasPhonePe = !order.intentPhonePe.isNullOrBlank()
              val hasPaytm = !order.intentPaytm.isNullOrBlank()
              if (hasPhonePe || hasPaytm) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  if (hasPhonePe) {
                    OutlinedButton(
                      onClick = { launchExternalUri(order.intentPhonePe.orEmpty()) },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                      Text("PhonePe", fontWeight = FontWeight.SemiBold)
                    }
                  }
                  if (hasPaytm) {
                    OutlinedButton(
                      onClick = { launchExternalUri(order.intentPaytm.orEmpty()) },
                      shape = RoundedCornerShape(12.dp),
                      modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                      Text("Paytm", fontWeight = FontWeight.SemiBold)
                    }
                  }
                }
              }

              OutlinedButton(
                onClick = { paymentViewModel.checkStatusNow() },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Check Payment Status")
              }

              TextButton(
                onClick = {
                  paymentViewModel.cancelCheckout()
                  navController.navigateUp()
                },
              ) {
                Text("Cancel Checkout", color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }

        is PaymentUiState.Success -> {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, CheckoutGreen.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(24.dp), elevated = true),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(28.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = CheckoutGreen,
                modifier = Modifier.size(56.dp),
              )
              Text(
                text = "Payment Verified!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
              )
              Text(
                text = "Hover Music Premium (₹${state.amountPaise / 100}) is now active on your account.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Button(
                onClick = { navController.navigateUp() },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CheckoutGreen, contentColor = Color.Black),
                modifier = Modifier.fillMaxWidth().height(48.dp),
              ) {
                Text("Done", fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        is PaymentUiState.Expired -> {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, CheckoutAmber.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(24.dp)),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Rounded.HourglassBottom, contentDescription = null, tint = CheckoutAmber, modifier = Modifier.size(44.dp))
              Text("QR Code Expired", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              Text(
                text = state.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Button(
                onClick = { paymentViewModel.retryAfterErrorOrExpiry(state.planCode) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CheckoutCrimson),
                modifier = Modifier.fillMaxWidth().height(48.dp),
              ) {
                Text("Generate Fresh QR", fontWeight = FontWeight.Bold)
              }
              TextButton(onClick = {
                paymentViewModel.cancelCheckout()
                navController.navigateUp()
              }) {
                Text("Back to Plans")
              }
            }
          }
        }

        is PaymentUiState.Failed -> {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(24.dp)),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(44.dp))
              Text(
                text = if (state.isNetworkError) "Connection Interrupted" else "Checkout Failed",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = state.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Button(
                onClick = { paymentViewModel.retryAfterErrorOrExpiry(state.planCode) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
              ) {
                Text("Try Again", fontWeight = FontWeight.Bold)
              }
              TextButton(onClick = {
                paymentViewModel.cancelCheckout()
                navController.navigateUp()
              }) {
                Text("Cancel")
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
      Spacer(
        Modifier.windowInsetsPadding(
          LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
        ),
      )
    }
  }
}
