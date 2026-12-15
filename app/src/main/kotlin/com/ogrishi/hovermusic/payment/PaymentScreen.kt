package com.ogrishi.hovermusic.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.ogrishi.hovermusic.LocalPlayerAwareWindowInsets
import com.ogrishi.hovermusic.R
import com.ogrishi.hovermusic.coupons.CouponUiState
import com.ogrishi.hovermusic.coupons.CouponViewModel
import com.ogrishi.hovermusic.subscription.PremiumPlanDto
import com.ogrishi.hovermusic.subscription.PremiumViewModel
import com.ogrishi.hovermusic.ui.component.IconButton
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass
import com.ogrishi.hovermusic.ui.utils.backToMain
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val HoverCrimson = Color(0xFFFA2D48)
private val HoverGold = Color(0xFFFFB800)
private val HoverEmerald = Color(0xFF30D158)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  premiumViewModel: PremiumViewModel = hiltViewModel(),
  couponViewModel: CouponViewModel = hiltViewModel(),
) {
  val scrollState = rememberScrollState()
  val entitlement by premiumViewModel.entitlement.collectAsState()
  val isRefreshing by premiumViewModel.isRefreshing.collectAsState()
  val selectedPlanCode by premiumViewModel.selectedPlanCode.collectAsState()
  val isStartingTrial by premiumViewModel.isStartingTrial.collectAsState()
  val actionMessage by premiumViewModel.actionMessage.collectAsState()
  val couponState by couponViewModel.uiState.collectAsState()

  var couponInput by rememberSaveable { mutableStateOf("") }

  val plans = remember(entitlement.plans) {
    entitlement.plans.ifEmpty { PremiumPlanDto.DEFAULT_PLANS }
  }
  val selectedPlan = remember(plans, selectedPlanCode) {
    plans.firstOrNull { it.code == selectedPlanCode } ?: plans.first()
  }

  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      TopAppBar(
        title = { Text("Hover Premium", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
          }
        },
        actions = {
          MaterialIconButton(onClick = { premiumViewModel.refresh() }, enabled = !isRefreshing) {
            if (isRefreshing) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
              Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Refresh status")
            }
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
          ),
        scrollBehavior = scrollBehavior,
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
          .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Spacer(modifier = Modifier.height(4.dp))

      // Membership Status Card
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border =
          BorderStroke(
            1.dp,
            if (entitlement.isPremium) HoverEmerald.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
          ),
        modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(24.dp), elevated = true),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors =
                    if (entitlement.isPremium) {
                      listOf(HoverEmerald.copy(alpha = 0.18f), Color.Transparent)
                    } else {
                      listOf(HoverCrimson.copy(alpha = 0.18f), Color.Transparent)
                    },
                ),
              )
              .padding(18.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                shape = CircleShape,
                color = (if (entitlement.isPremium) HoverEmerald else HoverCrimson).copy(alpha = 0.2f),
                modifier = Modifier.size(38.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector =
                      if (entitlement.isPremium) Icons.Rounded.Verified else Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = if (entitlement.isPremium) HoverEmerald else HoverCrimson,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text =
                    if (entitlement.isPremium) "Hover Premium Active"
                    else "Unlock Hover Music Premium",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text =
                    if (entitlement.isPremium) {
                      val expiryLabel = formatDisplayDate(entitlement.expiresAt)
                      "${entitlement.daysRemaining} day(s) remaining • Expires $expiryLabel"
                    } else {
                      "Lossless playback, AI mixes & zero limits"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            if (entitlement.isPremium) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusTagPill(
                  text = formatSourceLabel(entitlement.source, entitlement.planCode),
                  accent = HoverEmerald,
                )
                StatusTagPill(
                  text = "Prepaid • Manual Renewal",
                  accent = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      if (!actionMessage.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = actionMessage.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          )
        }
      }

      // 7-Day Free Trial Card (strictly if eligible & not yet claimed)
      if (!entitlement.trialClaimed) {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = Color.Transparent,
          border = BorderStroke(1.dp, HoverGold.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(22.dp)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = HoverGold,
              modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "7-Day Free Trial",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "No UPI mandate or auto-debit. Ends automatically after 7 days.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Button(
              onClick = { premiumViewModel.startFreeTrial() },
              enabled = !isStartingTrial,
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = HoverGold, contentColor = Color.Black),
            ) {
              if (isStartingTrial) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.Black)
              } else {
                Text("Start", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      // Premium Features Highlights Card
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(22.dp)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "WHAT'S INCLUDED IN HOVER PREMIUM",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = HoverCrimson,
          )
          PremiumFeatureRow(
            icon = Icons.Rounded.HighQuality,
            title = "Lossless Hi-Res Audio & Studio EQ",
            subtitle = "Bit-perfect playback, 10-band studio DSP & bass contour",
          )
          PremiumFeatureRow(
            icon = Icons.Rounded.GraphicEq,
            title = "Spatial 8D & Liquid Glass Canvas",
            subtitle = "Real-time reverb engine & ambient landscape visual player",
          )
          PremiumFeatureRow(
            icon = Icons.Rounded.Groups,
            title = "Unlimited Listen Together & Live Chat",
            subtitle = "Zero-latency group sync rooms, volume control & Supabase chat",
          )
          PremiumFeatureRow(
            icon = Icons.Rounded.Translate,
            title = "AI Lyrics Translation & Hover Wrapped",
            subtitle = "Synced lyric translations & shareable year-end music cards",
          )
          PremiumFeatureRow(
            icon = Icons.Rounded.CloudDone,
            title = "Cloud Profile Sync & Multi-Device Pass",
            subtitle = "Prepaid UPI access across registered Android devices, no auto-debit",
          )
        }
      }

      // Plan Selector Header
      Text(
        text = "CHOOSE A PREPAID PLAN",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
      )

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        plans.forEach { plan ->
          val isSelected = plan.code == selectedPlan.code
          val badgeText =
            when (plan.code) {
              "premium_12m" -> "BEST VALUE"
              "premium_3m" -> "POPULAR"
              else -> if (plan.savingsPercent > 0) "SAVE ${plan.savingsPercent}%" else null
            }

          Surface(
            shape = RoundedCornerShape(20.dp),
            color =
              if (isSelected) HoverCrimson.copy(alpha = 0.14f)
              else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f),
            border =
              BorderStroke(
                width = if (isSelected) 1.5.dp else 0.75.dp,
                color =
                  if (isSelected) HoverCrimson
                  else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
              ),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { premiumViewModel.selectPlan(plan.code) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = plan.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  if (!badgeText.isNullOrBlank()) {
                    Surface(
                      shape = CircleShape,
                      color = HoverCrimson.copy(alpha = 0.18f),
                    ) {
                      Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HoverCrimson,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
                Text(
                  text =
                    "${plan.durationMonths} month(s) • Effective ₹${plan.effectiveMonthlyRupees}/mo" +
                      if (plan.savingsPercent > 0) " • Save ${plan.savingsPercent}%" else "",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Spacer(modifier = Modifier.width(8.dp))

              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = plan.formattedPrice,
                  fontSize = 20.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = if (isSelected) HoverCrimson else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "INR",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Summary & Continue CTA
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(20.dp)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Selected plan", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(selectedPlan.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("Total payable", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(selectedPlan.formattedPrice, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = HoverCrimson)
          }
          Text(
            text = "One-time UPI payment. No automatic renewals or recurring charges. If Premium is currently active, duration extends seamlessly from your current expiry date.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 16.sp,
          )
          Button(
            onClick = { navController.navigate("payment_checkout/${selectedPlan.code}") },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = HoverCrimson, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(50.dp),
          ) {
            Text(
              text = "Continue with UPI • ${selectedPlan.formattedPrice}",
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
            )
          }
        }
      }

      // Coupon Code Redemption Card
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(20.dp)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ConfirmationNumber,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Have a Promo or Gift Code?",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = couponInput,
              onValueChange = { raw ->
                couponInput = raw.uppercase().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)
                if (couponState !is CouponUiState.Idle) couponViewModel.resetState()
              },
              placeholder = { Text("Enter coupon code") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(
              onClick = { couponViewModel.redeem(couponInput) },
              enabled = couponInput.length >= 3 && couponState !is CouponUiState.Submitting,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.height(54.dp),
            ) {
              if (couponState is CouponUiState.Submitting) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              } else {
                Text("Redeem", fontWeight = FontWeight.SemiBold)
              }
            }
          }

          when (val cs = couponState) {
            is CouponUiState.Redeemed -> {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = HoverEmerald, modifier = Modifier.size(16.dp))
                Text(
                  text = "Coupon applied! Added ${cs.daysAdded} day(s) of Premium.",
                  style = MaterialTheme.typography.labelMedium,
                  color = HoverEmerald,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
            is CouponUiState.Error -> {
              Text(
                text = cs.message,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
              )
            }
            else -> Unit
          }
        }
      }

      Spacer(
        modifier =
          Modifier.windowInsetsPadding(
            LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
          )
      )
      Spacer(modifier = Modifier.height(104.dp))
    }
  }
}

@Composable
private fun PremiumFeatureRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = HoverCrimson.copy(alpha = 0.14f),
      modifier = Modifier.size(34.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = HoverCrimson,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun StatusTagPill(text: String, accent: Color) {
  Surface(
    shape = CircleShape,
    color = accent.copy(alpha = 0.14f),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = accent,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

private fun formatSourceLabel(source: String?, planCode: String?): String =
  when (source?.lowercase()) {
    "trial" -> "7-Day Free Trial"
    "coupon" -> "Coupon Pass"
    "admin_grant" -> "Admin Grant"
    "payment" ->
      when (planCode) {
        "premium_1m" -> "1 Month Plan"
        "premium_3m" -> "3 Months Plan"
        "premium_6m" -> "6 Months Plan"
        "premium_12m" -> "12 Months Plan"
        else -> "Prepaid UPI"
      }
    else -> "Free Tier"
  }

private fun formatDisplayDate(iso: String?): String {
  if (iso.isNullOrBlank()) return "—"
  return runCatching {
    val instant = Instant.parse(iso)
    DateTimeFormatter.ofPattern("dd MMM yyyy")
      .withZone(ZoneId.systemDefault())
      .format(instant)
  }.getOrDefault("—")
}
