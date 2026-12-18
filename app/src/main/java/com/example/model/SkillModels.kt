package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.example.i18n.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SkillCategory(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val thumbnailKey: String
) {
    DIGITAL_MARKETING(
        id = "DIGITAL_MARKETING",
        titleEn = "Digital Marketing",
        titleHi = "डिजिटल मार्केटिंग",
        thumbnailKey = "digital_ai"
    ),
    GRAPHIC_DESIGNING(
        id = "GRAPHIC_DESIGNING",
        titleEn = "Graphic Designing",
        titleHi = "ग्राफिक डिजाइनिंग",
        thumbnailKey = "creative_career"
    ),
    COMMUNICATION_SKILLS(
        id = "COMMUNICATION_SKILLS",
        titleEn = "Communication Skills",
        titleHi = "कम्युनिकेशन स्किल्स",
        thumbnailKey = "creative_career"
    ),
    AI_TOOLS_PROMPTING(
        id = "AI_TOOLS_PROMPTING",
        titleEn = "AI Tools & Prompting",
        titleHi = "AI टूल्स और प्रॉम्प्टिंग",
        thumbnailKey = "digital_ai"
    ),
    FREELANCING(
        id = "FREELANCING",
        titleEn = "Freelancing",
        titleHi = "फ्रीलांसिंग",
        thumbnailKey = "creative_career"
    ),
    COMPUTER_SKILLS(
        id = "COMPUTER_SKILLS",
        titleEn = "Computer Skills",
        titleHi = "कंप्यूटर स्किल्स",
        thumbnailKey = "digital_ai"
    ),
    ENTREPRENEURSHIP(
        id = "ENTREPRENEURSHIP",
        titleEn = "Entrepreneurship",
        titleHi = "एंटरप्रेन्योरशिप",
        thumbnailKey = "creative_career"
    );

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HINDI) titleHi else titleEn

    companion object {
        fun fromId(raw: String?): SkillCategory =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: DIGITAL_MARKETING
    }
}

enum class CourseLevel(val id: String, val labelEn: String, val labelHi: String) {
    BEGINNER("BEGINNER", "Beginner", "शुरुआती"),
    INTERMEDIATE("INTERMEDIATE", "Intermediate", "मध्यम"),
    ADVANCED("ADVANCED", "Advanced", "उन्नत");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HINDI) labelHi else labelEn

    companion object {
        fun fromId(raw: String?): CourseLevel =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: BEGINNER
    }
}

@DrawableRes
fun bannerDrawableForKey(thumbnailKey: String): Int {
    return when (thumbnailKey) {
        "creative_career" -> R.drawable.img_cat_creative_career_1796211205330
        else -> R.drawable.img_cat_digital_ai_1796211202966
    }
}

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleHi: String = "",
    val category: String = SkillCategory.DIGITAL_MARKETING.id,
    val descriptionEn: String = "",
    val descriptionHi: String = "",
    val level: String = CourseLevel.BEGINNER.id,
    val instructor: String = "",
    val durationLabel: String = "",
    val thumbnailKey: String = "digital_ai",
    val rating: Double = 4.7,
    val lessonCount: Long = 0L,
    val published: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun title(lang: AppLanguage): String =
        if (lang == AppLanguage.HINDI && titleHi.isNotBlank()) titleHi else titleEn

    fun description(lang: AppLanguage): String =
        if (lang == AppLanguage.HINDI && descriptionHi.isNotBlank()) descriptionHi else descriptionEn

    fun categoryEnum(): SkillCategory = SkillCategory.fromId(category)
    fun levelEnum(): CourseLevel = CourseLevel.fromId(level)
}

@Keep
@IgnoreExtraProperties
data class LessonMaterial(
    val title: String = "",
    val type: String = "GUIDE",
    val url: String = ""
)

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val explanation: String = ""
)

@Keep
@IgnoreExtraProperties
data class Lesson(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val orderIndex: Long = 0L,
    val titleEn: String = "",
    val titleHi: String = "",
    val contentEn: String = "",
    val contentHi: String = "",
    val durationMinutes: Long = 10L,
    val materials: List<LessonMaterial> = emptyList(),
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun title(lang: AppLanguage): String =
        if (lang == AppLanguage.HINDI && titleHi.isNotBlank()) titleHi else titleEn

    fun content(lang: AppLanguage): String =
        if (lang == AppLanguage.HINDI && contentHi.isNotBlank()) contentHi else contentEn
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val careerGoal: String = "",
    val language: String = "en",
    val xp: Long = 0L,
    val streakDays: Long = 1L,
    val favoriteCourseIds: List<String> = emptyList(),
    val enrolledCoursesCount: Long = 0L,
    val completedCoursesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Enrollment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val courseCategory: String = SkillCategory.DIGITAL_MARKETING.id,
    val completedLessonIds: List<String> = emptyList(),
    val progressPercent: Long = 0L,
    val quizBestScore: Long = 0L,
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleEn: String = "",
    val titleHi: String = "",
    val category: String = SkillCategory.AI_TOOLS_PROMPTING.id,
    val xpReward: Long = 20L,
    val dateKey: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun title(lang: AppLanguage): String =
        if (lang == AppLanguage.HINDI && titleHi.isNotBlank()) titleHi else titleEn
}

@Keep
@IgnoreExtraProperties
data class Certificate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val scorePercent: Long = 0L,
    val verificationCode: String = "",
    val status: String = "issued",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AiTutorMode(val titleEn: String, val titleHi: String) {
    HINDI_EXPLAINER("Explain in Simple Hindi", "सरल हिंदी में समझें"),
    DAILY_PLAN("Daily Learning Plan", "दैनिक सीखने की योजना"),
    SKILL_QA("Career & Skill Q&A", "स्किल और करियर सवाल"),
    PRACTICE_QUIZ("Create Practice Quiz", "प्रैक्टिस क्विज़ बनाएं");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HINDI) titleHi else titleEn
}

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val streaming: Boolean = false,
    val quiz: AiGeneratedQuiz? = null
)

data class AiGeneratedQuiz(
    val topic: String,
    val questions: List<QuizQuestion>
)
