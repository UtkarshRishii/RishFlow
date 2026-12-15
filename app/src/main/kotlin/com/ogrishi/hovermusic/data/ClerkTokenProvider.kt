package com.ogrishi.hovermusic.data

import com.clerk.api.Clerk
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.session.GetTokenOptions
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

/**
 * Retrieves short-lived signed Clerk session JWTs on demand without persisting raw tokens
 * to local DataStore preferences or writing tokens to logs.
 */
@Singleton
class ClerkTokenProvider @Inject constructor() {
  suspend fun getSessionToken(forceRefresh: Boolean = false): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        when (val result = Clerk.auth.getToken(GetTokenOptions(skipCache = forceRefresh))) {
          is ClerkResult.Success -> result.value.takeIf { it.isNotBlank() }
          is ClerkResult.Failure -> {
            Timber.d("Clerk session token unavailable (session not ready or signed out)")
            null
          }
        }
      }.getOrNull()
    }
}
