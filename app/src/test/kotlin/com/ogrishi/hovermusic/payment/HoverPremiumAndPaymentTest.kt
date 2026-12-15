package com.ogrishi.hovermusic.payment

import com.ogrishi.hovermusic.coupons.RedeemCouponResponse
import com.ogrishi.hovermusic.subscription.EntitlementResponseDto
import com.ogrishi.hovermusic.subscription.PremiumPlanDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoverPremiumAndPaymentTest {

  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
  }

  @Test
  fun defaultPlans_matchAuthoritativePaisePricing() {
    val plans = PremiumPlanDto.DEFAULT_PLANS
    assertEquals(4, plans.size)
    assertEquals(4900, plans[0].pricePaise)
    assertEquals("₹49", plans[0].formattedPrice)
    assertEquals(12900, plans[1].pricePaise)
    assertEquals("₹129", plans[1].formattedPrice)
    assertEquals(24900, plans[2].pricePaise)
    assertEquals("₹249", plans[2].formattedPrice)
    assertEquals(39900, plans[3].pricePaise)
    assertEquals("₹399", plans[3].formattedPrice)
    assertTrue(plans[3].savingsPercent >= 30)
  }

  @Test
  fun createGramOrderResponse_decodesBackendPayload() {
    val raw =
      """
      {
        "success": true,
        "payment_order_id": "2a2e25f9-1111-4444-8888-aaaaaaaaaaaa",
        "gateway_order_id": "GRAM_ORD_991",
        "amount_paise": 12900,
        "amount": "129.00",
        "qr_url": "https://gateway.anujbots.in/qr_codes/demo.png",
        "payment_url": "https://gateway.anujbots.in/?pay=demo",
        "upi_id": "hover@upi",
        "intent_phonepe": "phonepe://pay?pa=hover@upi",
        "intent_paytm": "paytmmp://pay?pa=hover@upi",
        "expires_at": "2026-12-15T12:05:00Z",
        "status": "pending"
      }
      """.trimIndent()

    val decoded = json.decodeFromString(CreateGramOrderResponse.serializer(), raw)
    assertTrue(decoded.success)
    assertEquals("GRAM_ORD_991", decoded.gatewayOrderId)
    assertEquals(12900, decoded.amountPaise)
    assertEquals("129.00", decoded.amount)
    assertEquals("phonepe://pay?pa=hover@upi", decoded.intentPhonePe)
    assertEquals("paytmmp://pay?pa=hover@upi", decoded.intentPaytm)
  }

  @Test
  fun entitlementAndCouponResponses_decodeCleanly() {
    val entRaw =
      """
      {
        "is_premium": true,
        "subscription_status": "active",
        "plan_code": "premium_6m",
        "source": "payment",
        "starts_at": "2026-12-15T10:00:00Z",
        "expires_at": "2027-06-15T10:00:00Z",
        "days_remaining": 182,
        "trial_claimed": true
      }
      """.trimIndent()
    val ent = json.decodeFromString(EntitlementResponseDto.serializer(), entRaw)
    assertTrue(ent.isPremium)
    assertEquals("active", ent.subscriptionStatus)
    assertEquals("premium_6m", ent.planCode)
    assertEquals(182, ent.daysRemaining)
    assertTrue(ent.trialClaimed)

    val couponRaw =
      """
      {
        "success": false,
        "redeemed": false,
        "error": "This coupon has expired."
      }
      """.trimIndent()
    val coupon = json.decodeFromString(RedeemCouponResponse.serializer(), couponRaw)
    assertFalse(coupon.redeemed)
    assertEquals("This coupon has expired.", coupon.error)
  }

  @Test
  fun paymentStatus_decodesPendingAndPaid() {
    val statusJson =
      """
      {
        "status": "paid",
        "gateway_order_id": "GRAM_900",
        "amount_paise": 39900,
        "paid_at": "2026-12-15T10:03:00Z"
      }
      """.trimIndent()
    val resp = json.decodeFromString(PaymentStatusResponse.serializer(), statusJson)
    assertEquals("paid", resp.status)
    assertEquals(39900, resp.amountPaise)
    assertEquals("GRAM_900", resp.gatewayOrderId)
  }
}
