package com.ogrishi.hovermusic.subscription

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.music.echo.auth.HoverAuthRepository
import com.music.echo.auth.HoverAuthSessionState
import com.ogrishi.hovermusic.utils.dataStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SubscriptionEntryPoint {
  fun subscriptionManager(): SubscriptionManager
}

object SubscriptionCacheKeys {
  val CachedUidKey = stringPreferencesKey("hover_sub_cached_uid")
  val CachedPlanCodeKey = stringPreferencesKey("hover_sub_cached_plan")
  val CachedSourceKey = stringPreferencesKey("hover_sub_cached_source")
  val CachedExpiresAtMsKey = longPreferencesKey("hover_sub_cached_expires_ms")
  val CachedSyncedAtMsKey = longPreferencesKey("hover_sub_cached_synced_ms")
}

/**
 * Server-authoritative Premium entitlement coordinator.
 * Uses only a short-lived (15 minute) TTL fallback when network is unreachable;
 * never trusts an arbitrary permanent local boolean for Premium access.
 */
@Singleton
class SubscriptionManager
@Inject
constructor(
  @ApplicationContext private val context: Context,
  private val subscriptionRepository: SubscriptionRepository,
  hoverAuthRepository: HoverAuthRepository,
) {
  companion object {
    private const val OFFLINE_CACHE_MAX_AGE_MS = 15 * 60 * 1000L
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _entitlement = MutableStateFlow(EntitlementResponseDto(plans = PremiumPlanDto.DEFAULT_PLANS))
  val entitlement: StateFlow<EntitlementResponseDto> = _entitlement.asStateFlow()

  private val _isRefreshing = MutableStateFlow(false)
  val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

  private val _lastError = MutableStateFlow<String?>(null)
  val lastError: StateFlow<String?> = _lastError.asStateFlow()

  private val _hasSyncedOnce = MutableStateFlow(false)
  val hasSyncedOnce: StateFlow<Boolean> = _hasSyncedOnce.asStateFlow()

  private var currentUid: String? = null

  init {
    scope.launch {
      hoverAuthRepository.sessionState
        .map { state -> (state as? HoverAuthSessionState.Authenticated)?.profile?.uid }
        .distinctUntilChanged()
        .collectLatest { uid ->
          currentUid = uid
          if (uid.isNullOrBlank()) {
            clearEntitlement()
          } else {
            _hasSyncedOnce.value = false
            hydrateShortLivedCacheIfValid(uid)
            refreshEntitlement(force = true)
          }
        }
    }
  }

  suspend fun refreshEntitlement(force: Boolean = false): Result<EntitlementResponseDto> {
    val uid = currentUid ?: return Result.failure(IllegalStateException("Not signed in."))
    if (_isRefreshing.value && !force) {
      return Result.success(_entitlement.value)
    }
    _isRefreshing.value = true
    val result = subscriptionRepository.fetchMyEntitlement()
    result
      .onSuccess { dto ->
        val effectivePlans = dto.plans.ifEmpty { PremiumPlanDto.DEFAULT_PLANS }
        val normalized = dto.copy(plans = effectivePlans)
        _entitlement.value = normalized
        _lastError.value = null
        _hasSyncedOnce.value = true
        persistShortLivedCache(uid, normalized)
      }
      .onFailure { err ->
        _lastError.value = err.message
        Timber.d(err, "Unable to refresh entitlement; keeping bounded grace state if valid")
        hydrateShortLivedCacheIfValid(uid)
      }
    _isRefreshing.value = false
    return result
  }

  suspend fun startFreeTrial(): Result<StartTrialResponseDto> {
    val res = subscriptionRepository.startFreeTrial()
    if (res.isSuccess) {
      refreshEntitlement(force = true)
    }
    return res
  }

  suspend fun clearEntitlement() {
    _entitlement.value = EntitlementResponseDto(plans = PremiumPlanDto.DEFAULT_PLANS)
    _lastError.value = null
    _hasSyncedOnce.value = false
    context.dataStore.edit { prefs ->
      prefs.remove(SubscriptionCacheKeys.CachedUidKey)
      prefs.remove(SubscriptionCacheKeys.CachedPlanCodeKey)
      prefs.remove(SubscriptionCacheKeys.CachedSourceKey)
      prefs.remove(SubscriptionCacheKeys.CachedExpiresAtMsKey)
      prefs.remove(SubscriptionCacheKeys.CachedSyncedAtMsKey)
    }
  }

  private suspend fun persistShortLivedCache(uid: String, dto: EntitlementResponseDto) {
    val expiresMs =
      dto.expiresAt?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: 0L
    context.dataStore.edit { prefs ->
      prefs[SubscriptionCacheKeys.CachedUidKey] = uid
      prefs[SubscriptionCacheKeys.CachedPlanCodeKey] = dto.planCode.orEmpty()
      prefs[SubscriptionCacheKeys.CachedSourceKey] = dto.source.orEmpty()
      prefs[SubscriptionCacheKeys.CachedExpiresAtMsKey] = if (dto.isPremium) expiresMs else 0L
      prefs[SubscriptionCacheKeys.CachedSyncedAtMsKey] = System.currentTimeMillis()
    }
  }

  private suspend fun hydrateShortLivedCacheIfValid(uid: String) {
    val prefs = context.dataStore.data.first()
    val cachedUid = prefs[SubscriptionCacheKeys.CachedUidKey].orEmpty()
    val syncedAt = prefs[SubscriptionCacheKeys.CachedSyncedAtMsKey] ?: 0L
    val expiresAt = prefs[SubscriptionCacheKeys.CachedExpiresAtMsKey] ?: 0L
    val now = System.currentTimeMillis()

    val validShortLived =
      cachedUid == uid &&
        syncedAt > 0L &&
        (now - syncedAt) <= OFFLINE_CACHE_MAX_AGE_MS &&
        expiresAt > now

    if (validShortLived) {
      val daysLeft = ((expiresAt - now + 86_399_999L) / 86_400_000L).toInt().coerceAtLeast(1)
      _entitlement.value =
        _entitlement.value.copy(
          isPremium = true,
          subscriptionStatus = "active",
          planCode = prefs[SubscriptionCacheKeys.CachedPlanCodeKey].orEmpty().ifBlank { null },
          source = prefs[SubscriptionCacheKeys.CachedSourceKey].orEmpty().ifBlank { null },
          expiresAt = Instant.ofEpochMilli(expiresAt).toString(),
          daysRemaining = daysLeft,
        )
    } else if (_entitlement.value.isPremium && expiresAt <= now) {
      _entitlement.value =
        _entitlement.value.copy(
          isPremium = false,
          subscriptionStatus = "expired",
          daysRemaining = 0,
        )
    }
  }
}
