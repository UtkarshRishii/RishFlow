package com.ogrishi.hovermusic.subscription

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass

private val OfferCrimson = Color(0xFFFA2D48)
private val OfferGold = Color(0xFFFFB800)

@Composable
fun HoverPostLoginOfferDialog(
  trialEligible: Boolean,
  isStartingTrial: Boolean,
  errorMessage: String?,
  onStartTrial: () -> Unit,
  onExplorePlans: () -> Unit,
  onDismiss: () -> Unit,
) {
  val accentColor = if (trialEligible) OfferGold else OfferCrimson

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 20.dp)
          .hoverFrostedGlass(shape = RoundedCornerShape(28.dp), elevated = true),
      shape = RoundedCornerShape(28.dp),
      color = Color.Transparent,
      border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    accentColor.copy(alpha = 0.16f),
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                  ),
              ),
            ),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Surface(
              shape = CircleShape,
              color = accentColor.copy(alpha = 0.18f),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector =
                    if (trialEligible) Icons.Rounded.AutoAwesome else Icons.Rounded.WorkspacePremium,
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = if (trialEligible) "WELCOME GIFT • 7 DAYS FREE" else "HOVER MUSIC PREMIUM",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.7.sp,
                  color = accentColor,
                )
              }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          Text(
            text =
              if (trialEligible) "Try Hover Premium Free for 7 Days"
              else "Upgrade to Hover Music Premium",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Text(
            text =
              if (trialEligible)
                "Unlock studio lossless playback, spatial DSP, AI lyrics & Listen Together with zero UPI mandates or auto-debit."
              else
                "Prepaid UPI plans starting at just ₹49/mo. Pay only when you choose to renew.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 20.sp,
          )

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OfferPerkRow("Lossless Hi-Res Audio & Studio 10-Band DSP")
            OfferPerkRow("Spatial 8D Audio, Reverb & Ambient Canvas")
            OfferPerkRow("AI Lyrics Translation & Listen Together Live Chat")
            OfferPerkRow("No Auto-Debit • 100% Prepaid UPI Freedom")
          }

          if (!errorMessage.isNullOrBlank()) {
            Text(
              text = errorMessage,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }

          Spacer(modifier = Modifier.height(2.dp))

          if (trialEligible) {
            Button(
              onClick = onStartTrial,
              enabled = !isStartingTrial,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = OfferGold, contentColor = Color.Black),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              if (isStartingTrial) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = Color.Black,
                )
              } else {
                Text("Activate 7-Day Free Trial", fontWeight = FontWeight.Bold, fontSize = 15.sp)
              }
            }
            OutlinedButton(
              onClick = onExplorePlans,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(44.dp),
            ) {
              Text("View Prepaid UPI Plans (From ₹49)", fontWeight = FontWeight.SemiBold)
            }
          } else {
            Button(
              onClick = onExplorePlans,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = OfferCrimson, contentColor = Color.White),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Text("Explore Plans From ₹49", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            OutlinedButton(
              onClick = onDismiss,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
              Text("Maybe Later")
            }
          }
        }
      }
    }
  }
}

@Composable
fun HoverSubscriptionAlertDialog(
  isExpired: Boolean,
  daysRemaining: Int,
  expiresAtLabel: String,
  onRenewNow: () -> Unit,
  onDismiss: () -> Unit,
) {
  val accentColor = if (isExpired) OfferCrimson else OfferGold
  val badgeLabel = if (isExpired) "PREMIUM EXPIRED" else "EXPIRING SOON"
  val title =
    if (isExpired) "Your Hover Premium Has Ended"
    else if (daysRemaining <= 1) "Hover Premium Expires Today"
    else "Hover Premium Expires in $daysRemaining Days"
  val message =
    if (isExpired) {
      "Hover Music never auto-debits your UPI account. Pick any prepaid plan from ₹49 whenever you're ready to resume lossless audio & Premium perks."
    } else {
      "Your current Premium pass ends on $expiresAtLabel. Top up anytime via UPI to extend smoothly from your current expiry date."
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 20.dp)
          .hoverFrostedGlass(shape = RoundedCornerShape(28.dp), elevated = true),
      shape = RoundedCornerShape(28.dp),
      color = Color.Transparent,
      border = BorderStroke(1.dp, accentColor.copy(alpha = 0.34f)),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    accentColor.copy(alpha = 0.16f),
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                  ),
              ),
            ),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Surface(shape = CircleShape, color = accentColor.copy(alpha = 0.18f)) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Schedule,
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = badgeLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.7.sp,
                  color = accentColor,
                )
              }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 20.sp,
          )

          Button(
            onClick = onRenewNow,
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = if (isExpired) Color.White else Color.Black,
              ),
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Text(
              text = if (isExpired) "Renew Hover Premium" else "Extend Plan via UPI",
              fontWeight = FontWeight.Bold,
            )
          }
          OutlinedButton(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(42.dp),
          ) {
            Text("Remind Me Later")
          }
        }
      }
    }
  }
}

@Composable
private fun OfferPerkRow(text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = Icons.Rounded.CheckCircle,
      contentDescription = null,
      tint = Color(0xFF30D158),
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
      fontWeight = FontWeight.Medium,
    )
  }
}

@Composable
fun HoverDailyLimitDialog(
  songsPlayedToday: Int,
  dailyLimit: Int,
  trialEligible: Boolean,
  isStartingTrial: Boolean,
  errorMessage: String?,
  onStartTrial: () -> Unit,
  onUpgradeClick: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 20.dp)
          .hoverFrostedGlass(shape = RoundedCornerShape(28.dp), elevated = true),
      shape = RoundedCornerShape(28.dp),
      color = Color.Transparent,
      border = BorderStroke(1.dp, OfferCrimson.copy(alpha = 0.36f)),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    OfferCrimson.copy(alpha = 0.20f),
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                  ),
              ),
            ),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Surface(shape = CircleShape, color = OfferCrimson.copy(alpha = 0.18f)) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.WorkspacePremium,
                  contentDescription = null,
                  tint = OfferCrimson,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = "DAILY LIMIT REACHED • $songsPlayedToday/$dailyLimit SONGS",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.6.sp,
                  color = OfferCrimson,
                )
              }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          Text(
            text = "You've Played All 5 Free Songs Today",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )

          Text(
            text =
              "Free accounts include up to 5 tracks per day (replaying today's songs still works). Unlock unlimited lossless listening, Spatial DSP & zero daily caps with Hover Premium.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 20.sp,
          )

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OfferPerkRow("Unlimited Songs Every Day — Zero Interruptions")
            OfferPerkRow("Lossless Hi-Res Audio & Studio 10-Band DSP")
            OfferPerkRow("Prepaid UPI Plans Starting at ₹49/month")
          }

          if (!errorMessage.isNullOrBlank()) {
            Text(
              text = errorMessage,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }

          if (trialEligible) {
            Button(
              onClick = onStartTrial,
              enabled = !isStartingTrial,
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = OfferGold, contentColor = Color.Black),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              if (isStartingTrial) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = Color.Black,
                )
              } else {
                Text("Unlock 7-Day Free Trial Now", fontWeight = FontWeight.Bold)
              }
            }
          }

          Button(
            onClick = onUpgradeClick,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OfferCrimson, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Text("View Hover Premium Plans (From ₹49)", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
