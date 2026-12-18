package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.AiChatMessage
import com.example.model.AiGeneratedQuiz
import com.example.model.AiTutorMode
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.SkillUpTopHeader
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalIndigo
import com.example.viewmodel.AiTutorUiState

/**
 * Page 8: AI Learning Assistant (Real Streaming Gemini Tutor + Simple Hindi Explainer + Playable JSON Quiz Generator)
 */
@Composable
fun AiTutorScreen(
    uiState: AiTutorUiState,
    prefillRequest: Pair<String, AiTutorMode>?,
    onConsumePrefill: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectMode: (AiTutorMode) -> Unit,
    onSendPrompt: (String, AiTutorMode?) -> Unit,
    onRetryLastPrompt: () -> Unit,
    onClearChat: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(prefillRequest) {
        val req = prefillRequest
        if (req != null && req.first.isNotBlank()) {
            onSendPrompt(req.first, req.second)
            onConsumePrefill()
        }
    }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    val quickSuggestions = remember(uiState.selectedMode, lang) {
        when (uiState.selectedMode) {
            AiTutorMode.HINDI_EXPLAINER -> listOf(
                if (lang == AppLanguage.HINDI) "SEO क्या होता है सरल हिंदी में बताएं" else "Explain SEO in simple Hindi with an example",
                if (lang == AppLanguage.HINDI) "प्रॉम्प्ट इंजीनियरिंग कैसे सीखें?" else "Explain Prompt Engineering in simple Hindi",
                if (lang == AppLanguage.HINDI) "फ्रीलांसिंग क्लाइंट कैसे पाएं?" else "Explain Freelancing proposal writing in simple Hindi"
            )
            AiTutorMode.DAILY_PLAN -> listOf(
                if (lang == AppLanguage.HINDI) "डिजिटल मार्केटिंग के लिए 7 दिन का प्लान" else "7-day beginner plan for Digital Marketing",
                if (lang == AppLanguage.HINDI) "इंटरव्यू तैयारी का रोज़ाना 30 मिनट प्लान" else "Daily 30-min plan for Communication & Interviews"
            )
            AiTutorMode.SKILL_QA -> listOf(
                if (lang == AppLanguage.HINDI) "फ्रेशर के लिए बेस्ट हाई-इनकम स्किल कौन सी है?" else "Best high-income digital skills for beginners in India",
                if (lang == AppLanguage.HINDI) "ग्राफिक डिज़ाइन पोर्टफोलियो कैसे बनाएं?" else "How to build a beginner Graphic Design portfolio?"
            )
            AiTutorMode.PRACTICE_QUIZ -> listOf(
                "Digital Marketing & SEO",
                "AI Prompt Engineering",
                "Excel & Computer Skills",
                "Interview Communication"
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        SkillUpTopHeader(
            title = tr("AI Learning Assistant", "AI लर्निंग असिस्टेंट"),
            subtitle = tr("Powered by Gemini • Hindi & English Tutor", "Gemini AI • हिंदी और अंग्रेजी ट्यूटर"),
            onToggleLanguage = onToggleLanguage,
            trailingAction = {
                if (uiState.messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearChat,
                        modifier = Modifier.testTag("ai_clear_chat_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = tr("Clear chat", "चैट साफ़ करें"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        )

        // 4 AI Feature Mode Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AiTutorMode.entries) { mode ->
                FilterChip(
                    selected = uiState.selectedMode == mode,
                    onClick = { onSelectMode(mode) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (mode == AiTutorMode.PRACTICE_QUIZ) Icons.Filled.Quiz else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(mode.label(lang)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricViolet,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.testTag("ai_mode_${mode.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (uiState.errorMessage != null) {
            ErrorStateBanner(
                message = uiState.errorMessage,
                actionLabel = tr("Retry", "दोबारा"),
                onAction = onRetryLastPrompt,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.messages.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(ElectricViolet, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, null, tint = Color.White)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = tr("Ask Skill Up AI Anything", "Skill Up AI से कुछ भी पूछें"),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = tr(
                                            "Simple Hindi explanations, study plans & instant quizzes",
                                            "सरल हिंदी व्याख्या, दैनिक स्टडी प्लान और लाइव क्विज़"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = tr("Try a prompt:", "यह आज़माएं:"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            quickSuggestions.forEach { suggestion ->
                                SuggestionChip(
                                    onClick = { onSendPrompt(suggestion, null) },
                                    label = { Text(suggestion) },
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                items(uiState.messages, key = { it.id }) { msg ->
                    AiMessageBubble(message = msg)
                }
            }

            val lastMsg = uiState.messages.lastOrNull()
            if (uiState.isLoading && (lastMsg?.streaming != true || lastMsg.text.isBlank())) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = ElectricViolet,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (uiState.selectedMode == AiTutorMode.PRACTICE_QUIZ) {
                                tr("Generating interactive quiz...", "प्रैक्टिस क्विज़ तैयार हो रहा है...")
                            } else {
                                tr("AI Tutor is thinking...", "AI ट्यूटर उत्तर लिख रहा है...")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Input Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            when (uiState.selectedMode) {
                                AiTutorMode.HINDI_EXPLAINER -> tr("Topic to explain in simple Hindi...", "सरल हिंदी में समझने के लिए विषय लिखें...")
                                AiTutorMode.DAILY_PLAN -> tr("Goal for your daily plan...", "दैनिक प्लान के लिए लक्ष्य लिखें...")
                                AiTutorMode.PRACTICE_QUIZ -> tr("Enter topic for a 4-question quiz...", "क्विज़ के लिए विषय लिखें...")
                                AiTutorMode.SKILL_QA -> tr("Ask a career or skill question...", "करियर या स्किल सवाल पूछें...")
                            }
                        )
                    },
                    maxLines = 3,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val toSend = inputText.trim()
                        if (toSend.isNotEmpty()) {
                            inputText = ""
                            onSendPrompt(toSend, null)
                        }
                    },
                    enabled = !uiState.isLoading && inputText.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (inputText.isNotBlank() && !uiState.isLoading) RoyalIndigo else MaterialTheme.colorScheme.surfaceVariant,
                            CircleShape
                        )
                        .testTag("ai_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = tr("Send prompt", "भेजें"),
                        tint = if (inputText.isNotBlank() && !uiState.isLoading) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AiMessageBubble(message: AiChatMessage) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.fromUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.fromUser) 18.dp else 4.dp,
                bottomEnd = if (message.fromUser) 4.dp else 18.dp
            ),
            color = if (message.fromUser) RoyalIndigo else MaterialTheme.colorScheme.surface,
            border = if (message.fromUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(if (message.quiz != null) 1f else 0.92f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!message.fromUser) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = ElectricViolet,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (message.streaming) "Skill Up AI • ..." else "Skill Up AI",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricViolet
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = message.text.ifBlank { "..." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.fromUser) Color.White else MaterialTheme.colorScheme.onSurface
                )

                if (message.quiz != null) {
                    Spacer(Modifier.height(12.dp))
                    InteractiveAiQuizCard(quiz = message.quiz)
                }
            }
        }
    }
}

@Composable
private fun InteractiveAiQuizCard(quiz: AiGeneratedQuiz) {
    val selections = remember(quiz) { mutableStateMapOf<Int, Int>() }
    var submitted by remember(quiz) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        quiz.questions.forEachIndexed { qIdx, q ->
            val picked = selections[qIdx]
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Q${qIdx + 1}. ${q.question}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                q.options.forEachIndexed { optIdx, optText ->
                    val isSelected = picked == optIdx
                    val isCorrect = optIdx.toLong() == q.correctIndex
                    val bg = when {
                        submitted && isCorrect -> EmeraldContainer
                        submitted && isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    }
                    val border = when {
                        submitted && isCorrect -> EmeraldSuccess
                        submitted && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                        isSelected -> RoyalIndigo
                        else -> MaterialTheme.colorScheme.outline
                    }
                    Surface(
                        onClick = { if (!submitted) selections[qIdx] = optIdx },
                        shape = MaterialTheme.shapes.small,
                        color = bg,
                        border = BorderStroke(1.dp, border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = border,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(optText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (submitted && q.explanation.isNotBlank()) {
                    Text(
                        text = q.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldSuccess
                    )
                }
            }
        }

        if (submitted) {
            val correct = quiz.questions.indices.count { i ->
                selections[i]?.toLong() == quiz.questions[i].correctIndex
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = EmeraldContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${tr("Score", "स्कोर")}: $correct / ${quiz.questions.size} (${(correct * 100) / quiz.questions.size.coerceAtLeast(1)}%)",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldSuccess,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            Button(
                onClick = { submitted = true },
                enabled = selections.size == quiz.questions.size,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr("Check Quiz Answers", "क्विज़ के उत्तर जांचें"))
            }
        }
    }
}
