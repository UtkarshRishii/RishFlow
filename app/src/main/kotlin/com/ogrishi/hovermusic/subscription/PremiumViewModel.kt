package com.ogrishi.hovermusic.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class PremiumViewModel
@Inject
constructor(
  private val subscriptionManager: SubscriptionManager,
) : ViewModel() {
  val entitlement: StateFlow<EntitlementResponseDto> = subscriptionManager.entitlement
  val isRefreshing: StateFlow<Boolean> = subscriptionManager.isRefreshing

  private val _selectedPlanCode = MutableStateFlow("premium_3m")
  val selectedPlanCode: StateFlow<String> = _selectedPlanCode.asStateFlow()

  private val _isStartingTrial = MutableStateFlow(false)
  val isStartingTrial: StateFlow<Boolean> = _isStartingTrial.asStateFlow()

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  init {
    refresh()
  }

  fun selectPlan(code: String) {
    _selectedPlanCode.value = code
    _actionMessage.value = null
  }

  fun refresh() {
    viewModelScope.launch {
      subscriptionManager.refreshEntitlement(force = true)
    }
  }

  fun startFreeTrial() {
    if (_isStartingTrial.value) return
    viewModelScope.launch {
      _isStartingTrial.value = true
      _actionMessage.value = null
      subscriptionManager
        .startFreeTrial()
        .onSuccess {
          _actionMessage.value = "7-day Free Trial activated!"
        }
        .onFailure { err ->
          _actionMessage.value = err.message ?: "Unable to activate trial."
        }
      _isStartingTrial.value = false
    }
  }

  fun clearMessage() {
    _actionMessage.value = null
  }
}
