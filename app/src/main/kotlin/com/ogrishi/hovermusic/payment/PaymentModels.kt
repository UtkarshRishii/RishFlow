package com.ogrishi.hovermusic.payment

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CreateGramOrderRequest(
  @SerialName("plan_code") val planCode: String,
  @SerialName("client_request_id") val clientRequestId: String,
)

@Serializable
data class CreateGramOrderResponse(
  val success: Boolean = false,
  @SerialName("payment_order_id") val paymentOrderId: String = "",
  @SerialName("gateway_order_id") val gatewayOrderId: String = "",
  @SerialName("amount_paise") val amountPaise: Int = 0,
  val amount: String = "",
  @SerialName("qr_url") val qrUrl: String = "",
  @SerialName("payment_url") val paymentUrl: String = "",
  @SerialName("upi_id") val upiId: String? = null,
  @SerialName("intent_phonepe") val intentPhonePe: String? = null,
  @SerialName("intent_paytm") val intentPaytm: String? = null,
  @SerialName("expires_at") val expiresAt: String = "",
  val status: String = "",
  val error: String? = null,
)

@Serializable
data class PaymentStatusResponse(
  val status: String = "pending",
  @SerialName("gateway_order_id") val gatewayOrderId: String? = null,
  @SerialName("amount_paise") val amountPaise: Int = 0,
  @SerialName("expires_at") val expiresAt: String? = null,
  @SerialName("paid_at") val paidAt: String? = null,
  val error: String? = null,
)
