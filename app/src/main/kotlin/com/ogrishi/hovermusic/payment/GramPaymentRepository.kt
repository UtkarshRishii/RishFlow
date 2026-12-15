package com.ogrishi.hovermusic.payment

import com.ogrishi.hovermusic.data.SupabaseClientProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json

@Singleton
class GramPaymentRepository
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

  suspend fun createOrder(
    planCode: String,
    clientRequestId: String,
  ): Result<CreateGramOrderResponse> =
    runCatching {
      val reqJson =
        json.encodeToString(
          CreateGramOrderRequest.serializer(),
          CreateGramOrderRequest(planCode = planCode, clientRequestId = clientRequestId),
        )
      val resp = supabaseClientProvider.postEdgeFunction("create-gram-order", reqJson)
      val parsed =
        runCatching {
          json.decodeFromString(CreateGramOrderResponse.serializer(), resp.body)
        }.getOrNull()

      if (!resp.isSuccessful || parsed == null || !parsed.success) {
        val errMsg = parsed?.error?.takeIf { it.isNotBlank() } ?: "Unable to create UPI order."
        throw IllegalStateException(errMsg)
      }
      parsed
    }

  suspend fun fetchPaymentStatus(paymentOrderId: String): Result<PaymentStatusResponse> =
    runCatching {
      val resp =
        supabaseClientProvider.getEdgeFunction(
          slug = "payment-status",
          queryParams = mapOf("id" to paymentOrderId),
        )
      val parsed =
        runCatching {
          json.decodeFromString(PaymentStatusResponse.serializer(), resp.body)
        }.getOrNull()
      if (!resp.isSuccessful || parsed == null) {
        val errMsg = parsed?.error?.takeIf { it.isNotBlank() } ?: "Unable to verify payment status."
        throw IllegalStateException(errMsg)
      }
      parsed
    }
}
