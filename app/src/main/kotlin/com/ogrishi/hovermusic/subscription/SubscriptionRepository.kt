package com.ogrishi.hovermusic.subscription

import com.ogrishi.hovermusic.data.SupabaseClientProvider
import com.ogrishi.hovermusic.supabase.SupabaseRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json

@Singleton
class SubscriptionRepository
@Inject
constructor(
  private val supabaseClientProvider: SupabaseClientProvider,
  private val supabaseRepository: SupabaseRepository,
) {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    encodeDefaults = true
  }

  suspend fun fetchMyEntitlement(): Result<EntitlementResponseDto> =
    runCatching {
      val resp = supabaseClientProvider.getEdgeFunction("my-entitlement")
      val parsed =
        runCatching {
          json.decodeFromString(EntitlementResponseDto.serializer(), resp.body)
        }.getOrNull()
      if (!resp.isSuccessful) {
        val msg = parsed?.error?.takeIf { it.isNotBlank() } ?: "Unable to verify subscription status."
        throw IllegalStateException(msg)
      }
      parsed ?: EntitlementResponseDto()
    }

  suspend fun startFreeTrial(): Result<StartTrialResponseDto> =
    runCatching {
      val deviceId = supabaseRepository.getOrCreateDeviceId()
      val body =
        json.encodeToString(
          StartTrialRequestDto.serializer(),
          StartTrialRequestDto(deviceId = deviceId),
        )
      val resp = supabaseClientProvider.postEdgeFunction("start-free-trial", body)
      val parsed =
        runCatching {
          json.decodeFromString(StartTrialResponseDto.serializer(), resp.body)
        }.getOrNull()
      if (!resp.isSuccessful || parsed == null || !parsed.claimed) {
        val msg =
          parsed?.error?.takeIf { it.isNotBlank() }
            ?: "Unable to start 7-day free trial."
        throw IllegalStateException(msg)
      }
      parsed
    }
}
