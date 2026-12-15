package com.ogrishi.hovermusic.coupons

import com.ogrishi.hovermusic.data.SupabaseClientProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class RedeemCouponRequest(
  @SerialName("coupon_code") val couponCode: String,
)

@Serializable
data class RedeemCouponResponse(
  val success: Boolean = false,
  val redeemed: Boolean = false,
  @SerialName("subscription_id") val subscriptionId: String? = null,
  @SerialName("premium_days") val premiumDays: Int = 0,
  @SerialName("starts_at") val startsAt: String? = null,
  @SerialName("expires_at") val expiresAt: String? = null,
  val error: String? = null,
)

@Singleton
class CouponRepository
@Inject
constructor(
  private val supabaseClientProvider: SupabaseClientProvider,
) {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    encodeDefaults = true
  }

  suspend fun redeemCoupon(rawCode: String): Result<RedeemCouponResponse> =
    runCatching {
      val cleanCode = rawCode.trim().replace(" ", "").uppercase()
      require(cleanCode.length in 3..64) { "Enter a valid coupon code." }

      val reqBody =
        json.encodeToString(
          RedeemCouponRequest.serializer(),
          RedeemCouponRequest(couponCode = cleanCode),
        )
      val resp = supabaseClientProvider.postEdgeFunction("redeem-coupon", reqBody)
      val parsed =
        runCatching {
          json.decodeFromString(RedeemCouponResponse.serializer(), resp.body)
        }.getOrNull()

      if (!resp.isSuccessful || parsed == null || !parsed.redeemed) {
        val msg = parsed?.error?.takeIf { it.isNotBlank() } ?: "Invalid or expired coupon code."
        throw IllegalStateException(msg)
      }
      parsed
    }
}
