package com.ogrishi.hovermusic.data

import com.ogrishi.hovermusic.supabase.SupabaseConfig
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class EdgeHttpResponse(
  val code: Int,
  val isSuccessful: Boolean,
  val body: String,
)

/**
 * Shared Supabase networking provider combining the public Supabase publishable key
 * with freshly minted Clerk session JWTs for authenticated Edge Function requests.
 */
@Singleton
class SupabaseClientProvider
@Inject
constructor(
  private val clerkTokenProvider: ClerkTokenProvider,
) {
  companion object {
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
  }

  val config: SupabaseConfig = SupabaseConfig()

  val httpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .build()

  fun edgeFunctionUrl(slug: String, queryParams: Map<String, String> = emptyMap()): String {
    val base = "${config.baseUrl.trim().trimEnd('/')}/functions/v1/${slug.trim('/')}"
    if (queryParams.isEmpty()) return base
    val query =
      queryParams.entries.joinToString("&") { (k, v) ->
        "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
      }
    return "$base?$query"
  }

  suspend fun getEdgeFunction(
    slug: String,
    queryParams: Map<String, String> = emptyMap(),
  ): EdgeHttpResponse = executeWithAuthRetry { token ->
    Request.Builder()
      .url(edgeFunctionUrl(slug, queryParams))
      .header("apikey", config.anonKey)
      .header("Authorization", "Bearer $token")
      .header("Accept", "application/json")
      .get()
      .build()
  }

  suspend fun postEdgeFunction(
    slug: String,
    jsonBody: String = "{}",
  ): EdgeHttpResponse = executeWithAuthRetry { token ->
    Request.Builder()
      .url(edgeFunctionUrl(slug))
      .header("apikey", config.anonKey)
      .header("Authorization", "Bearer $token")
      .header("Accept", "application/json")
      .header("Content-Type", "application/json")
      .post(jsonBody.toRequestBody(JSON_MEDIA))
      .build()
  }

  private suspend fun executeWithAuthRetry(buildRequest: (token: String) -> Request): EdgeHttpResponse =
    withContext(Dispatchers.IO) {
      if (!config.isConfigured) {
        return@withContext EdgeHttpResponse(
          code = 503,
          isSuccessful = false,
          body = """{"error":"Supabase publishable key is missing in build configuration."}""",
        )
      }

      var token = clerkTokenProvider.getSessionToken(forceRefresh = false)
      if (token.isNullOrBlank()) {
        token = clerkTokenProvider.getSessionToken(forceRefresh = true)
      }
      if (token.isNullOrBlank()) {
        return@withContext EdgeHttpResponse(
          code = 401,
          isSuccessful = false,
          body = """{"error":"Please sign in with Clerk to continue."}""",
        )
      }

      val first = executeCall(buildRequest(token))
      if (first.code == 401) {
        val refreshed = clerkTokenProvider.getSessionToken(forceRefresh = true)
        if (!refreshed.isNullOrBlank() && refreshed != token) {
          return@withContext executeCall(buildRequest(refreshed))
        }
      }
      first
    }

  private fun executeCall(request: Request): EdgeHttpResponse =
    httpClient.newCall(request).execute().use { resp ->
      EdgeHttpResponse(
        code = resp.code,
        isSuccessful = resp.isSuccessful,
        body = resp.body?.string().orEmpty(),
      )
    }
}
