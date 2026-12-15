package com.ogrishi.hovermusic.payment

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogrishi.hovermusic.subscription.SubscriptionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@HiltViewModel
class PaymentViewModel
@Inject
constructor(
  private val savedStateHandle: SavedStateHandle,
  private val gramPaymentRepository: GramPaymentRepository,
  private val subscriptionManager: SubscriptionManager,
) : ViewModel() {
  companion object {
    private const val KEY_ACTIVE_PLAN = "hover_pay_plan_code"
    private const val KEY_ACTIVE_ORDER_ID = "hover_pay_order_id"
    private const val KEY_ACTIVE_CLIENT_REQ = "hover_pay_client_req_id"
    private const val KEY_ACTIVE_EXPIRES_AT = "hover_pay_expires_at"
    private const val POLL_INTERVAL_MS = 5_000L
  }

  private val _uiState = MutableStateFlow<PaymentUiState>(PaymentUiState.Idle)
  val uiState: StateFlow<PaymentUiState> = _uiState.asStateFlow()

  private var pollingJob: Job? = null
  private var countdownJob: Job? = null
  private var activeOrder: CreateGramOrderResponse? = null

  init {
    val savedPlan = savedStateHandle.get<String>(KEY_ACTIVE_PLAN)
    val savedOrderId = savedStateHandle.get<String>(KEY_ACTIVE_ORDER_ID)
    val savedClientReq = savedStateHandle.get<String>(KEY_ACTIVE_CLIENT_REQ)
    if (!savedPlan.isNullOrBlank() && !savedOrderId.isNullOrBlank() && !savedClientReq.isNullOrBlank()) {
      // Restore order cleanly after process recreation
      initiateOrder(planCode = savedPlan, existingClientRequestId = savedClientReq)
    }
  }

  fun initiateOrder(
    planCode: String,
    existingClientRequestId: String? = null,
  ) {
    val currentState = _uiState.value
    if (
      existingClientRequestId == null &&
      (currentState is PaymentUiState.Loading ||
        (currentState is PaymentUiState.QRReady && currentState.planCode == planCode && currentState.remainingSeconds > 0) ||
        (currentState is PaymentUiState.WaitingForPayment && currentState.planCode == planCode && currentState.remainingSeconds > 0))
    ) {
      return
    }

    stopActiveMonitors()
    val clientReqId = existingClientRequestId ?: UUID.randomUUID().toString()
    savedStateHandle[KEY_ACTIVE_PLAN] = planCode
    savedStateHandle[KEY_ACTIVE_CLIENT_REQ] = clientReqId
    _uiState.value = PaymentUiState.Loading(planCode)

    viewModelScope.launch {
      gramPaymentRepository
        .createOrder(planCode = planCode, clientRequestId = clientReqId)
        .onSuccess { order ->
          if (order.status.equals("paid", ignoreCase = true)) {
            onOrderPaid(planCode, order.paymentOrderId, order.amountPaise)
            return@onSuccess
          }
          activeOrder = order
          savedStateHandle[KEY_ACTIVE_ORDER_ID] = order.paymentOrderId
          savedStateHandle[KEY_ACTIVE_EXPIRES_AT] = order.expiresAt
          val remaining = computeRemainingSeconds(order.expiresAt)
          if (remaining <= 0L) {
            onOrderExpired(planCode)
          } else {
            _uiState.value = PaymentUiState.QRReady(planCode, order, remaining)
            startCountdown(planCode, order)
            startPolling(planCode, order)
          }
        }
        .onFailure { err ->
          val isNet = err is IOException || (err.message?.contains("Unable to resolve", ignoreCase = true) == true)
          _uiState.value =
            PaymentUiState.Failed(
              planCode = planCode,
              message = err.message ?: "Unable to start UPI payment.",
              isNetworkError = isNet,
            )
        }
    }
  }

  fun markWaitingForExternalApp() {
    val current = _uiState.value
    if (current is PaymentUiState.QRReady) {
      _uiState.value =
        PaymentUiState.WaitingForPayment(
          planCode = current.planCode,
          order = current.order,
          remainingSeconds = current.remainingSeconds,
        )
    }
  }

  fun checkStatusNow() {
    val order = activeOrder ?: return
    val planCode = savedStateHandle.get<String>(KEY_ACTIVE_PLAN) ?: return
    viewModelScope.launch {
      verifyOnce(planCode, order)
    }
  }

  fun retryAfterErrorOrExpiry(planCode: String) {
    clearSavedOrder()
    initiateOrder(planCode = planCode, existingClientRequestId = UUID.randomUUID().toString())
  }

  fun cancelCheckout() {
    stopActiveMonitors()
    clearSavedOrder()
    activeOrder = null
    _uiState.value = PaymentUiState.Idle
  }

  private fun startCountdown(planCode: String, order: CreateGramOrderResponse) {
    countdownJob?.cancel()
    countdownJob =
      viewModelScope.launch {
        while (isActive) {
          val remaining = computeRemainingSeconds(order.expiresAt)
          val cur = _uiState.value
          if (remaining <= 0L) {
            verifyOnce(planCode, order)
            if (_uiState.value !is PaymentUiState.Success) {
              onOrderExpired(planCode)
            }
            break
          }
          when (cur) {
            is PaymentUiState.QRReady ->
              _uiState.value = cur.copy(remainingSeconds = remaining)
            is PaymentUiState.WaitingForPayment ->
              _uiState.value = cur.copy(remainingSeconds = remaining)
            else -> break
          }
          delay(1_000L)
        }
      }
  }

  private fun startPolling(planCode: String, order: CreateGramOrderResponse) {
    pollingJob?.cancel()
    pollingJob =
      viewModelScope.launch {
        while (isActive) {
          delay(POLL_INTERVAL_MS)
          val cur = _uiState.value
          if (cur !is PaymentUiState.QRReady && cur !is PaymentUiState.WaitingForPayment) break
          verifyOnce(planCode, order)
        }
      }
  }

  private suspend fun verifyOnce(planCode: String, order: CreateGramOrderResponse) {
    val result = gramPaymentRepository.fetchPaymentStatus(order.paymentOrderId)
    result
      .onSuccess { statusResp ->
        when (statusResp.status.lowercase()) {
          "paid" -> onOrderPaid(planCode, order.paymentOrderId, order.amountPaise)
          "expired" -> onOrderExpired(planCode)
          "failed" -> {
            stopActiveMonitors()
            clearSavedOrder()
            _uiState.value =
              PaymentUiState.Failed(
                planCode = planCode,
                message = "Payment verification failed. If debited, check status in a moment.",
              )
          }
        }
      }
      .onFailure { err ->
        if (err is CancellationException) throw err
        // Keep active countdown/polling on transient network hiccups so user never loses checkout
      }
  }

  private suspend fun onOrderPaid(planCode: String, orderId: String, amountPaise: Int) {
    stopActiveMonitors()
    clearSavedOrder()
    activeOrder = null
    subscriptionManager.refreshEntitlement(force = true)
    _uiState.value =
      PaymentUiState.Success(
        planCode = planCode,
        paymentOrderId = orderId,
        amountPaise = amountPaise,
      )
  }

  private fun onOrderExpired(planCode: String) {
    stopActiveMonitors()
    clearSavedOrder()
    activeOrder = null
    _uiState.value = PaymentUiState.Expired(planCode = planCode)
  }

  private fun computeRemainingSeconds(expiresAtIso: String): Long {
    val expiresMs = runCatching { Instant.parse(expiresAtIso).toEpochMilli() }.getOrNull() ?: return 0L
    return ((expiresMs - System.currentTimeMillis()) / 1_000L).coerceAtLeast(0L)
  }

  private fun stopActiveMonitors() {
    pollingJob?.cancel()
    pollingJob = null
    countdownJob?.cancel()
    countdownJob = null
  }

  private fun clearSavedOrder() {
    savedStateHandle.remove<String>(KEY_ACTIVE_PLAN)
    savedStateHandle.remove<String>(KEY_ACTIVE_ORDER_ID)
    savedStateHandle.remove<String>(KEY_ACTIVE_CLIENT_REQ)
    savedStateHandle.remove<String>(KEY_ACTIVE_EXPIRES_AT)
  }

  override fun onCleared() {
    stopActiveMonitors()
    super.onCleared()
  }
}
