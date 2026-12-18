package com.example.data.youtube

import android.util.Log
import com.example.BuildConfig
import com.example.model.SkillCategory
import com.example.model.YouTubeIsoDurationParser
import com.example.model.YouTubePlaylistBuilder
import com.example.model.YouTubeSkillQueryRegistry
import com.example.model.YouTubeVideoCandidate
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "YouTubeProxyClient"

class YouTubeApiException(message: String, cause: Throwable? = null) : Exception(message, cause)

data class YouTubeFetchResult(
    val queryUsed: String,
    val candidates: List<YouTubeVideoCandidate>
)

data class ProxyHealthCheckResult(
    val ok: Boolean,
    val proxyConfigured: Boolean,
    val serverYouTubeKeyReady: Boolean,
    val latencyMs: Long,
    val supportedCategoryCount: Int,
    val message: String
)

object YouTubeProxyUrlValidator {
    private val PLACEHOLDER_MARKERS = listOf(
        "your-cloud-function-url",
        ".example.invalid",
        "example.com",
        "changeme"
    )

    fun validateAndNormalize(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase(Locale.US)
        if (PLACEHOLDER_MARKERS.any { it in lower }) return null

        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase(Locale.US)?.trim().orEmpty()
        if (host.isEmpty() || isDisallowedHost(host)) return null
        if (!uri.userInfo.isNullOrBlank()) return null

        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    private fun isDisallowedHost(host: String): Boolean {
        if (host == "localhost" || host == "::1" || host == "0.0.0.0" || host.endsWith(".local")) {
            return true
        }
        val ipv4Parts = host.split(".")
        if (ipv4Parts.size == 4 && ipv4Parts.all { it.toIntOrNull() in 0..255 }) {
            val a = ipv4Parts[0].toInt()
            val b = ipv4Parts[1].toInt()
            if (a == 127 || a == 10 || a == 0) return true
            if (a == 169 && b == 254) return true
            if (a == 192 && b == 168) return true
            if (a == 172 && b in 16..31) return true
        }
        return false
    }
}

/**
 * Secure Android client for Skill Up AI's YouTube Data API v3 Cloud Function proxy.
 * Zero API keys are stored in BuildConfig or the APK; every request authenticates
 * with the signed-in student's Firebase ID token.
 */
class YouTubeDataClient(
    private val proxyBaseUrlProvider: () -> String = { BuildConfig.YOUTUBE_PROXY_BASE_URL },
    private val idTokenProvider: suspend () -> String? = { defaultFirebaseIdToken() },
    private val serviceOverride: YouTubeApiService? = null
) {
    @Volatile
    private var cachedBaseUrl: String? = null
    @Volatile
    private var cachedService: YouTubeApiService? = null

    fun validatedProxyBaseUrl(): String? =
        YouTubeProxyUrlValidator.validateAndNormalize(proxyBaseUrlProvider())

    fun isProxyConfigured(): Boolean = validatedProxyBaseUrl() != null

    private fun resolveService(): YouTubeApiService {
        if (serviceOverride != null) return serviceOverride
        val baseUrl = validatedProxyBaseUrl()
            ?: throw YouTubeApiException(
                "YouTube backend proxy URL is not configured. Deploy functions/youtubeProxy with your server-side YOUTUBE_API_KEY secret, then set YOUTUBE_PROXY_BASE_URL in the AI Studio Secrets panel."
            )
        val current = cachedService
        if (current != null && cachedBaseUrl == baseUrl) return current
        val created = createRetrofitService(baseUrl)
        cachedBaseUrl = baseUrl
        cachedService = created
        return created
    }

    private suspend fun requireBearerHeader(): String {
        val token = try {
            idTokenProvider()?.trim()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to retrieve Firebase ID token for YouTube proxy", e)
            throw YouTubeApiException(
                "Unable to verify your Firebase Auth session token. Please sign in again.",
                e
            )
        }
        if (token.isNullOrBlank()) {
            throw YouTubeApiException("Please sign in with Google before calling the YouTube backend proxy.")
        }
        return "Bearer $token"
    }

    suspend fun checkProxyHealth(): ProxyHealthCheckResult {
        val baseUrl = validatedProxyBaseUrl()
        if (serviceOverride == null && baseUrl == null) {
            return ProxyHealthCheckResult(
                ok = false,
                proxyConfigured = false,
                serverYouTubeKeyReady = false,
                latencyMs = 0L,
                supportedCategoryCount = 0,
                message = "YOUTUBE_PROXY_BASE_URL not configured yet. Deploy functions/youtubeProxy and set its HTTPS URL in AI Studio Secrets."
            )
        }

        val startMs = System.currentTimeMillis()
        return try {
            val authHeader = requireBearerHeader()
            val health = resolveService().getHealth(authorization = authHeader)
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val isOk = health.status.equals("ok", ignoreCase = true)
            val msg = when {
                isOk && health.youtubeApiConfigured ->
                    "Proxy reachable (${elapsed}ms), Firebase Auth verified, server YOUTUBE_API_KEY ready."
                isOk ->
                    "Proxy reachable (${elapsed}ms), but server secret YOUTUBE_API_KEY is not set in Firebase Secret Manager."
                else ->
                    "Proxy responded with unexpected status: ${health.status ?: "unknown"}."
            }
            ProxyHealthCheckResult(
                ok = isOk && health.youtubeApiConfigured,
                proxyConfigured = true,
                serverYouTubeKeyReady = health.youtubeApiConfigured,
                latencyMs = elapsed,
                supportedCategoryCount = health.supportedCategories.size,
                message = msg
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: YouTubeApiException) {
            ProxyHealthCheckResult(
                ok = false,
                proxyConfigured = isProxyConfigured() || serviceOverride != null,
                serverYouTubeKeyReady = false,
                latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                supportedCategoryCount = 0,
                message = e.message ?: "Proxy authentication failed."
            )
        } catch (e: HttpException) {
            val body = runCatching { e.response()?.errorBody()?.string().orEmpty() }.getOrDefault("")
            ProxyHealthCheckResult(
                ok = false,
                proxyConfigured = true,
                serverYouTubeKeyReady = false,
                latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                supportedCategoryCount = 0,
                message = mapHttpError(e.code(), body)
            )
        } catch (e: IOException) {
            ProxyHealthCheckResult(
                ok = false,
                proxyConfigured = true,
                serverYouTubeKeyReady = false,
                latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                supportedCategoryCount = 0,
                message = "Could not reach backend proxy over HTTPS. Verify deployment and network connectivity."
            )
        } catch (e: Exception) {
            ProxyHealthCheckResult(
                ok = false,
                proxyConfigured = true,
                serverYouTubeKeyReady = false,
                latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                supportedCategoryCount = 0,
                message = e.localizedMessage ?: "Proxy health check failed."
            )
        }
    }

    suspend fun fetchCandidatesForSkill(
        category: SkillCategory,
        maxResults: Int = 15
    ): YouTubeFetchResult {
        val service = resolveService()
        val authHeader = requireBearerHeader()
        val fallbackQuery = YouTubeSkillQueryRegistry.specFor(category).primaryQuery

        return try {
            val response = service.getCandidates(
                authorization = authHeader,
                categoryId = category.id,
                maxResults = maxResults.coerceIn(5, 18)
            )

            val rawCandidates = response.candidates.mapNotNull { dto ->
                val videoId = dto.videoId?.trim().orEmpty()
                val title = dto.title?.trim().orEmpty()
                if (videoId.isBlank() || title.isBlank()) return@mapNotNull null

                val durationSec = dto.durationSeconds
                    ?: YouTubeIsoDurationParser.parseToSeconds(dto.durationIso)
                val durationLabel = dto.durationLabel?.takeIf { it.isNotBlank() }
                    ?: YouTubeIsoDurationParser.formatDuration(durationSec)

                YouTubeVideoCandidate(
                    videoId = videoId,
                    title = title,
                    description = dto.description.orEmpty().trim().take(600),
                    channelId = dto.channelId.orEmpty().trim(),
                    channelTitle = dto.channelTitle.orEmpty().trim().ifBlank { "Educational Creator" },
                    thumbnailUrl = dto.thumbnailUrl?.takeIf { it.isNotBlank() }
                        ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                    publishedAt = dto.publishedAt.orEmpty().trim(),
                    durationIso = dto.durationIso.orEmpty(),
                    durationSeconds = durationSec,
                    durationLabel = durationLabel,
                    viewCount = (dto.viewCount ?: 0L).coerceAtLeast(0L),
                    likeCount = (dto.likeCount ?: -1L).coerceAtLeast(-1L),
                    channelSubscriberCount = (dto.channelSubscriberCount ?: -1L).coerceAtLeast(-1L),
                    channelDescription = dto.channelDescription.orEmpty().trim().take(240),
                    embeddable = dto.embeddable ?: true
                )
            }

            val cleaned = YouTubePlaylistBuilder.deduplicateCandidates(rawCandidates)
            if (cleaned.isEmpty()) {
                throw YouTubeApiException(
                    "Backend proxy returned no full-length embeddable YouTube tutorials for ${category.titleEn}."
                )
            }

            YouTubeFetchResult(
                queryUsed = response.queryUsed?.takeIf { it.isNotBlank() } ?: fallbackQuery,
                candidates = cleaned
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: YouTubeApiException) {
            throw e
        } catch (e: HttpException) {
            val errorBody = runCatching { e.response()?.errorBody()?.string().orEmpty() }.getOrDefault("")
            Log.e(TAG, "YouTube proxy HTTP ${e.code()}: $errorBody", e)
            throw YouTubeApiException(mapHttpError(e.code(), errorBody), e)
        } catch (e: IOException) {
            Log.e(TAG, "Network error calling YouTube backend proxy", e)
            throw YouTubeApiException(
                "Unable to reach the Skill Up AI YouTube backend proxy. Check your internet connection and proxy deployment.",
                e
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error calling YouTube backend proxy", e)
            throw YouTubeApiException(
                "YouTube proxy request failed: ${e.localizedMessage ?: "unexpected error"}",
                e
            )
        }
    }

    private fun mapHttpError(code: Int, body: String): String {
        val lower = body.lowercase(Locale.US)
        return when {
            code == 401 ->
                "Backend proxy rejected your Firebase session token (HTTP 401). Sign out and sign back in with Google."
            code == 429 || (code == 403 && ("quota" in lower || "daily limit" in lower)) ->
                "YouTube Data API daily quota limit reached on the backend proxy. Cached Firestore playlists remain available."
            code == 503 ->
                "Backend proxy is running, but server-side YOUTUBE_API_KEY is not configured in Firebase Secret Manager."
            code == 404 ->
                "YouTube proxy endpoint not found (HTTP 404). Verify YOUTUBE_PROXY_BASE_URL points to your deployed youtubeProxy function."
            else ->
                "YouTube backend proxy returned HTTP $code. Check Cloud Functions logs and try again."
        }
    }

    companion object {
        private suspend fun defaultFirebaseIdToken(): String? {
            val user = Firebase.auth.currentUser ?: return null
            return user.getIdToken(false).await().token
        }

        private fun createRetrofitService(baseUrl: String): YouTubeApiService {
            val okHttp = OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttp)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(YouTubeApiService::class.java)
        }
    }
}
