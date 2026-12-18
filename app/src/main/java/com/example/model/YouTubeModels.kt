package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

const val YOUTUBE_AI_SCORE_DISCLAIMER_EN =
    "Internal Skill Up AI Quality Score (0-100) — not an official YouTube rating."
const val YOUTUBE_AI_SCORE_DISCLAIMER_HI =
    "इंटरनल Skill Up AI क्वालिटी स्कोर (0-100) — यह आधिकारिक YouTube रेटिंग नहीं है।"
const val YOUTUBE_SCOPE_NOTE_EN =
    "Curated from a targeted sample of public embeddable YouTube tutorials for this skill (not an exhaustive scan of all YouTube channels)."

@Keep
@IgnoreExtraProperties
data class CuratedYouTubeVideo(
    val videoId: String = "",
    val title: String = "",
    val channelId: String = "",
    val channelTitle: String = "",
    val thumbnailUrl: String = "",
    val durationSeconds: Long = 0L,
    val durationLabel: String = "",
    val publishedAt: String = "",
    val viewCount: Long = 0L,
    val likeCount: Long = -1L,
    val channelSubscriberCount: Long = -1L,
    val level: String = CourseLevel.BEGINNER.id,
    val sequenceOrder: Long = 0L,
    val aiQualityScore: Long = 0L,
    val relevanceScore: Long = 0L,
    val educationalScore: Long = 0L,
    val engagementScore: Long = 0L,
    val freshnessScore: Long = 0L,
    val aiRationale: String = ""
) {
    fun levelEnum(): CourseLevel = CourseLevel.fromId(level)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "videoId" to videoId.trim().take(32),
        "title" to title.trim().take(180),
        "channelId" to channelId.trim().take(64),
        "channelTitle" to channelTitle.trim().take(100),
        "thumbnailUrl" to thumbnailUrl.trim().take(500),
        "durationSeconds" to durationSeconds.coerceIn(0L, 86400L),
        "durationLabel" to durationLabel.trim().take(20),
        "publishedAt" to publishedAt.trim().take(40),
        "viewCount" to viewCount.coerceAtLeast(0L),
        "likeCount" to likeCount.coerceAtLeast(-1L),
        "channelSubscriberCount" to channelSubscriberCount.coerceAtLeast(-1L),
        "level" to levelEnum().id,
        "sequenceOrder" to sequenceOrder.coerceIn(0L, 100L),
        "aiQualityScore" to aiQualityScore.coerceIn(0L, 100L),
        "relevanceScore" to relevanceScore.coerceIn(0L, 100L),
        "educationalScore" to educationalScore.coerceIn(0L, 100L),
        "engagementScore" to engagementScore.coerceIn(0L, 100L),
        "freshnessScore" to freshnessScore.coerceIn(0L, 100L),
        "aiRationale" to aiRationale.trim().take(280)
    )
}

@Keep
@IgnoreExtraProperties
data class YouTubeSkillPlaylist(
    @DocumentId val id: String = "",
    val categoryId: String = SkillCategory.DIGITAL_MARKETING.id,
    val skillNameEn: String = "",
    val skillNameHi: String = "",
    val searchQueryUsed: String = "",
    val sourceScopeNote: String = YOUTUBE_SCOPE_NOTE_EN,
    val published: Boolean = true,
    val videoCount: Long = 0L,
    val beginnerCount: Long = 0L,
    val intermediateCount: Long = 0L,
    val advancedCount: Long = 0L,
    val averageAiScore: Long = 0L,
    val featuredChannels: List<String> = emptyList(),
    val videos: List<CuratedYouTubeVideo> = emptyList(),
    val refreshedBy: String = "",
    @ServerTimestamp val refreshedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): SkillCategory = SkillCategory.fromId(categoryId)

    fun videosForLevel(level: CourseLevel?): List<CuratedYouTubeVideo> {
        val ordered = videos.sortedWith(
            compareBy<CuratedYouTubeVideo> { levelRank(it.levelEnum()) }
                .thenBy { it.sequenceOrder }
                .thenByDescending { it.aiQualityScore }
        )
        return if (level == null) ordered else ordered.filter { it.levelEnum() == level }
    }

    fun isStale(nowMillis: Long = System.currentTimeMillis(), maxAgeHours: Long = 24L): Boolean {
        val lastMillis = refreshedAt?.toDate()?.time ?: return true
        return (nowMillis - lastMillis) >= maxAgeHours * 3_600_000L
    }
}

@Keep
@IgnoreExtraProperties
data class YouTubeSkillProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String = SkillCategory.DIGITAL_MARKETING.id,
    val completedVideoIds: List<String> = emptyList(),
    val lastWatchedVideoId: String = "",
    val totalVideosCount: Long = 0L,
    val progressPercent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class YouTubeVideoCandidate(
    val videoId: String,
    val title: String,
    val description: String,
    val channelId: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val publishedAt: String,
    val durationIso: String,
    val durationSeconds: Long,
    val durationLabel: String,
    val viewCount: Long,
    val likeCount: Long,
    val channelSubscriberCount: Long,
    val channelDescription: String,
    val embeddable: Boolean = true
)

data class AiVideoAssessment(
    val videoId: String,
    val keep: Boolean,
    val level: CourseLevel,
    val sequenceOrder: Int,
    val aiQualityScore: Int,
    val relevanceScore: Int,
    val educationalScore: Int,
    val engagementScore: Int,
    val freshnessScore: Int,
    val aiRationale: String
)

enum class PlaylistRefreshStage {
    IDLE,
    FETCHING_YOUTUBE,
    ANALYZING_WITH_AI,
    SAVING_CACHE
}

data class YouTubeRefreshStatus(
    val activeCategory: SkillCategory? = null,
    val stage: PlaylistRefreshStage = PlaylistRefreshStage.IDLE,
    val batchIndex: Int = 0,
    val batchTotal: Int = 0
) {
    val active: Boolean
        get() = stage != PlaylistRefreshStage.IDLE
}

data class YouTubeSkillQuerySpec(
    val category: SkillCategory,
    val primaryQuery: String,
    val focusTopics: List<String>
)

object YouTubeSkillQueryRegistry {
    private val specs: Map<SkillCategory, YouTubeSkillQuerySpec> = mapOf(
        SkillCategory.DIGITAL_MARKETING to YouTubeSkillQuerySpec(
            category = SkillCategory.DIGITAL_MARKETING,
            primaryQuery = "digital marketing full course tutorial SEO social media ads",
            focusTopics = listOf("SEO basics", "Social media marketing", "Meta & Google Ads", "Analytics & Funnels")
        ),
        SkillCategory.GRAPHIC_DESIGNING to YouTubeSkillQuerySpec(
            category = SkillCategory.GRAPHIC_DESIGNING,
            primaryQuery = "graphic design course tutorial Canva Photoshop typography branding",
            focusTopics = listOf("Color & typography", "Canva & Photoshop", "Social media creatives", "Brand identity")
        ),
        SkillCategory.COMMUNICATION_SKILLS to YouTubeSkillQuerySpec(
            category = SkillCategory.COMMUNICATION_SKILLS,
            primaryQuery = "communication skills training public speaking interview confidence tutorial",
            focusTopics = listOf("Active listening", "Public speaking", "Interview readiness", "Workplace persuasion")
        ),
        SkillCategory.AI_TOOLS_PROMPTING to YouTubeSkillQuerySpec(
            category = SkillCategory.AI_TOOLS_PROMPTING,
            primaryQuery = "prompt engineering AI tools tutorial productivity workflow course",
            focusTopics = listOf("Prompt frameworks", "Everyday AI tools", "Workflow automation", "Advanced prompting")
        ),
        SkillCategory.FREELANCING to YouTubeSkillQuerySpec(
            category = SkillCategory.FREELANCING,
            primaryQuery = "freelancing for beginners tutorial portfolio client proposals pricing",
            focusTopics = listOf("Portfolio building", "Client proposals", "Pricing & negotiation", "Scaling freelance income")
        ),
        SkillCategory.COMPUTER_SKILLS to YouTubeSkillQuerySpec(
            category = SkillCategory.COMPUTER_SKILLS,
            primaryQuery = "computer skills course tutorial Excel spreadsheets office productivity",
            focusTopics = listOf("Essential shortcuts", "Excel formulas & sheets", "Document formatting", "Data dashboards")
        ),
        SkillCategory.ENTREPRENEURSHIP to YouTubeSkillQuerySpec(
            category = SkillCategory.ENTREPRENEURSHIP,
            primaryQuery = "entrepreneurship startup business model marketing sales tutorial course",
            focusTopics = listOf("Idea validation", "Unit economics", "Customer acquisition", "Scaling a small business")
        )
    )

    fun specFor(category: SkillCategory): YouTubeSkillQuerySpec =
        specs.getValue(category)

    fun allSpecs(): List<YouTubeSkillQuerySpec> =
        SkillCategory.entries.map { specFor(it) }
}

object YouTubeIsoDurationParser {
    private val ISO_DURATION_REGEX =
        Regex("^P(?:(\\d+)D)?(?:T(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?)?$")

    fun parseToSeconds(isoDuration: String?): Long {
        if (isoDuration.isNullOrBlank()) return 0L
        val match = ISO_DURATION_REGEX.matchEntire(isoDuration.trim().uppercase(Locale.US))
            ?: return 0L
        val days = match.groupValues[1].toLongOrNull() ?: 0L
        val hours = match.groupValues[2].toLongOrNull() ?: 0L
        val minutes = match.groupValues[3].toLongOrNull() ?: 0L
        val seconds = match.groupValues[4].toLongOrNull() ?: 0L
        return days * 86_400L + hours * 3_600L + minutes * 60L + seconds
    }

    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }
}

fun levelRank(level: CourseLevel): Int = when (level) {
    CourseLevel.BEGINNER -> 0
    CourseLevel.INTERMEDIATE -> 1
    CourseLevel.ADVANCED -> 2
}

object YouTubePlaylistBuilder {
    const val MAX_VIDEOS_PER_PLAYLIST = 18
    const val MIN_TUTORIAL_DURATION_SECONDS = 90L

    fun deduplicateCandidates(
        rawCandidates: List<YouTubeVideoCandidate>,
        minDurationSeconds: Long = MIN_TUTORIAL_DURATION_SECONDS
    ): List<YouTubeVideoCandidate> {
        val seenIds = LinkedHashSet<String>()
        val cleaned = mutableListOf<YouTubeVideoCandidate>()
        for (candidate in rawCandidates) {
            val id = candidate.videoId.trim()
            if (id.isBlank()) continue
            if (!seenIds.add(id)) continue
            if (!candidate.embeddable) continue
            if (candidate.title.isBlank()) continue
            if (candidate.durationSeconds < minDurationSeconds) continue
            cleaned.add(candidate.copy(videoId = id))
        }
        return cleaned
    }

    fun buildOrderedPlaylist(
        category: SkillCategory,
        searchQueryUsed: String,
        candidates: List<YouTubeVideoCandidate>,
        assessments: List<AiVideoAssessment>,
        refreshedBy: String
    ): YouTubeSkillPlaylist {
        val dedupedCandidates = deduplicateCandidates(candidates)
        val candidateById = dedupedCandidates.associateBy { it.videoId }
        val assessmentById = LinkedHashMap<String, AiVideoAssessment>()
        for (assessment in assessments) {
            val id = assessment.videoId.trim()
            if (id.isNotBlank() && !assessmentById.containsKey(id)) {
                assessmentById[id] = assessment.copy(videoId = id)
            }
        }

        val curated = mutableListOf<CuratedYouTubeVideo>()
        for ((videoId, assessment) in assessmentById) {
            if (!assessment.keep) continue
            val candidate = candidateById[videoId] ?: continue
            curated.add(
                CuratedYouTubeVideo(
                    videoId = candidate.videoId,
                    title = candidate.title.trim().take(180),
                    channelId = candidate.channelId.trim().take(64),
                    channelTitle = candidate.channelTitle.trim().ifBlank { "Educational Creator" }.take(100),
                    thumbnailUrl = candidate.thumbnailUrl.trim().take(500),
                    durationSeconds = candidate.durationSeconds.coerceIn(0L, 86400L),
                    durationLabel = candidate.durationLabel.ifBlank {
                        YouTubeIsoDurationParser.formatDuration(candidate.durationSeconds)
                    }.take(20),
                    publishedAt = candidate.publishedAt.trim().take(40),
                    viewCount = candidate.viewCount.coerceAtLeast(0L),
                    likeCount = candidate.likeCount.coerceAtLeast(-1L),
                    channelSubscriberCount = candidate.channelSubscriberCount.coerceAtLeast(-1L),
                    level = assessment.level.id,
                    sequenceOrder = assessment.sequenceOrder.coerceIn(1, 100).toLong(),
                    aiQualityScore = assessment.aiQualityScore.coerceIn(0, 100).toLong(),
                    relevanceScore = assessment.relevanceScore.coerceIn(0, 100).toLong(),
                    educationalScore = assessment.educationalScore.coerceIn(0, 100).toLong(),
                    engagementScore = assessment.engagementScore.coerceIn(0, 100).toLong(),
                    freshnessScore = assessment.freshnessScore.coerceIn(0, 100).toLong(),
                    aiRationale = assessment.aiRationale.trim().take(280)
                )
            )
        }

        val sorted = curated
            .sortedWith(
                compareBy<CuratedYouTubeVideo> { levelRank(it.levelEnum()) }
                    .thenBy { it.sequenceOrder }
                    .thenByDescending { it.aiQualityScore }
            )
            .take(MAX_VIDEOS_PER_PLAYLIST)
            .mapIndexed { idx, video ->
                video.copy(sequenceOrder = (idx + 1).toLong())
            }

        val beginnerCount = sorted.count { it.levelEnum() == CourseLevel.BEGINNER }.toLong()
        val intermediateCount = sorted.count { it.levelEnum() == CourseLevel.INTERMEDIATE }.toLong()
        val advancedCount = sorted.count { it.levelEnum() == CourseLevel.ADVANCED }.toLong()
        val avgScore = if (sorted.isEmpty()) 0L else (sorted.sumOf { it.aiQualityScore } / sorted.size)
        val channels = sorted.map { it.channelTitle }
            .filter { it.isNotBlank() }
            .distinct()
            .take(8)

        return YouTubeSkillPlaylist(
            id = category.id,
            categoryId = category.id,
            skillNameEn = category.titleEn,
            skillNameHi = category.titleHi,
            searchQueryUsed = searchQueryUsed.trim().take(160),
            sourceScopeNote = YOUTUBE_SCOPE_NOTE_EN,
            published = true,
            videoCount = sorted.size.toLong(),
            beginnerCount = beginnerCount,
            intermediateCount = intermediateCount,
            advancedCount = advancedCount,
            averageAiScore = avgScore.coerceIn(0L, 100L),
            featuredChannels = channels,
            videos = sorted,
            refreshedBy = refreshedBy.trim().take(128)
        )
    }
}
