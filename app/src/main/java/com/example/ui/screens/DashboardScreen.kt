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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.Certificate
import com.example.model.Course
import com.example.model.DailyTask
import com.example.model.Enrollment
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.YouTubeSkillPlaylist
import com.example.model.YouTubeSkillProgress
import com.example.ui.components.DashboardYouTubeLearningSection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SkillUpTopHeader
import com.example.ui.components.StatTileCard
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalIndigo

/**
 * Page 3: Student Dashboard
 */
@Composable
fun DashboardScreen(
    profile: UserProfile?,
    isSyncingProfile: Boolean,
    profileSyncError: String?,
    onRetrySync: () -> Unit,
    courses: List<Course>,
    enrollmentsState: UiState<List<Enrollment>>,
    dailyTasksState: UiState<List<DailyTask>>,
    certificates: List<Certificate>,
    onToggleLanguage: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenLearning: (String) -> Unit,
    onOpenCourse: (String) -> Unit,
    onToggleDailyTask: (DailyTask) -> Unit,
    onOpenDailyTasks: () -> Unit,
    onOpenCertificates: () -> Unit,
    onOpenAiDailyPlan: () -> Unit,
    youTubePlaylistsState: UiState<Map<SkillCategory, YouTubeSkillPlaylist>> = UiState.Success(emptyMap()),
    youTubeProgressMap: Map<SkillCategory, YouTubeSkillProgress> = emptyMap(),
    onOpenYouTubeHub: (SkillCategory?) -> Unit = {},
    onWatchYouTubeVideo: (SkillCategory, String) -> Unit = { _, _ -> }
) {
    val lang = LocalAppLanguage.current
    val favoriteIds = profile?.favoriteCourseIds ?: emptyList()
    val favoriteCourses = courses.filter { favoriteIds.contains(it.id) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SkillUpTopHeader(
                title = tr("Student Dashboard", "स्टूडेंट डैशबोर्ड"),
                subtitle = profile?.careerGoal?.ifBlank { tr("Track your daily skill growth", "अपनी रोज़ की प्रगति देखें") },
                onToggleLanguage = onToggleLanguage
            )
            if (isSyncingProfile) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = RoyalIndigo
                )
            }
        }

        if (profileSyncError != null) {
            item {
                ErrorStateBanner(
                    message = profileSyncError,
                    actionLabel = tr("Retry Sync", "दोबारा सिंक"),
                    onAction = onRetrySync,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // 4 KPI Stats (2x2 Grid)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTileCard(
                        label = tr("Total XP", "कुल XP"),
                        value = "${profile?.xp ?: 0}",
                        icon = Icons.Filled.Bolt,
                        accentColor = RoyalIndigo,
                        modifier = Modifier.weight(1f)
                    )
                    StatTileCard(
                        label = tr("Day Streak", "लगातार दिन"),
                        value = "${profile?.streakDays ?: 1}d",
                        icon = Icons.Filled.LocalFireDepartment,
                        accentColor = AmberHighlight,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val activeCount = (enrollmentsState as? UiState.Success)?.data?.size ?: 0
                    StatTileCard(
                        label = tr("Enrolled Courses", "एनरोल कोर्स"),
                        value = "$activeCount",
                        icon = Icons.Filled.MenuBook,
                        accentColor = ElectricViolet,
                        modifier = Modifier.weight(1f)
                    )
                    StatTileCard(
                        label = tr("Certificates", "सर्टिफिकेट"),
                        value = "${certificates.count { it.status == "issued" }}",
                        icon = Icons.Filled.WorkspacePremium,
                        accentColor = EmeraldSuccess,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenCertificates)
                    )
                }
            }
        }

        // Futuristic Obsidian-Black & Neon-Blue YouTube AI Learning Section (All 7 Existing Skills)
        item {
            DashboardYouTubeLearningSection(
                playlistsState = youTubePlaylistsState,
                progressMap = youTubeProgressMap,
                onOpenYouTubeHub = onOpenYouTubeHub,
                onWatchVideo = onWatchYouTubeVideo,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Enrolled Courses Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Continue Learning", "सीखना जारी रखें"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = onOpenExplore) {
                    Text(tr("Add Course", "कोर्स जोड़ें"))
                }
            }
        }

        when (enrollmentsState) {
            is UiState.Loading -> item { LoadingStateBox(tr("Loading enrolled courses...", "कोर्स लोड हो रहे हैं...")) }
            is UiState.Error -> item {
                ErrorStateBanner(
                    message = enrollmentsState.message,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            is UiState.Success -> {
                val list = enrollmentsState.data
                if (list.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.MenuBook,
                            title = tr("No enrolled courses yet", "अभी कोई कोर्स एनरोल नहीं है"),
                            subtitle = tr(
                                "Pick a skill track from our 7 career categories to begin tracking progress.",
                                "प्रोग्रेस ट्रैक करने के लिए 7 कैटेगरी में से अपना पहला कोर्स चुनें।"
                            ),
                            actionLabel = tr("Explore Courses", "कोर्स देखें"),
                            onAction = onOpenExplore,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(list, key = { it.courseId }) { enrollment ->
                        val matchedCourse = courses.firstOrNull { it.id == enrollment.courseId }
                        val title = matchedCourse?.title(lang) ?: enrollment.courseTitle
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { onOpenLearning(enrollment.courseId) }
                                .testTag("dashboard_enrollment_${enrollment.courseId}"),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${enrollment.progressPercent}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (enrollment.status == "completed") EmeraldSuccess else RoyalIndigo
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { enrollment.progressPercent.coerceIn(0L, 100L) / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = if (enrollment.status == "completed") EmeraldSuccess else RoyalIndigo,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${enrollment.completedLessonIds.size} ${tr("lessons done", "लेसन पूरे")} • ${tr("Best Quiz", "क्विज़")}: ${enrollment.quizBestScore}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { onOpenLearning(enrollment.courseId) },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("resume_course_${enrollment.courseId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr("Resume", "जारी रखें"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Practice Tasks Preview
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Today's Practice Tasks", "आज के प्रैक्टिस टास्क"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = onOpenDailyTasks) {
                    Text(tr("Open All", "सभी देखें"))
                }
            }
        }

        when (dailyTasksState) {
            is UiState.Loading -> item { LoadingStateBox(tr("Loading daily tasks...", "टास्क लोड हो रहे हैं...")) }
            is UiState.Error -> item {
                ErrorStateBanner(dailyTasksState.message, modifier = Modifier.padding(horizontal = 16.dp))
            }
            is UiState.Success -> {
                items(dailyTasksState.data.take(3), key = { it.id }) { task ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { onToggleDailyTask(task) }
                            .testTag("dashboard_task_${task.id}"),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (task.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = tr("Toggle task", "टास्क बदलें"),
                                tint = if (task.completed) EmeraldSuccess else MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = task.title(lang),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "+${task.xpReward} XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricViolet
                            )
                        }
                    }
                }
            }
        }

        // Saved Favorites Section
        if (favoriteCourses.isNotEmpty()) {
            item {
                Text(
                    text = tr("Saved Favorite Courses", "पसंदीदा कोर्स"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(favoriteCourses.take(3), key = { "fav_${it.id}" }) { fav ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenCourse(fav.id) },
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFE11D48),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = fav.title(lang),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${fav.categoryEnum().label(lang)} • ${fav.durationLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Quick AI Tutor Prompt Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenAiDailyPlan)
                    .testTag("dashboard_daily_plan_cta"),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Need a Daily Study Plan?", "क्या आज का स्टडी प्लान चाहिए?"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = tr("Open AI Learning Assistant to generate custom study plans & quizzes.", "कस्टम प्लान और क्विज़ के लिए AI असिस्टेंट खोलें।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}
