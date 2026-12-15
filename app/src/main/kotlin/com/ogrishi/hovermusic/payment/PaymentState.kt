package com.ogrishi.hovermusic.payment

sealed interface PaymentUiState {
  data object Idle : PaymentUiState

  data class Loading(val planCode: String) : PaymentUiState

  data class QRReady(
    val planCode: String,
    val order: CreateGramOrderResponse,
    val remainingSeconds: Long,
  ) : PaymentUiState

  data class WaitingForPayment(
    val planCode: String,
    val order: CreateGramOrderResponse,
    val remainingSeconds: Long,
  ) : PaymentUiState

  data class Success(
    val planCode: String,
    val paymentOrderId: String,
    val amountPaise: Int,
  ) : PaymentUiState

  data class Expired(
    val planCode: String,
    val message: String = "Payment QR expired after 5 minutes. Generate a fresh QR to continue.",
  ) : PaymentUiState

  data class Failed(
    val planCode: String,
    val message: String,
    val isNetworkError: Boolean = false,
  ) : PaymentUiState
}
