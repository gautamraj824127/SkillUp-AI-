package com.example.data.youtube

import com.squareup.moshi.Json
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

/**
 * Retrofit contract for the secure Skill Up AI Firebase Cloud Function proxy.
 * Zero YouTube API keys are ever sent from or stored in the Android client;
 * every request is authenticated with a verified Firebase Auth Bearer ID token.
 */
interface YouTubeApiService {

    @GET("health")
    suspend fun getHealth(
        @Header("Authorization") authorization: String
    ): YouTubeProxyHealthDto

    @GET("youtube/candidates")
    suspend fun getCandidates(
        @Header("Authorization") authorization: String,
        @Query("categoryId") categoryId: String,
        @Query("maxResults") maxResults: Int = 15
    ): YouTubeProxyCandidatesResponseDto
}

data class YouTubeProxyHealthDto(
    @Json(name = "status") val status: String? = null,
    @Json(name = "service") val service: String? = null,
    @Json(name = "authenticatedUid") val authenticatedUid: String? = null,
    @Json(name = "youtubeApiConfigured") val youtubeApiConfigured: Boolean = false,
    @Json(name = "supportedCategories") val supportedCategories: List<String> = emptyList()
)

data class YouTubeProxyCandidatesResponseDto(
    @Json(name = "categoryId") val categoryId: String? = null,
    @Json(name = "queryUsed") val queryUsed: String? = null,
    @Json(name = "candidates") val candidates: List<YouTubeProxyCandidateDto> = emptyList()
)

data class YouTubeProxyCandidateDto(
    @Json(name = "videoId") val videoId: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "channelId") val channelId: String? = null,
    @Json(name = "channelTitle") val channelTitle: String? = null,
    @Json(name = "thumbnailUrl") val thumbnailUrl: String? = null,
    @Json(name = "publishedAt") val publishedAt: String? = null,
    @Json(name = "durationIso") val durationIso: String? = null,
    @Json(name = "durationSeconds") val durationSeconds: Long? = null,
    @Json(name = "durationLabel") val durationLabel: String? = null,
    @Json(name = "viewCount") val viewCount: Long? = null,
    @Json(name = "likeCount") val likeCount: Long? = null,
    @Json(name = "channelSubscriberCount") val channelSubscriberCount: Long? = null,
    @Json(name = "channelDescription") val channelDescription: String? = null,
    @Json(name = "embeddable") val embeddable: Boolean? = null
)
