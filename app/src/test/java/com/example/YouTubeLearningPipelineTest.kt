package com.example

import com.example.data.youtube.YouTubeApiException
import com.example.data.youtube.YouTubeApiService
import com.example.data.youtube.YouTubeDataClient
import com.example.data.youtube.YouTubeProxyCandidateDto
import com.example.data.youtube.YouTubeProxyCandidatesResponseDto
import com.example.data.youtube.YouTubeProxyHealthDto
import com.example.data.youtube.YouTubeProxyUrlValidator
import com.example.model.AiVideoAssessment
import com.example.model.CourseLevel
import com.example.model.SkillCategory
import com.example.model.YouTubeIsoDurationParser
import com.example.model.YouTubePlaylistBuilder
import com.example.model.YouTubeSkillQueryRegistry
import com.example.model.YouTubeVideoCandidate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeLearningPipelineTest {

    @Test
    fun allSevenExistingSkillCategoriesHaveDistinctEducationalQueries() {
        val specs = YouTubeSkillQueryRegistry.allSpecs()
        assertEquals(7, SkillCategory.entries.size)
        assertEquals(7, specs.size)
        assertEquals(SkillCategory.entries.toSet(), specs.map { it.category }.toSet())
        assertEquals(7, specs.map { it.primaryQuery.trim().lowercase() }.distinct().size)
        specs.forEach { spec ->
            assertTrue(spec.primaryQuery.isNotBlank())
            assertTrue(spec.focusTopics.size >= 3)
        }
    }

    @Test
    fun isoDurationParserHandlesHoursMinutesSecondsAndInvalidStrings() {
        assertEquals(45L, YouTubeIsoDurationParser.parseToSeconds("PT45S"))
        assertEquals(750L, YouTubeIsoDurationParser.parseToSeconds("PT12M30S"))
        assertEquals(3902L, YouTubeIsoDurationParser.parseToSeconds("PT1H5M2S"))
        assertEquals(7200L, YouTubeIsoDurationParser.parseToSeconds("PT2H"))
        assertEquals(0L, YouTubeIsoDurationParser.parseToSeconds("INVALID"))

        assertEquals("0:45", YouTubeIsoDurationParser.formatDuration(45L))
        assertEquals("12:30", YouTubeIsoDurationParser.formatDuration(750L))
        assertEquals("1:05:02", YouTubeIsoDurationParser.formatDuration(3902L))
    }

    @Test
    fun deduplicateCandidatesRemovesDuplicatesShortsAndNonEmbeddables() {
        val raw = listOf(
            sampleCandidate("vid_001", durationSeconds = 600L),
            sampleCandidate("vid_001", durationSeconds = 600L), // duplicate
            sampleCandidate("vid_short", durationSeconds = 42L), // Short < 90s
            sampleCandidate("vid_blocked", durationSeconds = 500L, embeddable = false),
            sampleCandidate("vid_002", durationSeconds = 1200L)
        )
        val cleaned = YouTubePlaylistBuilder.deduplicateCandidates(raw)
        assertEquals(listOf("vid_001", "vid_002"), cleaned.map { it.videoId })
    }

    @Test
    fun buildOrderedPlaylistOrdersBeginnerIntermediateAdvancedAndFiltersIrrelevant() {
        val candidates = listOf(
            sampleCandidate("vid_adv_1", channel = "Pro Analytics Lab"),
            sampleCandidate("vid_beg_2", channel = "Starter Academy"),
            sampleCandidate("vid_spam", channel = "Clickbait Channel"),
            sampleCandidate("vid_int_1", channel = "Growth Studio"),
            sampleCandidate("vid_beg_1", channel = "Starter Academy")
        )
        val assessments = listOf(
            AiVideoAssessment("vid_adv_1", keep = true, CourseLevel.ADVANCED, 1, 125, 95, 92, 88, 90, "Advanced funnel optimization"),
            AiVideoAssessment("vid_beg_2", keep = true, CourseLevel.BEGINNER, 2, 82, 85, 84, 79, 80, "SEO basics"),
            AiVideoAssessment("vid_spam", keep = false, CourseLevel.BEGINNER, 1, 20, 15, 10, 40, 50, "Off-topic promotional clip"),
            AiVideoAssessment("vid_int_1", keep = true, CourseLevel.INTERMEDIATE, 1, 89, 90, 88, 86, 85, "Meta Ads campaign walkthrough"),
            AiVideoAssessment("vid_beg_1", keep = true, CourseLevel.BEGINNER, 1, 91, 93, 92, 85, 88, "Digital marketing roadmap for beginners"),
            // Duplicate assessment entry should be ignored cleanly
            AiVideoAssessment("vid_beg_1", keep = true, CourseLevel.ADVANCED, 9, 10, 10, 10, 10, 10, "Duplicate")
        )

        val playlist = YouTubePlaylistBuilder.buildOrderedPlaylist(
            category = SkillCategory.DIGITAL_MARKETING,
            searchQueryUsed = "digital marketing full course",
            candidates = candidates,
            assessments = assessments,
            refreshedBy = "uid_123"
        )

        assertEquals("DIGITAL_MARKETING", playlist.categoryId)
        assertEquals(4L, playlist.videoCount)
        assertEquals(2L, playlist.beginnerCount)
        assertEquals(1L, playlist.intermediateCount)
        assertEquals(1L, playlist.advancedCount)
        assertEquals(
            listOf("vid_beg_1", "vid_beg_2", "vid_int_1", "vid_adv_1"),
            playlist.videos.map { it.videoId }
        )
        assertEquals(100L, playlist.videos.last().aiQualityScore)
        assertEquals(listOf(1L, 2L, 3L, 4L), playlist.videos.map { it.sequenceOrder })
        assertEquals(
            listOf("Starter Academy", "Growth Studio", "Pro Analytics Lab"),
            playlist.featuredChannels
        )
    }

    @Test
    fun proxyUrlValidatorAcceptsHttpsAndBlocksCleartextLocalhostPrivateIpsAndPlaceholders() {
        assertEquals(
            "https://us-central1-skillup.cloudfunctions.net/youtubeProxy/",
            YouTubeProxyUrlValidator.validateAndNormalize("https://us-central1-skillup.cloudfunctions.net/youtubeProxy")
        )
        assertNotNull(
            YouTubeProxyUrlValidator.validateAndNormalize("https://youtubeproxy-abc123.a.run.app/")
        )

        // Disallowed schemes, placeholders, loopback, link-local, private RFC1918, and userInfo
        assertNull(YouTubeProxyUrlValidator.validateAndNormalize(""))
        assertNull(YouTubeProxyUrlValidator.validateAndNormalize("https://YOUR-CLOUD-FUNCTION-URL.example.invalid/"))
        assertNull(YouTubeProxyUrlValidator.validateAndNormalize("http://us-central1-skillup.cloudfunctions.net/youtubeProxy"))
        assertNull(YouTubeProxyUrlValidator.validateAndNormalize("https://localhost:8080/"))
        assertNull(YouTubeProxyUrlValidator.validateAndNormalize("https://127.0.0.1/"))
        assertNull(YouTubeProxyUrlValidator.validateAndNormalize("https://192.168.1.10/"))
        assertNull(YouTubeProxyUrlValidator.validateAndNormalize("https://10.0.0.5/"))
        assertNull(YouTubeProxyUrlValidator.validateAndNormalize("https://169.254.169.254/latest/meta-data/"))
        assertNull(YouTubeProxyUrlValidator.validateAndNormalize("https://user:pass@us-central1-skillup.cloudfunctions.net/"))
    }

    @Test
    fun youTubeDataClientRejectsUnconfiguredProxyAndAuthenticatesProxyCallsWithBearerToken() = runTest {
        val unconfiguredClient = YouTubeDataClient(
            proxyBaseUrlProvider = { "https://YOUR-CLOUD-FUNCTION-URL.example.invalid/" },
            idTokenProvider = { "firebase-id-token-abc" }
        )
        assertFalse(unconfiguredClient.isProxyConfigured())

        val unconfiguredHealth = unconfiguredClient.checkProxyHealth()
        assertFalse(unconfiguredHealth.ok)
        assertFalse(unconfiguredHealth.proxyConfigured)

        var threwExpected = false
        try {
            unconfiguredClient.fetchCandidatesForSkill(SkillCategory.AI_TOOLS_PROMPTING)
        } catch (e: YouTubeApiException) {
            threwExpected = e.message.orEmpty().contains("YOUTUBE_PROXY_BASE_URL", ignoreCase = true)
        }
        assertTrue(threwExpected)

        var capturedAuthHeader: String? = null
        var capturedCategoryId: String? = null
        val fakeProxyService = object : YouTubeApiService {
            override suspend fun getHealth(authorization: String): YouTubeProxyHealthDto {
                capturedAuthHeader = authorization
                return YouTubeProxyHealthDto(
                    status = "ok",
                    service = "skillup-youtube-proxy",
                    authenticatedUid = "uid_admin_01",
                    youtubeApiConfigured = true,
                    supportedCategories = SkillCategory.entries.map { it.id }
                )
            }

            override suspend fun getCandidates(
                authorization: String,
                categoryId: String,
                maxResults: Int
            ): YouTubeProxyCandidatesResponseDto {
                capturedAuthHeader = authorization
                capturedCategoryId = categoryId
                return YouTubeProxyCandidatesResponseDto(
                    categoryId = categoryId,
                    queryUsed = "prompt engineering ai tools tutorial complete course",
                    candidates = listOf(
                        YouTubeProxyCandidateDto(
                            videoId = "abc12345678",
                            title = "Prompt Engineering Complete Guide",
                            description = "Learn structured prompting step by step.",
                            channelId = "UC_1",
                            channelTitle = "AI Academy Official",
                            thumbnailUrl = "https://i.ytimg.com/vi/abc12345678/hqdefault.jpg",
                            publishedAt = "2025-10-01T12:00:00Z",
                            durationIso = "PT18M45S",
                            durationSeconds = 1125L,
                            durationLabel = "18:45",
                            viewCount = 54_000L,
                            likeCount = 3_100L,
                            channelSubscriberCount = 250_000L,
                            channelDescription = "Practical AI tutorials",
                            embeddable = true
                        ),
                        YouTubeProxyCandidateDto(
                            videoId = "short123456",
                            title = "30 second tip",
                            channelId = "UC_1",
                            channelTitle = "AI Academy Official",
                            durationIso = "PT30S",
                            durationSeconds = 30L,
                            embeddable = true
                        )
                    )
                )
            }
        }

        val liveLikeClient = YouTubeDataClient(
            proxyBaseUrlProvider = { "https://us-central1-skillup.cloudfunctions.net/youtubeProxy" },
            idTokenProvider = { "firebase-id-token-xyz" },
            serviceOverride = fakeProxyService
        )
        assertTrue(liveLikeClient.isProxyConfigured())

        val health = liveLikeClient.checkProxyHealth()
        assertTrue(health.ok)
        assertTrue(health.serverYouTubeKeyReady)
        assertEquals(7, health.supportedCategoryCount)
        assertEquals("Bearer firebase-id-token-xyz", capturedAuthHeader)

        val fetched = liveLikeClient.fetchCandidatesForSkill(SkillCategory.AI_TOOLS_PROMPTING)
        assertEquals("Bearer firebase-id-token-xyz", capturedAuthHeader)
        assertEquals("AI_TOOLS_PROMPTING", capturedCategoryId)
        assertEquals(1, fetched.candidates.size)
        val first = fetched.candidates.first()
        assertEquals("abc12345678", first.videoId)
        assertEquals("AI Academy Official", first.channelTitle)
        assertEquals("18:45", first.durationLabel)
        assertEquals(250_000L, first.channelSubscriberCount)
        assertEquals(3_100L, first.likeCount)
    }

    private fun sampleCandidate(
        videoId: String,
        channel: String = "Skill Up Educator",
        durationSeconds: Long = 900L,
        embeddable: Boolean = true
    ) = YouTubeVideoCandidate(
        videoId = videoId,
        title = "Tutorial $videoId",
        description = "Educational tutorial description",
        channelId = "UC_$videoId",
        channelTitle = channel,
        thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
        publishedAt = "2025-11-01T00:00:00Z",
        durationIso = "PT15M",
        durationSeconds = durationSeconds,
        durationLabel = YouTubeIsoDurationParser.formatDuration(durationSeconds),
        viewCount = 42_000L,
        likeCount = 1_800L,
        channelSubscriberCount = 120_000L,
        channelDescription = "Educational tutorials",
        embeddable = embeddable
    )
}
