package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.CourseLevel
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.model.YOUTUBE_AI_SCORE_DISCLAIMER_EN
import com.example.model.YOUTUBE_AI_SCORE_DISCLAIMER_HI
import com.example.model.YouTubeSkillPlaylist
import com.example.model.YouTubeSkillProgress

// Futuristic Obsidian-Black, Neon-Blue & Glassmorphism tokens scoped to YouTube AI Learning
object YouTubeNeonPalette {
    val ObsidianBg = Color(0xFF060913)
    val DeepSpaceNavy = Color(0xFF0B1120)
    val GlassSurface = Color(0xD90F172A)
    val GlassCard = Color(0xCC111C33)
    val GlassHighlight = Color(0x3338BDF8)
    val GlassBorder = Color(0x5938BDF8)
    val GlassSubtleBorder = Color(0x3394A3B8)
    val NeonCyan = Color(0xFF00E5FF)
    val ElectricBlue = Color(0xFF2563EB)
    val SkyGlow = Color(0xFF38BDF8)
    val NeonViolet = Color(0xFF8B5CF6)
    val NeonEmerald = Color(0xFF10B981)
    val NeonAmber = Color(0xFFF59E0B)
    val NeonRose = Color(0xFFF43F5E)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
}

@Composable
fun NeonGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = YouTubeNeonPalette.SkyGlow,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = 0.65f),
            YouTubeNeonPalette.ElectricBlue.copy(alpha = 0.28f),
            YouTubeNeonPalette.NeonCyan.copy(alpha = 0.45f)
        )
    )
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            YouTubeNeonPalette.GlassCard,
            YouTubeNeonPalette.DeepSpaceNavy.copy(alpha = 0.94f)
        )
    )
    val cardModifier = if (onClick != null) {
        modifier.clip(shape).clickable(onClick = onClick)
    } else {
        modifier.clip(shape)
    }
    Surface(
        modifier = cardModifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Box(
            modifier = Modifier
                .background(bgBrush)
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

@Composable
fun LearningLevelNeonPill(
    level: CourseLevel,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val (bg, accent) = when (level) {
        CourseLevel.BEGINNER -> YouTubeNeonPalette.NeonEmerald.copy(alpha = 0.16f) to YouTubeNeonPalette.NeonEmerald
        CourseLevel.INTERMEDIATE -> YouTubeNeonPalette.NeonCyan.copy(alpha = 0.16f) to YouTubeNeonPalette.NeonCyan
        CourseLevel.ADVANCED -> YouTubeNeonPalette.NeonViolet.copy(alpha = 0.20f) to Color(0xFFC4B5FD)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Text(
            text = level.label(lang),
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AiQualityScoreNeonBadge(
    score: Long,
    modifier: Modifier = Modifier
) {
    val safeScore = score.coerceIn(0L, 100L)
    val accent = when {
        safeScore >= 80L -> YouTubeNeonPalette.NeonCyan
        safeScore >= 60L -> YouTubeNeonPalette.NeonAmber
        else -> YouTubeNeonPalette.TextSecondary
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "AI $safeScore/100",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Futuristic Obsidian-Black, Neon-Blue & Glassmorphism YouTube AI Learning Section
 * embedded directly inside the existing Student Dashboard.
 */
@Composable
fun DashboardYouTubeLearningSection(
    playlistsState: UiState<Map<SkillCategory, YouTubeSkillPlaylist>>,
    progressMap: Map<SkillCategory, YouTubeSkillProgress>,
    onOpenYouTubeHub: (SkillCategory?) -> Unit,
    onWatchVideo: (SkillCategory, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val playlists = (playlistsState as? UiState.Success)?.data ?: emptyMap()
    val totalCachedVideos = playlists.values.sumOf { it.videos.size }
    val totalCompletedVideos = progressMap.values.sumOf { it.completedVideoIds.size }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_youtube_learning_section"),
        shape = RoundedCornerShape(24.dp),
        color = YouTubeNeonPalette.ObsidianBg,
        border = BorderStroke(
            1.2.dp,
            Brush.linearGradient(
                listOf(
                    YouTubeNeonPalette.NeonCyan.copy(alpha = 0.7f),
                    YouTubeNeonPalette.ElectricBlue.copy(alpha = 0.45f),
                    YouTubeNeonPalette.NeonViolet.copy(alpha = 0.55f)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0A1428),
                            YouTubeNeonPalette.ObsidianBg
                        )
                    )
                )
                .padding(vertical = 18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(YouTubeNeonPalette.ElectricBlue, YouTubeNeonPalette.NeonCyan)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SmartDisplay,
                                contentDescription = tr("YouTube AI Learning", "YouTube AI लर्निंग"),
                                tint = YouTubeNeonPalette.ObsidianBg,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = tr("YouTube AI Learning", "YouTube AI लर्निंग"),
                                style = MaterialTheme.typography.titleMedium,
                                color = YouTubeNeonPalette.TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "7 Skill Playlists • $totalCompletedVideos/$totalCachedVideos videos done",
                                    "7 स्किल प्लेलिस्ट • $totalCompletedVideos/$totalCachedVideos वीडियो पूरे"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = YouTubeNeonPalette.SkyGlow
                            )
                        }
                    }

                    TextButton(
                        onClick = { onOpenYouTubeHub(null) },
                        modifier = Modifier.testTag("dashboard_youtube_open_hub_button")
                    ) {
                        Text(
                            text = tr("Open Hub", "हब खोलें"),
                            color = YouTubeNeonPalette.NeonCyan,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = YouTubeNeonPalette.NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // All 7 Existing Skill Categories Strip
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(SkillCategory.entries, key = { it.id }) { category ->
                        val playlist = playlists[category]
                        val progress = progressMap[category]
                        val topVideo = playlist?.videosForLevel(null)?.firstOrNull()
                        val completedCount = progress?.completedVideoIds?.size ?: 0
                        val totalVideos = playlist?.videos?.size ?: 0
                        val pct = if (totalVideos > 0) {
                            ((completedCount * 100) / totalVideos).coerceIn(0, 100)
                        } else 0

                        NeonGlassCard(
                            modifier = Modifier
                                .width(264.dp)
                                .testTag("dashboard_youtube_skill_${category.id}"),
                            accentColor = if (playlist != null) YouTubeNeonPalette.NeonCyan else YouTubeNeonPalette.ElectricBlue,
                            contentPadding = PaddingValues(14.dp),
                            onClick = { onOpenYouTubeHub(category) }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = category.label(lang),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = YouTubeNeonPalette.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (playlist != null) {
                                        Spacer(Modifier.width(6.dp))
                                        AiQualityScoreNeonBadge(score = playlist.averageAiScore)
                                    }
                                }

                                if (topVideo != null) {
                                    // Video thumbnail + duration overlay + channel + level
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(112.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(YouTubeNeonPalette.DeepSpaceNavy)
                                    ) {
                                        AsyncImage(
                                            model = topVideo.thumbnailUrl,
                                            contentDescription = topVideo.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.matchParentSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color(0xB3060913))
                                                    )
                                                )
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(0xCC060913),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = topVideo.durationLabel.ifBlank { "--:--" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = YouTubeNeonPalette.TextPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        LearningLevelNeonPill(
                                            level = topVideo.levelEnum(),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp)
                                        )
                                    }

                                    Text(
                                        text = topVideo.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = YouTubeNeonPalette.TextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${topVideo.channelTitle} • ${playlist.videoCount} ${tr("videos", "वीडियो")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = YouTubeNeonPalette.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = YouTubeNeonPalette.GlassHighlight.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, YouTubeNeonPalette.GlassSubtleBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = tr("Beginner → Intermediate → Advanced", "शुरुआती → मध्यम → उन्नत"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = YouTubeNeonPalette.SkyGlow
                                            )
                                            Text(
                                                text = tr(
                                                    "Tap to curate AI-scored YouTube tutorials for this skill.",
                                                    "इस स्किल के AI-क्यूरेटेड YouTube वीडियो बनाने के लिए टैप करें।"
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = YouTubeNeonPalette.TextSecondary
                                            )
                                        }
                                    }
                                }

                                // Learning Progress Bar
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = tr("Progress", "प्रोग्रेस"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = YouTubeNeonPalette.TextSecondary
                                        )
                                        Text(
                                            text = "$pct% ($completedCount/$totalVideos)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = YouTubeNeonPalette.NeonCyan,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { pct / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = YouTubeNeonPalette.NeonCyan,
                                        trackColor = Color(0xFF1E293B)
                                    )
                                }

                                // Action button
                                if (topVideo != null) {
                                    Button(
                                        onClick = { onWatchVideo(category, topVideo.videoId) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = YouTubeNeonPalette.ElectricBlue,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("dashboard_watch_video_${category.id}")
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
                                } else {
                                    Button(
                                        onClick = { onOpenYouTubeHub(category) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = YouTubeNeonPalette.NeonCyan.copy(alpha = 0.16f),
                                            contentColor = YouTubeNeonPalette.NeonCyan
                                        ),
                                        border = BorderStroke(1.dp, YouTubeNeonPalette.NeonCyan.copy(alpha = 0.55f)),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("dashboard_open_playlist_${category.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = tr("Open Playlist", "प्लेलिस्ट खोलें"),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Transparent AI Score Disclaimer
                Text(
                    text = tr(YOUTUBE_AI_SCORE_DISCLAIMER_EN, YOUTUBE_AI_SCORE_DISCLAIMER_HI),
                    style = MaterialTheme.typography.labelSmall,
                    color = YouTubeNeonPalette.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}
