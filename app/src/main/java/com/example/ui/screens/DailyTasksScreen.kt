package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.DailyTask
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SkillUpTopHeader
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalIndigo

/**
 * Page 7: Daily Practice Tasks
 */
@Composable
fun DailyTasksScreen(
    profile: UserProfile?,
    dailyTasksState: UiState<List<DailyTask>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTask: (DailyTask) -> Unit,
    onAddTask: (titleEn: String, titleHi: String, category: SkillCategory, xpReward: Int) -> Unit,
    onDeleteTask: (String) -> Unit,
    onGenerateAiDailyPlan: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = RoyalIndigo,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_daily_task_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = tr("Add practice task", "नया टास्क जोड़ें"))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SkillUpTopHeader(
                    title = tr("Daily Practice Tasks", "दैनिक प्रैक्टिस टास्क"),
                    subtitle = tr("Build unstoppable daily learning habits", "रोज़ाना अभ्यास से स्किल पक्की करें"),
                    onBack = onBack,
                    onToggleLanguage = onToggleLanguage
                )
                if (isBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = RoyalIndigo
                    )
                }
            }

            // Streak & Progress Banner
            item {
                val tasks = (dailyTasksState as? UiState.Success)?.data ?: emptyList()
                val doneCount = tasks.count { it.completed }
                val totalCount = tasks.size.coerceAtLeast(1)
                val progress = doneCount.toFloat() / totalCount.toFloat()

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = AmberHighlight,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "${profile?.streakDays ?: 1} ${tr("Day Learning Streak", "दिन की स्ट्रीक")}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "$doneCount / ${tasks.size} ${tr("tasks completed today", "टास्क आज पूरे हुए")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineSmall,
                                color = EmeraldSuccess
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = EmeraldSuccess,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = onGenerateAiDailyPlan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("daily_tasks_ai_plan_btn")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, null, tint = ElectricViolet, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Generate Personalized Daily Plan with AI", "AI से आज का पर्सनल स्टडी प्लान बनाएं"))
                        }
                    }
                }
            }

            when (dailyTasksState) {
                is UiState.Loading -> item { LoadingStateBox(tr("Loading daily tasks...", "टास्क लोड हो रहे हैं...")) }
                is UiState.Error -> item {
                    ErrorStateBanner(dailyTasksState.message, modifier = Modifier.padding(horizontal = 16.dp))
                }
                is UiState.Success -> {
                    val tasks = dailyTasksState.data
                    if (tasks.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.TaskAlt,
                                title = tr("No practice tasks yet", "अभी कोई दैनिक टास्क नहीं है"),
                                subtitle = tr("Tap + to add a custom daily skill task.", "नया दैनिक टास्क जोड़ने के लिए + बटन दबाएं।"),
                                actionLabel = tr("Add Task", "टास्क जोड़ें"),
                                onAction = { showAddDialog = true },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(tasks, key = { it.id }) { task ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clickable { onToggleTask(task) }
                                    .testTag("daily_task_item_${task.id}"),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    1.dp,
                                    if (task.completed) EmeraldSuccess.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (task.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = tr("Complete task", "टास्क पूरा करें"),
                                        tint = if (task.completed) EmeraldSuccess else RoyalIndigo,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title(lang),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${SkillCategory.fromId(task.category).label(lang)} • +${task.xpReward} XP",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ElectricViolet
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteTask(task.id) },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("delete_task_${task.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = tr("Delete task", "टास्क हटाएं"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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

    if (showAddDialog) {
        var titleEn by remember { mutableStateOf("") }
        var titleHi by remember { mutableStateOf("") }
        var selectedCategory by remember { mutableStateOf(SkillCategory.AI_TOOLS_PROMPTING) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(tr("New Daily Practice Task", "नया दैनिक अभ्यास टास्क")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it; error = null },
                        label = { Text(tr("Task Title (English)", "टास्क नाम (अंग्रेजी)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_task_title_en")
                    )
                    OutlinedTextField(
                        value = titleHi,
                        onValueChange = { titleHi = it },
                        label = { Text(tr("Task Title (Hindi - Optional)", "टास्क नाम (हिंदी - वैकल्पिक)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(tr("Category", "कैटेगरी"), style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SkillCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label(lang)) }
                            )
                        }
                    }
                    if (error != null) {
                        Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titleEn.trim().length < 2) {
                            error = "Please enter at least 2 characters."
                        } else {
                            onAddTask(titleEn.trim(), titleHi.trim(), selectedCategory, 25)
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                    modifier = Modifier.testTag("confirm_add_task_btn")
                ) {
                    Text(tr("Add Task", "जोड़ें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(tr("Cancel", "रद्द करें"))
                }
            }
        )
    }
}
