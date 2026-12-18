package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.Course
import com.example.model.Enrollment
import com.example.model.Lesson
import com.example.model.UiState
import com.example.model.bannerDrawableForKey
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SkillUpTopHeader
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalIndigo
import java.util.Locale

/**
 * Page 5: Course Details
 */
@Composable
fun CourseDetailScreen(
    course: Course?,
    lessonsState: UiState<List<Lesson>>,
    enrollment: Enrollment?,
    isFavorite: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEnrollAndStart: () -> Unit,
    onStartLearning: (Int) -> Unit,
    onAskAiAboutCourse: (String) -> Unit
) {
    val lang = LocalAppLanguage.current

    if (course == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            SkillUpTopHeader(
                title = tr("Course Details", "कोर्स विवरण"),
                onBack = onBack,
                onToggleLanguage = onToggleLanguage
            )
            EmptyStateCard(
                icon = Icons.Filled.MenuBook,
                title = tr("Course not found", "कोर्स नहीं मिला"),
                subtitle = tr("Please go back and select an available course.", "कृपया वापस जाकर कोई उपलब्ध कोर्स चुनें।"),
                actionLabel = tr("Back", "वापस"),
                onAction = onBack,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SkillUpTopHeader(
                title = tr("Course Details", "कोर्स विवरण"),
                subtitle = course.categoryEnum().label(lang),
                onBack = onBack,
                onToggleLanguage = onToggleLanguage,
                trailingAction = {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("course_detail_favorite_btn")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = tr("Save favorite", "पसंदीदा"),
                            tint = if (isFavorite) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.extraLarge,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    Image(
                        painter = painterResource(id = bannerDrawableForKey(course.thumbnailKey)),
                        contentDescription = course.title(lang),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                    )
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = course.categoryEnum().label(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = course.levelEnum().label(lang),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = course.title(lang),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = course.description(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Person, null, tint = RoyalIndigo, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(course.instructor, style = MaterialTheme.typography.labelMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Schedule, null, tint = ElectricViolet, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(course.durationLabel, style = MaterialTheme.typography.labelMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Star, null, tint = AmberHighlight, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(String.format(Locale.US, "%.1f", course.rating), style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        if (enrollment != null) {
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tr("Your Progress", "आपकी प्रगति"),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "${enrollment.progressPercent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (enrollment.status == "completed") EmeraldSuccess else RoyalIndigo
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { enrollment.progressPercent.coerceIn(0L, 100L) / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (enrollment.status == "completed") EmeraldSuccess else RoyalIndigo
                            )
                        }

                        Spacer(Modifier.height(18.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (enrollment == null) onEnrollAndStart() else onStartLearning(0)
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("course_enroll_or_continue_btn")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (enrollment == null) {
                                            tr("Enroll Now", "अभी एनरोल करें")
                                        } else {
                                            tr("Continue Learning", "सीखना जारी रखें")
                                        }
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    onAskAiAboutCourse(
                                        "Explain the course '${course.titleEn}' in simple Hindi and give me a beginner roadmap."
                                    )
                                },
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("course_ask_ai_btn")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Ask AI", "AI से पूछें"))
                            }
                        }
                    }
                }
            }
        }

        // Syllabus & Lessons List
        item {
            Text(
                text = tr("Course Syllabus & Quizzes", "कोर्स सिलेबस और क्विज़"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        when (lessonsState) {
            is UiState.Loading -> item { LoadingStateBox(tr("Loading syllabus...", "सिलेबस लोड हो रहा है...")) }
            is UiState.Error -> item {
                ErrorStateBanner(lessonsState.message, modifier = Modifier.padding(horizontal = 16.dp))
            }
            is UiState.Success -> {
                val lessons = lessonsState.data
                if (lessons.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.MenuBook,
                            title = tr("No lessons published yet", "अभी कोई लेसन नहीं जोड़ा गया"),
                            subtitle = tr("Lessons added in the Admin panel will appear here live.", "एडमिन पैनल से जोड़े गए लेसन यहाँ दिखेंगे।"),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    itemsIndexed(lessons, key = { _, lesson -> lesson.id }) { index, lesson ->
                        val isDone = enrollment?.completedLessonIds?.contains(lesson.id) == true
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable {
                                    if (enrollment == null) onEnrollAndStart() else onStartLearning(index)
                                }
                                .testTag("syllabus_lesson_${lesson.id}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (isDone) EmeraldSuccess.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            if (isDone) EmeraldSuccess else MaterialTheme.colorScheme.primaryContainer,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = tr("Completed", "पूर्ण"),
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lesson.title(lang),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "${lesson.durationMinutes} min",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (lesson.materials.isNotEmpty()) {
                                            Text(
                                                text = "${lesson.materials.size} ${tr("Resources", "सामग्री")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = RoyalIndigo
                                            )
                                        }
                                        if (lesson.quizQuestions.isNotEmpty()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.Quiz,
                                                    contentDescription = null,
                                                    tint = ElectricViolet,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = "${lesson.quizQuestions.size} ${tr("Quiz", "क्विज़")}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ElectricViolet
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
