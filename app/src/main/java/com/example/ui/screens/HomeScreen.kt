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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.Course
import com.example.model.Enrollment
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.CourseItemCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SkillUpTopHeader
import com.example.ui.components.categoryIcon
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoDark

/**
 * Page 1: Home Page
 */
@Composable
fun HomeScreen(
    profile: UserProfile?,
    isSyncingProfile: Boolean,
    profileSyncError: String?,
    onRetrySync: () -> Unit,
    coursesState: UiState<List<Course>>,
    enrollments: List<Enrollment>,
    onToggleLanguage: () -> Unit,
    onOpenExplore: (SkillCategory?) -> Unit,
    onOpenCourse: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenDailyTasks: () -> Unit,
    onOpenAiTutor: (String?) -> Unit,
    onOpenCertificates: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val firstName = profile?.displayName?.substringBefore(" ")?.ifBlank { "Learner" } ?: "Learner"
    val favoriteIds = profile?.favoriteCourseIds ?: emptyList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SkillUpTopHeader(
                title = "Skill Up AI",
                subtitle = "${tr("Namaste", "नमस्ते")}, $firstName",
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

        // Hero Banner Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = RoyalIndigo)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(RoyalIndigoDark, RoyalIndigo, ElectricViolet)
                            )
                        )
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${profile?.streakDays ?: 1} ${tr("Day Streak", "दिन स्ट्रीक")} • ${profile?.xp ?: 0} XP",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = tr(
                                "Upgrade Your Career With Practical Skills",
                                "प्रैक्टिकल स्किल्स से अपना करियर आगे बढ़ाएं"
                            ),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tr(
                                "Learn job-ready skills step by step, practice daily, and get simple Hindi AI guidance anytime.",
                                "जॉब-रेडी स्किल्स आसान स्टेप्स में सीखें, रोज़ अभ्यास करें और AI ट्यूटर से सरल हिंदी में समझें।"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )

                        Spacer(Modifier.height(14.dp))

                        Image(
                            painter = painterResource(id = R.drawable.img_hero_learning_1796211199979),
                            contentDescription = tr("Skill learning banner", "स्किल लर्निंग बैनर"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )

                        Spacer(Modifier.height(14.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onOpenExplore(null) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = RoyalIndigoDark
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_explore_cta")
                            ) {
                                Text(tr("Explore Skills", "स्किल्स देखें"))
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenAiTutor(null) },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_ai_tutor_cta")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(tr("AI Tutor", "AI ट्यूटर"))
                            }
                        }
                    }
                }
            }
        }

        // Quick Workspace Shortcuts (Dashboard, Daily Practice, Certificates)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickShortcutCard(
                    title = tr("Dashboard", "डैशबोर्ड"),
                    subtitle = "${enrollments.size} ${tr("Active", "चालू")}",
                    icon = Icons.Filled.Dashboard,
                    tint = RoyalIndigo,
                    onClick = onOpenDashboard,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_shortcut_dashboard")
                )
                QuickShortcutCard(
                    title = tr("Daily Tasks", "दैनिक टास्क"),
                    subtitle = tr("Earn XP", "XP कमाएं"),
                    icon = Icons.Filled.TaskAlt,
                    tint = ElectricViolet,
                    onClick = onOpenDailyTasks,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_shortcut_daily_tasks")
                )
                QuickShortcutCard(
                    title = tr("Certificates", "सर्टिफिकेट"),
                    subtitle = tr("Progress", "प्रोग्रेस"),
                    icon = Icons.Filled.WorkspacePremium,
                    tint = Color(0xFF059669),
                    onClick = onOpenCertificates,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_shortcut_certificates")
                )
            }
        }

        // 7 Learning Categories Carousel
        item {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("7 Skill Categories", "7 लर्निंग कैटेगरी"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = { onOpenExplore(null) }) {
                        Text(tr("See All", "सभी देखें"))
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(SkillCategory.entries) { category ->
                        Card(
                            modifier = Modifier
                                .width(150.dp)
                                .clickable { onOpenExplore(category) }
                                .testTag("home_cat_${category.id.lowercase()}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(category),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = category.label(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI Hindi Spotlight Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable {
                        onOpenAiTutor(
                            if (lang == com.example.i18n.AppLanguage.HINDI) {
                                "डिजिटल मार्केटिंग और SEO को सरल हिंदी में उदाहरण के साथ समझाएं"
                            } else {
                                "Explain SEO and Prompt Engineering in simple Hindi with easy examples"
                            }
                        )
                    }
                    .testTag("home_ai_hindi_spotlight"),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(ElectricViolet, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Stuck on a hard topic? Ask AI in Simple Hindi", "कठिन विषय सरल हिंदी में समझें"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tr(
                                "Get instant explanations, daily study plans, and playable practice quizzes.",
                                "तुरंत सरल हिंदी व्याख्या, दैनिक योजना और प्रैक्टिस क्विज़ पाएं।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = ElectricViolet
                    )
                }
            }
        }

        // Featured Courses Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Featured Career Courses", "प्रमुख करियर कोर्स"),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = { onOpenExplore(null) }) {
                    Text(tr("Browse All", "सभी कोर्स"))
                }
            }
        }

        when (coursesState) {
            is UiState.Loading -> {
                item { LoadingStateBox(tr("Loading courses...", "कोर्स लोड हो रहे हैं...")) }
            }
            is UiState.Error -> {
                item {
                    ErrorStateBanner(
                        message = coursesState.message,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
            is UiState.Success -> {
                val featured = coursesState.data.take(4)
                if (featured.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.AutoAwesome,
                            title = tr("Courses are being prepared", "कोर्स तैयार हो रहे हैं"),
                            subtitle = tr(
                                "Sign in as Admin to seed or publish courses, or ask the AI Tutor right now!",
                                "कोर्स जोड़ने के लिए एडमिन पैनल खोलें या अभी AI ट्यूटर से सीखें!"
                            ),
                            actionLabel = tr("Ask AI Tutor", "AI ट्यूटर खोलें"),
                            onAction = { onOpenAiTutor(null) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(featured, key = { it.id }) { course ->
                        CourseItemCard(
                            course = course,
                            enrollment = enrollments.firstOrNull { it.courseId == course.id },
                            isFavorite = favoriteIds.contains(course.id),
                            onOpenCourse = { onOpenCourse(course.id) },
                            onToggleFavorite = { onToggleFavorite(course.id) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(tint.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
