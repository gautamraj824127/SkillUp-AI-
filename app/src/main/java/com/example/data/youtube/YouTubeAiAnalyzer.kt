package com.example.data.youtube

import android.util.Log
import com.example.model.AiVideoAssessment
import com.example.model.CourseLevel
import com.example.model.SkillCategory
import com.example.model.YouTubePlaylistBuilder
import com.example.model.YouTubeSkillPlaylist
import com.example.model.YouTubeSkillQueryRegistry
import com.example.model.YouTubeVideoCandidate
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "YouTubeAiAnalyzer"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class YouTubeAiAnalyzer {

    private val systemInstruction = content {
        text(
            "You are the Skill Up AI Curriculum Analyst. You evaluate ONLY the provided sample of public YouTube tutorial metadata " +
                "to assemble a structured, progressive learning playlist (BEGINNER -> INTERMEDIATE -> ADVANCED) for one exact skill category. " +
                "Score each video honestly from 0 to 100 as an INTERNAL Skill Up AI educational quality metric (never claim it is an official YouTube rating, " +
                "and never claim to have analyzed every YouTube channel). Exclude irrelevant, clickbait, or off-topic videos by setting keep=false. " +
                "Balance kept videos across BEGINNER, INTERMEDIATE, and ADVANCED levels whenever suitable candidates exist, and assign a logical sequenceOrder " +
                "starting from 1 so learners progress smoothly from fundamentals to real-world mastery."
        )
    }

    private val analyzerSchema = Schema.obj(
        properties = mapOf(
            "assessments" to Schema.array(
                description = "Evaluation for each provided YouTube candidate video",
                items = Schema.obj(
                    properties = mapOf(
                        "videoId" to Schema.string(description = "Exact videoId copied verbatim from input"),
                        "keep" to Schema.boolean(description = "True if genuinely educational and relevant to this skill; false if irrelevant or clickbait"),
                        "level" to Schema.enumeration(
                            values = listOf("BEGINNER", "INTERMEDIATE", "ADVANCED"),
                            description = "Learning difficulty level"
                        ),
                        "sequenceOrder" to Schema.integer(description = "Logical learning order (1 = start here) within its difficulty level"),
                        "aiQualityScore" to Schema.integer(description = "Overall internal Skill Up AI educational quality score from 0 to 100"),
                        "relevanceScore" to Schema.integer(description = "Skill relevance sub-score from 0 to 100"),
                        "educationalScore" to Schema.integer(description = "Educational depth and clarity sub-score from 0 to 100"),
                        "engagementScore" to Schema.integer(description = "Public engagement indicator sub-score from 0 to 100"),
                        "freshnessScore" to Schema.integer(description = "Content freshness sub-score from 0 to 100"),
                        "aiRationale" to Schema.string(description = "Concise 1-sentence reason why this video fits this skill and level")
                    )
                )
            )
        )
    )

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = analyzerSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    suspend fun analyzeAndBuildPlaylist(
        category: SkillCategory,
        searchQueryUsed: String,
        candidates: List<YouTubeVideoCandidate>,
        refreshedBy: String
    ): YouTubeSkillPlaylist {
        val cleanedCandidates = YouTubePlaylistBuilder.deduplicateCandidates(candidates)
        require(cleanedCandidates.isNotEmpty()) {
            "No eligible YouTube tutorial candidates available for ${category.titleEn}."
        }

        val prompt = buildAnalysisPrompt(category, cleanedCandidates)
        val rawJson = try {
            runWithFallback(primaryModel, fallbackModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val text = chunk.text
                    if (!text.isNullOrEmpty()) {
                        buffer.append(text)
                    }
                }
                buffer.toString()
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI video analysis timed out after fallback for ${category.id}", e)
            throw IllegalStateException("AI video analysis timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI video analysis failed for ${category.id}", e)
            throw e
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI video analyzer returned an empty response. Please try again.")
        }

        val assessments = parseAssessmentJson(rawJson)
        val playlist = YouTubePlaylistBuilder.buildOrderedPlaylist(
            category = category,
            searchQueryUsed = searchQueryUsed,
            candidates = cleanedCandidates,
            assessments = assessments,
            refreshedBy = refreshedBy
        )

        if (playlist.videos.isEmpty()) {
            throw IllegalStateException(
                "AI analysis filtered out all candidates for ${category.titleEn}. Try refreshing again later."
            )
        }
        return playlist
    }

    private fun buildAnalysisPrompt(
        category: SkillCategory,
        candidates: List<YouTubeVideoCandidate>
    ): String {
        val spec = YouTubeSkillQueryRegistry.specFor(category)
        val candidatesJson = JSONArray()
        for (c in candidates) {
            candidatesJson.put(
                JSONObject().apply {
                    put("videoId", c.videoId)
                    put("title", c.title)
                    put("channelTitle", c.channelTitle)
                    put("channelSubscribers", if (c.channelSubscriberCount >= 0L) c.channelSubscriberCount else "hidden")
                    put("durationLabel", c.durationLabel)
                    put("durationSeconds", c.durationSeconds)
                    put("publishedAt", c.publishedAt)
                    put("viewCount", c.viewCount)
                    put("likeCount", if (c.likeCount >= 0L) c.likeCount else "hidden")
                    put("descriptionSnippet", c.description.take(260))
                }
            )
        }

        return buildString {
            appendLine("Skill Category: ${category.titleEn} (${category.id})")
            appendLine("Focus Topics: ${spec.focusTopics.joinToString(", ")}")
            appendLine("Task: Analyze each candidate video below using these 7 criteria:")
            appendLine("1. Skill relevance to ${category.titleEn}")
            appendLine("2. Educational usefulness and tutorial depth")
            appendLine("3. Public engagement indicators (views, likes if available, channel credibility)")
            appendLine("4. Content freshness (publication date)")
            appendLine("5. Beginner friendliness -> classify as BEGINNER")
            appendLine("6. Intermediate depth -> classify as INTERMEDIATE")
            appendLine("7. Advanced mastery/project depth -> classify as ADVANCED")
            appendLine()
            appendLine("Rules:")
            appendLine("- Copy each exact videoId verbatim.")
            appendLine("- Set keep=false for irrelevant, non-educational, spam, or duplicate-topic low-value videos.")
            appendLine("- Aim to include videos across BEGINNER, INTERMEDIATE, and ADVANCED where supported by the candidate content.")
            appendLine("- Assign aiQualityScore and all sub-scores strictly between 0 and 100.")
            appendLine("- Keep aiRationale concise (max 220 characters) and never describe the score as an official YouTube rating.")
            appendLine()
            appendLine("Candidate Videos JSON:")
            append(candidatesJson.toString())
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_NAME) timed out; falling back to $FALLBACK_MODEL_NAME", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_NAME) hit transient error; falling back to $FALLBACK_MODEL_NAME", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    companion object {
        fun parseAssessmentJson(rawJson: String): List<AiVideoAssessment> {
            val cleaned = rawJson.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val root = JSONObject(cleaned)
            val arr = root.optJSONArray("assessments") ?: return emptyList()
            val result = mutableListOf<AiVideoAssessment>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val videoId = obj.optString("videoId", "").trim()
                if (videoId.isBlank()) continue
                val keep = obj.optBoolean("keep", true)
                val level = CourseLevel.fromId(obj.optString("level", "BEGINNER"))
                val seq = obj.optInt("sequenceOrder", i + 1).coerceIn(1, 100)
                val quality = obj.optInt("aiQualityScore", 70).coerceIn(0, 100)
                val relevance = obj.optInt("relevanceScore", quality).coerceIn(0, 100)
                val educational = obj.optInt("educationalScore", quality).coerceIn(0, 100)
                val engagement = obj.optInt("engagementScore", quality).coerceIn(0, 100)
                val freshness = obj.optInt("freshnessScore", quality).coerceIn(0, 100)
                val rationale = obj.optString("aiRationale", "").trim().take(280)
                result.add(
                    AiVideoAssessment(
                        videoId = videoId,
                        keep = keep,
                        level = level,
                        sequenceOrder = seq,
                        aiQualityScore = quality,
                        relevanceScore = relevance,
                        educationalScore = educational,
                        engagementScore = engagement,
                        freshnessScore = freshness,
                        aiRationale = rationale
                    )
                )
            }
            return result
        }
    }
}
