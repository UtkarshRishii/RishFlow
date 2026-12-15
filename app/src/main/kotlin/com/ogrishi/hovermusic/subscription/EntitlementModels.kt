package com.ogrishi.hovermusic.subscription

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PremiumPlanDto(
  val code: String,
  val name: String,
  @SerialName("duration_months") val durationMonths: Int,
  @SerialName("price_paise") val pricePaise: Int,
  val currency: String = "INR",
) {
  val priceRupees: Int
    get() = pricePaise / 100

  val formattedPrice: String
    get() = "₹$priceRupees"

  val effectiveMonthlyRupees: Int
    get() = (pricePaise / durationMonths.coerceAtLeast(1)) / 100

  val savingsPercent: Int
    get() {
      val baseline = 4900.0 * durationMonths.coerceAtLeast(1)
      if (baseline <= 0.0 || pricePaise >= baseline) return 0
      return (((baseline - pricePaise) / baseline) * 100.0).toInt().coerceIn(0, 99)
    }

  companion object {
    val DEFAULT_PLANS =
      listOf(
        PremiumPlanDto("premium_1m", "1 Month Premium", 1, 4900, "INR"),
        PremiumPlanDto("premium_3m", "3 Months Premium", 3, 12900, "INR"),
        PremiumPlanDto("premium_6m", "6 Months Premium", 6, 24900, "INR"),
        PremiumPlanDto("premium_12m", "12 Months Premium", 12, 39900, "INR"),
      )
  }
}

@Serializable
data class EntitlementResponseDto(
  @SerialName("is_premium") val isPremium: Boolean = false,
  @SerialName("subscription_status") val subscriptionStatus: String = "inactive",
  @SerialName("plan_code") val planCode: String? = null,
  val source: String? = null,
  @SerialName("starts_at") val startsAt: String? = null,
  @SerialName("expires_at") val expiresAt: String? = null,
  @SerialName("days_remaining") val daysRemaining: Int = 0,
  @SerialName("trial_claimed") val trialClaimed: Boolean = false,
  val plans: List<PremiumPlanDto> = emptyList(),
  val error: String? = null,
)

@Serializable
data class StartTrialRequestDto(
  @SerialName("device_id") val deviceId: String? = null,
)

@Serializable
data class StartTrialResponseDto(
  val success: Boolean = false,
  val claimed: Boolean = false,
  @SerialName("subscription_id") val subscriptionId: String? = null,
  @SerialName("plan_code") val planCode: String? = null,
  @SerialName("starts_at") val startsAt: String? = null,
  @SerialName("expires_at") val expiresAt: String? = null,
  val reason: String? = null,
  val error: String? = null,
)
