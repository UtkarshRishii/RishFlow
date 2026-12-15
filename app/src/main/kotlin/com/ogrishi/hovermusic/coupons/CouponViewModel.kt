package com.ogrishi.hovermusic.coupons

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ogrishi.hovermusic.subscription.SubscriptionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CouponUiState {
  data object Idle : CouponUiState

  data object Submitting : CouponUiState

  data class Redeemed(val daysAdded: Int, val expiresAt: String?) : CouponUiState

  data class Error(val message: String) : CouponUiState
}

@HiltViewModel
class CouponViewModel
@Inject
constructor(
  private val couponRepository: CouponRepository,
  private val subscriptionManager: SubscriptionManager,
) : ViewModel() {
  private val _uiState = MutableStateFlow<CouponUiState>(CouponUiState.Idle)
  val uiState: StateFlow<CouponUiState> = _uiState.asStateFlow()

  fun redeem(code: String) {
    if (_uiState.value is CouponUiState.Submitting) return
    viewModelScope.launch {
      _uiState.value = CouponUiState.Submitting
      couponRepository
        .redeemCoupon(code)
        .onSuccess { res ->
          subscriptionManager.refreshEntitlement(force = true)
          _uiState.value =
            CouponUiState.Redeemed(
              daysAdded = res.premiumDays,
              expiresAt = res.expiresAt,
            )
        }
        .onFailure { err ->
          _uiState.value = CouponUiState.Error(err.message ?: "Unable to redeem coupon.")
        }
    }
  }

  fun resetState() {
    _uiState.value = CouponUiState.Idle
  }
}
