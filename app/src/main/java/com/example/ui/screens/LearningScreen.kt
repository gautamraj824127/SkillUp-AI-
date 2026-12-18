package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.Course
import com.example.model.Enrollment
import com.example.model.Lesson
import com.example.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SkillUpTopHeader
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalIndigo

/**
 * Page 6: Learning Dashboard (Interactive Lesson Reader, Study Materials & Quiz Runner)
 */
@Composable
fun LearningScreen(
    course: Course?,
    initialLessonIndex: Int,
    lessonsState: UiState<List<Lesson>>,
    enrollment: Enrollment?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onCompleteLesson: (lessonId: String, totalLessons: Int, quizScorePercent: Int?) -> Unit,
    onAskAiInSimpleHindi: (String) -> Unit,
    onOpenCertificates: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var activeIndex by remember(course?.id, initialLessonIndex) {
        mutableIntStateOf(initialLessonIndex.coerceAtLeast(0))
    }

    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }
    var quizSubmitted by remember { mutableStateOf(false) }
    var lastQuizScore by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(activeIndex) {
        selectedAnswers.clear()
        quizSubmitted = false
        lastQuizScore = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SkillUpTopHeader(
            title = course?.title(lang) ?: tr("Learning Studio", "लर्निंग डैशबोर्ड"),
            subtitle = "${tr("Progress", "प्रगति")}: ${enrollment?.progressPercent ?: 0}%",
            onBack = onBack,
            onToggleLanguage = onToggleLanguage
        )

        if (course == null) {
            EmptyStateCard(
                icon = Icons.Filled.MenuBook,
                title = tr("Course not selected", "कोर्स नहीं चुना गया"),
                subtitle = tr("Choose a course from Explore or Dashboard to start learning.", "सीखना शुरू करने के लिए कोई कोर्स चुनें।"),
                actionLabel = tr("Back", "वापस"),
                onAction = onBack,
                modifier = Modifier.padding(16.dp)
            )
            return
        }

        LinearProgressIndicator(
            progress = { (enrollment?.progressPercent ?: 0L).coerceIn(0L, 100L) / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(7.dp)
                .clip(RoundedCornerShape(50)),
            color = if (enrollment?.status == "completed") EmeraldSuccess else RoyalIndigo,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(10.dp))

        when (lessonsState) {
            is UiState.Loading -> LoadingStateBox(tr("Loading lessons...", "लेसन लोड हो रहे हैं..."))
            is UiState.Error -> ErrorStateBanner(lessonsState.message, modifier = Modifier.padding(16.dp))
            is UiState.Success -> {
                val lessons = lessonsState.data
                if (lessons.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.MenuBook,
                        title = tr("No lessons available yet", "अभी कोई लेसन उपलब्ध नहीं है"),
                        subtitle = tr("Check back soon or add lessons from the Admin Dashboard.", "एडमिन डैशबोर्ड से लेसन जोड़े जा सकते हैं।"),
                        modifier = Modifier.padding(16.dp)
                    )
                    return
                }

                val safeIdx = activeIndex.coerceIn(0, lessons.lastIndex)
                val currentLesson = lessons[safeIdx]
                val isLessonDone = enrollment?.completedLessonIds?.contains(currentLesson.id) == true

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(lessons) { idx, lesson ->
                        val done = enrollment?.completedLessonIds?.contains(lesson.id) == true
                        FilterChip(
                            selected = idx == safeIdx,
                            onClick = { activeIndex = idx },
                            leadingIcon = if (done) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = { Text("${tr("Lesson", "लेसन")} ${idx + 1}") },
                            modifier = Modifier.testTag("lesson_tab_${idx + 1}")
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Lesson Content Card
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "${tr("Lesson", "लेसन")} ${safeIdx + 1}/${lessons.size} • ${currentLesson.durationMinutes} min",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (isLessonDone) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = EmeraldContainer
                                        ) {
                                            Text(
                                                text = tr("Completed", "पूर्ण"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldSuccess,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = currentLesson.title(lang),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = currentLesson.content(lang),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Spacer(Modifier.height(16.dp))

                                OutlinedButton(
                                    onClick = {
                                        onAskAiInSimpleHindi(
                                            "Explain '${currentLesson.titleEn}' from the course '${course.titleEn}' in very simple Hindi with easy Indian examples."
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("lesson_explain_hindi_ai_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = ElectricViolet,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(tr("Explain in Simple Hindi with AI Tutor", "AI ट्यूटर से सरल हिंदी में समझें"))
                                }
                            }
                        }
                    }

                    // Learning Materials Section
                    if (currentLesson.materials.isNotEmpty()) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = tr("Study Materials & Guides", "स्टडी मटीरियल और गाइड"),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    currentLesson.materials.forEach { mat ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(MaterialTheme.shapes.small)
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable {
                                                    val trimmedUrl = mat.url.trim()
                                                    val isWeb = trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://")
                                                    val isContent = trimmedUrl.startsWith("content://")
                                                    if (isWeb || isContent) {
                                                        val opened = runCatching {
                                                            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmedUrl)).apply {
                                                                if (isContent) addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                            }
                                                            context.startActivity(viewIntent)
                                                        }.isSuccess
                                                        if (!opened) {
                                                            Toast.makeText(
                                                                context,
                                                                "Unable to open this study resource on this device.",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    } else {
                                                        Toast.makeText(
                                                            context,
                                                            "Resource link is unavailable.",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Description,
                                                contentDescription = null,
                                                tint = RoyalIndigo
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(mat.title, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "${mat.type} • ${mat.url}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = tr("Open resource", "खोलें"),
                                                tint = RoyalIndigo,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Interactive Lesson Quiz Section
                    if (currentLesson.quizQuestions.isNotEmpty()) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Quiz, null, tint = ElectricViolet)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = tr("Quick Practice Quiz", "प्रैक्टिस क्विज़"),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }

                                    currentLesson.quizQuestions.forEachIndexed { qIdx, q ->
                                        val picked = selectedAnswers[qIdx]
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Q${qIdx + 1}. ${q.question}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            q.options.forEachIndexed { optIdx, optText ->
                                                val isSelected = picked == optIdx
                                                val isCorrect = optIdx.toLong() == q.correctIndex
                                                val borderColor = when {
                                                    quizSubmitted && isCorrect -> EmeraldSuccess
                                                    quizSubmitted && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                                                    isSelected -> RoyalIndigo
                                                    else -> MaterialTheme.colorScheme.outline
                                                }
                                                val bgColor = when {
                                                    quizSubmitted && isCorrect -> EmeraldContainer
                                                    quizSubmitted && isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                                Surface(
                                                    onClick = { if (!quizSubmitted) selectedAnswers[qIdx] = optIdx },
                                                    shape = MaterialTheme.shapes.small,
                                                    color = bgColor,
                                                    border = BorderStroke(1.dp, borderColor),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("quiz_q${qIdx}_opt${optIdx}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(12.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                            contentDescription = null,
                                                            tint = borderColor,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(Modifier.width(10.dp))
                                                        Text(optText, style = MaterialTheme.typography.bodyMedium)
                                                    }
                                                }
                                            }
                                            if (quizSubmitted && q.explanation.isNotBlank()) {
                                                Text(
                                                    text = "${tr("Tip", "व्याख्या")}: ${q.explanation}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = EmeraldSuccess
                                                )
                                            }
                                        }
                                    }

                                    if (quizSubmitted && lastQuizScore != null) {
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = EmeraldContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "${tr("Quiz Score", "क्विज़ स्कोर")}: $lastQuizScore%",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = EmeraldSuccess,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            val total = currentLesson.quizQuestions.size.coerceAtLeast(1)
                                            val correct = currentLesson.quizQuestions.indices.count { i ->
                                                selectedAnswers[i]?.toLong() == currentLesson.quizQuestions[i].correctIndex
                                            }
                                            val pct = (correct * 100) / total
                                            lastQuizScore = pct
                                            quizSubmitted = true
                                            onCompleteLesson(currentLesson.id, lessons.size, pct)
                                        },
                                        enabled = !isBusy && selectedAnswers.size == currentLesson.quizQuestions.size && !quizSubmitted,
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("submit_lesson_quiz_btn")
                                    ) {
                                        Text(tr("Submit Quiz & Save Progress", "क्विज़ सबमिट करें और प्रोग्रेस सेव करें"))
                                    }
                                }
                            }
                        }
                    }

                    // Mark Lesson Complete / Next Lesson Controls
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onCompleteLesson(currentLesson.id, lessons.size, lastQuizScore)
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("mark_lesson_complete_btn")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isLessonDone) {
                                            tr("Completed", "पूर्ण हुआ")
                                        } else {
                                            tr("Mark Complete", "पूर्ण मार्क करें")
                                        }
                                    )
                                }
                            }
                            if (safeIdx < lessons.lastIndex) {
                                OutlinedButton(
                                    onClick = { activeIndex = safeIdx + 1 },
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("next_lesson_btn")
                                ) {
                                    Text(tr("Next", "अगला"))
                                }
                            } else if (enrollment?.status == "completed") {
                                OutlinedButton(
                                    onClick = onOpenCertificates,
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("view_earned_cert_btn")
                                ) {
                                    Icon(Icons.Filled.WorkspacePremium, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr("Certificate", "सर्टिफिकेट"))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
