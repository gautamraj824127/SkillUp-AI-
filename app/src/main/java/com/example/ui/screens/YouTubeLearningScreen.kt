package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.CourseLevel
import com.example.model.CuratedYouTubeVideo
import com.example.model.PlaylistRefreshStage
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.model.YOUTUBE_AI_SCORE_DISCLAIMER_EN
import com.example.model.YOUTUBE_AI_SCORE_DISCLAIMER_HI
import com.example.model.YOUTUBE_SCOPE_NOTE_EN
import com.example.model.YouTubeRefreshStatus
import com.example.model.YouTubeSkillPlaylist
import com.example.model.YouTubeSkillProgress
import com.example.ui.components.AiQualityScoreNeonBadge
import com.example.ui.components.LearningLevelNeonPill
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.YouTubeNeonPalette

/**
 * YouTube AI Learning Hub Screen (Obsidian-Black, Neon-Blue & Glassmorphism)
 * Displays all 7 existing Skill Up AI skill playlists structured into
 * A. Beginner, B. Intermediate, and C. Advanced tracks.
 */
@Composable
fun YouTubeLearningScreen(
    initialCategory: SkillCategory,
    isAdmin: Boolean,
    isBackendProxyConfigured: Boolean,
    playlistsState: UiState<Map<SkillCategory, YouTubeSkillPlaylist>>,
    progressMap: Map<SkillCategory, YouTubeSkillProgress>,
    refreshStatus: YouTubeRefreshStatus,
    errorMessage: String?,
    onClearError: () -> Unit,
    onRetryLoad: () -> Unit,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onRefreshCategory: (SkillCategory) -> Unit,
    onRefreshAllSeven: () -> Unit,
    onWatchVideo: (SkillCategory, String) -> Unit,
    onToggleCompleted: (SkillCategory, String) -> Unit
) {
    val lang = LocalAppLanguage.current
    var selectedCategoryId by rememberSaveable(initialCategory.id) { mutableStateOf(initialCategory.id) }
    var selectedLevelId by rememberSaveable { mutableStateOf("ALL") }

    val selectedCategory = SkillCategory.fromId(selectedCategoryId)
    val selectedLevel = if (selectedLevelId == "ALL") null else CourseLevel.fromId(selectedLevelId)
    val playlists = (playlistsState as? UiState.Success)?.data ?: emptyMap()
    val currentPlaylist = playlists[selectedCategory]
    val currentProgress = progressMap[selectedCategory]
    val completedIds = currentProgress?.completedVideoIds?.toSet() ?: emptySet()

    val filteredVideos = currentPlaylist?.videosForLevel(selectedLevel).orEmpty()
    val totalVideos = currentPlaylist?.videos?.size ?: 0
    val completedCount = currentPlaylist?.videos?.count { completedIds.contains(it.videoId) } ?: 0
    val progressPct = if (totalVideos > 0) ((completedCount * 100) / totalVideos).coerceIn(0, 100) else 0
    val canStudentRefresh = isAdmin || currentPlaylist == null || currentPlaylist.isStale()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A1428),
                        YouTubeNeonPalette.ObsidianBg,
                        Color(0xFF040711)
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Futuristic Glass Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("youtube_hub_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("Back", "वापस"),
                                tint = YouTubeNeonPalette.TextPrimary
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text(
                                text = tr("YouTube AI Learning", "YouTube AI लर्निंग"),
                                style = MaterialTheme.typography.titleLarge,
                                color = YouTubeNeonPalette.TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "AI-Analyzed Skill Video Playlists",
                                    "AI-विश्लेषित स्किल वीडियो प्लेलिस्ट"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = YouTubeNeonPalette.SkyGlow
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = YouTubeNeonPalette.GlassCard,
                        border = BorderStroke(1.dp, YouTubeNeonPalette.GlassBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleLanguage)
                            .testTag("youtube_hub_lang_toggle")
                    ) {
                        Text(
                            text = lang.badgeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = YouTubeNeonPalette.NeonCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Secure Backend Proxy Setup Notice (zero API keys in APK; never fakes videos)
            if (!isBackendProxyConfigured) {
                item {
                    NeonGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("youtube_proxy_setup_notice"),
                        accentColor = YouTubeNeonPalette.NeonAmber
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = null,
                                tint = YouTubeNeonPalette.NeonAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = tr(
                                        "Secure Backend Proxy Required for Live Curation",
                                        "लाइव क्यूरेशन के लिए सुरक्षित बैकएंड प्रॉक्सी आवश्यक है"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = YouTubeNeonPalette.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr(
                                        "Zero YouTube API keys are stored inside this APK. Deploy functions/youtubeProxy with your server-side YOUTUBE_API_KEY secret, then add its HTTPS URL to YOUTUBE_PROXY_BASE_URL in the AI Studio Secrets panel.",
                                        "इस APK में कोई YouTube API Key नहीं रखी गई है। सर्वर पर functions/youtubeProxy डिप्लॉय करें और AI Studio Secrets में YOUTUBE_PROXY_BASE_URL जोड़ें।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = YouTubeNeonPalette.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Live Multi-Stage Curation Banner
            if (refreshStatus.active) {
                item {
                    val stageLabel = when (refreshStatus.stage) {
                        PlaylistRefreshStage.FETCHING_YOUTUBE ->
                            tr("Fetching educational videos from YouTube Data API v3...", "YouTube Data API v3 से वीडियो लाए जा रहे हैं...")
                        PlaylistRefreshStage.ANALYZING_WITH_AI ->
                            tr("Scoring relevance, educational depth & difficulty with Gemini AI...", "Gemini AI से वीडियो क्वालिटी और लेवल का विश्लेषण हो रहा है...")
                        PlaylistRefreshStage.SAVING_CACHE ->
                            tr("Caching curated playlist in Cloud Firestore...", "क्यूरेटेड प्लेलिस्ट Firestore में सेव हो रही है...")
                        PlaylistRefreshStage.IDLE -> ""
                    }
                    val batchText = if (refreshStatus.batchTotal > 1) {
                        " (${refreshStatus.batchIndex}/${refreshStatus.batchTotal})"
                    } else ""
                    NeonGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("youtube_curation_progress_banner"),
                        accentColor = YouTubeNeonPalette.NeonCyan
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = YouTubeNeonPalette.NeonCyan
                                )
                                Text(
                                    text = "${refreshStatus.activeCategory?.label(lang).orEmpty()}$batchText",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = YouTubeNeonPalette.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = stageLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = YouTubeNeonPalette.SkyGlow
                            )
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = YouTubeNeonPalette.NeonCyan,
                                trackColor = Color(0xFF1E293B)
                            )
                        }
                    }
                }
            }

            // Error Banner
            if (!errorMessage.isNullOrBlank()) {
                item {
                    NeonGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("youtube_error_banner"),
                        accentColor = YouTubeNeonPalette.NeonRose
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = YouTubeNeonPalette.NeonRose,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = YouTubeNeonPalette.TextPrimary
                                )
                            }
                            TextButton(onClick = onClearError) {
                                Text(tr("Dismiss", "बंद करें"), color = YouTubeNeonPalette.NeonRose)
                            }
                        }
                    }
                }
            }

            // 7 Exact Skill Category Selector Pills
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SkillCategory.entries, key = { it.id }) { category ->
                        val isSelected = category == selectedCategory
                        val hasCached = playlists.containsKey(category)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) {
                                YouTubeNeonPalette.ElectricBlue
                            } else {
                                YouTubeNeonPalette.GlassCard
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) YouTubeNeonPalette.NeonCyan else YouTubeNeonPalette.GlassSubtleBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    selectedCategoryId = category.id
                                    selectedLevelId = "ALL"
                                }
                                .testTag("youtube_skill_pill_${category.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = category.label(lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) Color.White else YouTubeNeonPalette.TextPrimary
                                )
                                if (hasCached) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(YouTubeNeonPalette.NeonCyan)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected Skill Summary, Progress & Quota-Aware Refresh Card
            item {
                NeonGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    accentColor = YouTubeNeonPalette.NeonCyan
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedCategory.label(lang),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = YouTubeNeonPalette.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (currentPlaylist != null) {
                                        tr(
                                            "${currentPlaylist.beginnerCount} Beginner • ${currentPlaylist.intermediateCount} Intermediate • ${currentPlaylist.advancedCount} Advanced",
                                            "${currentPlaylist.beginnerCount} शुरुआती • ${currentPlaylist.intermediateCount} मध्यम • ${currentPlaylist.advancedCount} उन्नत"
                                        )
                                    } else {
                                        tr(
                                            "Not yet cached in Firestore for this skill",
                                            "इस स्किल के लिए अभी प्लेलिस्ट कैश नहीं है"
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = YouTubeNeonPalette.SkyGlow
                                )
                            }
                            if (currentPlaylist != null) {
                                AiQualityScoreNeonBadge(score = currentPlaylist.averageAiScore)
                            }
                        }

                        // Learning progress meter
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tr("Skill Playlist Progress", "प्लेलिस्ट प्रोग्रेस"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = YouTubeNeonPalette.TextSecondary
                                )
                                Text(
                                    text = "$progressPct% ($completedCount / $totalVideos)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = YouTubeNeonPalette.NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressPct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = YouTubeNeonPalette.NeonCyan,
                                trackColor = Color(0xFF1E293B)
                            )
                        }

                        // Featured Educational Channels
                        val channels = currentPlaylist?.featuredChannels.orEmpty()
                        if (channels.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = tr("Featured Educational Channels", "चयनित एजुकेशनल चैनल"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = YouTubeNeonPalette.TextSecondary
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(channels) { ch ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0x2638BDF8),
                                            border = BorderStroke(1.dp, YouTubeNeonPalette.GlassSubtleBorder)
                                        ) {
                                            Text(
                                                text = ch,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = YouTubeNeonPalette.TextPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Quota-aware Curation / Refresh Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onRefreshCategory(selectedCategory) },
                                enabled = !refreshStatus.active && canStudentRefresh,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = YouTubeNeonPalette.ElectricBlue,
                                    contentColor = Color.White,
                                    disabledContainerColor = Color(0xFF1E293B),
                                    disabledContentColor = YouTubeNeonPalette.TextSecondary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("youtube_refresh_skill_button")
                            ) {
                                Icon(
                                    imageVector = if (currentPlaylist == null) Icons.Filled.AutoAwesome else Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        currentPlaylist == null -> tr("Curate AI Playlist", "AI प्लेलिस्ट बनाएं")
                                        canStudentRefresh -> tr("Refresh Playlist", "प्लेलिस्ट रिफ्रेश")
                                        else -> tr("Freshly Cached (<24h)", "ताज़ा कैश (<24h)")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isAdmin) {
                                OutlinedButton(
                                    onClick = onRefreshAllSeven,
                                    enabled = !refreshStatus.active,
                                    border = BorderStroke(1.dp, YouTubeNeonPalette.NeonCyan.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                    modifier = Modifier.testTag("youtube_admin_sync_all_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Sync,
                                        contentDescription = null,
                                        tint = YouTubeNeonPalette.NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = tr("Sync All 7", "सभी 7 सिंक"),
                                        color = YouTubeNeonPalette.NeonCyan,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }

                        // Transparent Scope & Non-Official Rating Note
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = YouTubeNeonPalette.TextSecondary,
                                modifier = Modifier.size(14.dp).padding(top = 2.dp)
                            )
                            Text(
                                text = "${currentPlaylist?.sourceScopeNote?.ifBlank { YOUTUBE_SCOPE_NOTE_EN } ?: YOUTUBE_SCOPE_NOTE_EN} ${tr(YOUTUBE_AI_SCORE_DISCLAIMER_EN, YOUTUBE_AI_SCORE_DISCLAIMER_HI)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = YouTubeNeonPalette.TextSecondary
                            )
                        }
                    }
                }
            }

            // A. Beginner / B. Intermediate / C. Advanced Level Filter Tabs
            item {
                val filterItems = listOf(
                    "ALL" to tr("All ($totalVideos)", "सभी ($totalVideos)"),
                    CourseLevel.BEGINNER.id to tr(
                        "A. Beginner (${currentPlaylist?.beginnerCount ?: 0})",
                        "A. शुरुआती (${currentPlaylist?.beginnerCount ?: 0})"
                    ),
                    CourseLevel.INTERMEDIATE.id to tr(
                        "B. Intermediate (${currentPlaylist?.intermediateCount ?: 0})",
                        "B. मध्यम (${currentPlaylist?.intermediateCount ?: 0})"
                    ),
                    CourseLevel.ADVANCED.id to tr(
                        "C. Advanced (${currentPlaylist?.advancedCount ?: 0})",
                        "C. उन्नत (${currentPlaylist?.advancedCount ?: 0})"
                    )
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filterItems, key = { it.first }) { (key, label) ->
                        val active = selectedLevelId == key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) Color(0x3300E5FF) else YouTubeNeonPalette.DeepSpaceNavy,
                            border = BorderStroke(
                                1.dp,
                                if (active) YouTubeNeonPalette.NeonCyan else YouTubeNeonPalette.GlassSubtleBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedLevelId = key }
                                .testTag("youtube_level_filter_$key")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) YouTubeNeonPalette.NeonCyan else YouTubeNeonPalette.TextSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // Playlist Video List States
            when (playlistsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = YouTubeNeonPalette.NeonCyan)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        NeonGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            accentColor = YouTubeNeonPalette.NeonRose
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = playlistsState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = YouTubeNeonPalette.TextPrimary
                                )
                                OutlinedButton(
                                    onClick = onRetryLoad,
                                    border = BorderStroke(1.dp, YouTubeNeonPalette.NeonCyan.copy(alpha = 0.6f))
                                ) {
                                    Text(tr("Retry Sync", "दोबारा प्रयास करें"), color = YouTubeNeonPalette.NeonCyan)
                                }
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    if (currentPlaylist == null) {
                        item {
                            NeonGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("youtube_empty_playlist_card"),
                                accentColor = YouTubeNeonPalette.ElectricBlue
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SmartDisplay,
                                        contentDescription = null,
                                        tint = YouTubeNeonPalette.SkyGlow,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = tr(
                                            "No cached YouTube playlist for ${selectedCategory.titleEn} yet",
                                            "${selectedCategory.titleHi} के लिए अभी कोई कैश प्लेलिस्ट नहीं है"
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = YouTubeNeonPalette.TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = tr(
                                            "Tap 'Curate AI Playlist' above to search public YouTube tutorials, analyze educational quality with Gemini AI, and cache the Beginner → Intermediate → Advanced path in Firestore.",
                                            "YouTube ट्यूटोरियल खोजने, Gemini AI से स्कोर करने और Firestore में सेव करने के लिए ऊपर 'AI प्लेलिस्ट बनाएं' पर टैप करें।"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = YouTubeNeonPalette.TextSecondary
                                    )
                                }
                            }
                        }
                    } else if (filteredVideos.isEmpty()) {
                        item {
                            NeonGlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                accentColor = YouTubeNeonPalette.SkyGlow
                            ) {
                                Text(
                                    text = tr(
                                        "No videos matched this difficulty filter. Switch to 'All' to view the full learning sequence.",
                                        "इस लेवल फ़िल्टर में कोई वीडियो नहीं मिला। पूरा क्रम देखने के लिए 'सभी' चुनें।"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = YouTubeNeonPalette.TextSecondary
                                )
                            }
                        }
                    } else {
                        items(filteredVideos, key = { "${selectedCategory.id}_${it.videoId}" }) { video ->
                            CuratedYouTubeVideoCard(
                                video = video,
                                isCompleted = completedIds.contains(video.videoId),
                                onWatch = { onWatchVideo(selectedCategory, video.videoId) },
                                onToggleCompleted = { onToggleCompleted(selectedCategory, video.videoId) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CuratedYouTubeVideoCard(
    video: CuratedYouTubeVideo,
    isCompleted: Boolean,
    onWatch: () -> Unit,
    onToggleCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeonGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("youtube_video_card_${video.videoId}"),
        accentColor = if (isCompleted) YouTubeNeonPalette.NeonEmerald else YouTubeNeonPalette.SkyGlow,
        contentPadding = PaddingValues(14.dp),
        onClick = onWatch
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Video Thumbnail + Overlays
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(YouTubeNeonPalette.DeepSpaceNavy)
            ) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x33060913), Color.Transparent, Color(0xCC060913))
                            )
                        )
                )

                // Sequence badge top-left
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xCC060913),
                    border = BorderStroke(1.dp, YouTubeNeonPalette.NeonCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "#${video.sequenceOrder}",
                        style = MaterialTheme.typography.labelSmall,
                        color = YouTubeNeonPalette.NeonCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Completed indicator top-right
                if (isCompleted) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = YouTubeNeonPalette.NeonEmerald.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = tr("Completed", "पूरा हुआ"),
                                tint = Color(0xFF042F2E),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tr("Done", "पूरा"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF042F2E),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Level chip bottom-left + Duration badge bottom-right
                LearningLevelNeonPill(
                    level = video.levelEnum(),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xD9060913),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = video.durationLabel.ifBlank { "--:--" },
                        style = MaterialTheme.typography.labelSmall,
                        color = YouTubeNeonPalette.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Title & Channel Metadata
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = YouTubeNeonPalette.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = video.channelTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = YouTubeNeonPalette.SkyGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    AiQualityScoreNeonBadge(score = video.aiQualityScore)
                }
            }

            // AI Educational Rationale
            if (video.aiRationale.isNotBlank()) {
                Text(
                    text = video.aiRationale,
                    style = MaterialTheme.typography.bodySmall,
                    color = YouTubeNeonPalette.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Watch Video + Toggle Completed Buttons (48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onWatch,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YouTubeNeonPalette.ElectricBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("youtube_watch_button_${video.videoId}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr("Watch Video", "वीडियो देखें"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onToggleCompleted,
                    border = BorderStroke(
                        1.dp,
                        if (isCompleted) YouTubeNeonPalette.NeonEmerald else YouTubeNeonPalette.GlassBorder
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("youtube_complete_toggle_${video.videoId}")
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = tr("Mark completed", "पूरा चिह्नित करें"),
                        tint = if (isCompleted) YouTubeNeonPalette.NeonEmerald else YouTubeNeonPalette.SkyGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isCompleted) tr("Done", "पूरा") else tr("Mark Done", "पूरा करें"),
                        color = if (isCompleted) YouTubeNeonPalette.NeonEmerald else YouTubeNeonPalette.TextPrimary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
