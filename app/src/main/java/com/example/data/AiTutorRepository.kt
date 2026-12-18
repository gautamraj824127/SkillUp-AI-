package com.example.data

import android.util.Log
import com.example.i18n.AppLanguage
import com.example.model.AiGeneratedQuiz
import com.example.model.AiTutorMode
import com.example.model.QuizQuestion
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiTutorRepository"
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

class AiTutorRepository {

    private val tutorSystemInstruction = content {
        text(
            "You are Skill Up AI Tutor, an encouraging, practical career and skill mentor for students, beginners, and job seekers in India. " +
                "You specialize in Digital Marketing, Graphic Designing, Communication Skills, AI Tools & Prompt Engineering, Freelancing, Computer Skills, and Entrepreneurship. " +
                "When asked to explain in Hindi or when Hindi mode is selected, write in crystal-clear, everyday simple Hindi (Devanagari) with common technical terms kept easy to understand (e.g., SEO, Resume, Portfolio). " +
                "Keep explanations structured with clear headings, short bullet points, and actionable real-world examples."
        )
    }

    private fun createTutorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = tutorSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTutorModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW or higher (never MINIMAL).
        createTutorModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackTutorModel by lazy {
        createTutorModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "topic" to Schema.string(description = "Clean short title of the practice quiz topic"),
            "questions" to Schema.array(
                description = "Exactly 4 practical multiple-choice questions",
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear question text"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index (0 to 3) of the correct choice"),
                        "explanation" to Schema.string(description = "Short, friendly explanation of why the answer is right")
                    )
                )
            )
        )
    )

    private fun createQuizModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryQuizModel by lazy {
        createQuizModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackQuizModel by lazy {
        createQuizModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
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
            Log.w(TAG, "Primary model ($PRIMARY_MODEL_NAME) timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL_NAME", e)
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

    fun streamTutorResponse(
        userPrompt: String,
        mode: AiTutorMode,
        language: AppLanguage
    ): Flow<String> = flow {
        val langInstruction = if (language == AppLanguage.HINDI || mode == AiTutorMode.HINDI_EXPLAINER) {
            "Respond in very simple, beginner-friendly Hindi (Devanagari script) using everyday examples."
        } else {
            "Respond in clear, beginner-friendly English with practical examples."
        }

        val modePrefix = when (mode) {
            AiTutorMode.HINDI_EXPLAINER ->
                "Explain the following topic step-by-step in simple Hindi (सरल हिंदी) with a real-life Indian example and 3 key takeaways."
            AiTutorMode.DAILY_PLAN ->
                "Create a practical 1-day or 7-day learning plan with exact 20-30 minute actionable tasks, practice exercises, and milestones."
            AiTutorMode.SKILL_QA ->
                "Answer this career or skill question practically with clear steps a student or job seeker can apply today."
            AiTutorMode.PRACTICE_QUIZ ->
                "Provide short practice review notes for this topic."
        }

        val fullPrompt = "$modePrefix\n$langInstruction\n\nStudent Request: $userPrompt"

        try {
            val fullText = runWithFallback(
                primary = primaryTutorModel,
                fallback = fallbackTutorModel
            ) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(fullPrompt).collect { chunk ->
                    val piece = chunk.text
                    if (!piece.isNullOrEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
            if (fullText.isBlank()) {
                throw IllegalStateException("AI Tutor returned an empty response. Please try again.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Tutor streaming timed out after fallback attempt", e)
            throw IllegalStateException("AI response timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Tutor streaming failed", e)
            throw e
        }
    }

    suspend fun generatePracticeQuiz(
        topic: String,
        language: AppLanguage
    ): Result<AiGeneratedQuiz> {
        return try {
            val langNote = if (language == AppLanguage.HINDI) {
                "Write all questions, options, and explanations in simple Hindi (Devanagari)."
            } else {
                "Write all questions, options, and explanations in clear English."
            }
            val prompt = "Create a 4-question practical skill assessment quiz for beginners on the topic: '$topic'. " +
                "Each question must have exactly 4 distinct options and a valid correctIndex (0-3). $langNote"

            val rawJson = runWithFallback(
                primary = primaryQuizModel,
                fallback = fallbackQuizModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text
                    if (!piece.isNullOrEmpty()) {
                        buffer.append(piece)
                    }
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                throw IllegalStateException("Empty quiz JSON returned. Please try again.")
            }
            val root = JSONObject(rawJson)
            val parsedTopic = root.optString("topic", topic).ifBlank { topic }
            val questionsJson = root.getJSONArray("questions")
            val parsedQuestions = mutableListOf<QuizQuestion>()
            for (i in 0 until questionsJson.length()) {
                val obj = questionsJson.getJSONObject(i)
                val optsJson = obj.getJSONArray("options")
                val opts = (0 until optsJson.length()).map { idx -> optsJson.getString(idx) }
                if (opts.size >= 2) {
                    val correctIdx = obj.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex).toLong()
                    parsedQuestions.add(
                        QuizQuestion(
                            question = obj.getString("question"),
                            options = opts,
                            correctIndex = correctIdx,
                            explanation = obj.optString("explanation", "")
                        )
                    )
                }
            }
            if (parsedQuestions.isEmpty()) {
                throw IllegalStateException("Could not parse practice quiz questions.")
            }
            Result.success(AiGeneratedQuiz(topic = parsedTopic, questions = parsedQuestions))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quiz generation timed out after fallback attempt", e)
            Result.failure(IllegalStateException("Quiz generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quiz generation failed", e)
            Result.failure(e)
        }
    }
}
