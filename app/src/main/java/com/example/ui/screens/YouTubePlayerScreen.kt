package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.CuratedYouTubeVideo
import com.example.model.SkillCategory
import com.example.model.YOUTUBE_AI_SCORE_DISCLAIMER_EN
import com.example.model.YOUTUBE_AI_SCORE_DISCLAIMER_HI
import com.example.model.YouTubeSkillPlaylist
import com.example.model.YouTubeSkillProgress
import com.example.ui.components.AiQualityScoreNeonBadge
import com.example.ui.components.LearningLevelNeonPill
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.YouTubeNeonPalette
import java.util.Locale

private val SAFE_YOUTUBE_VIDEO_ID_REGEX = Regex("^[a-zA-Z0-9_-]{6,20}$")

/**
 * Officially supported embedded YouTube IFrame Player API screen with
 * one-tap "Open in YouTube" fallback, internal AI quality breakdown,
 * completion tracking (+15 XP), and Simple Hindi AI Tutor bridge.
 */
@Composable
fun YouTubePlayerScreen(
    category: SkillCategory,
    videoId: String,
    playlist: YouTubeSkillPlaylist?,
    progress: YouTubeSkillProgress?,
    onBack: () -> Unit,
    onRecordWatched: (SkillCategory, String) -> Unit,
    onToggleCompleted: (SkillCategory, String) -> Unit,
    onSelectNextVideo: (SkillCategory, String) -> Unit,
    onExplainInSimpleHindi: (String) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val orderedVideos = remember(playlist) { playlist?.videosForLevel(null).orEmpty() }
    val currentIndex = orderedVideos.indexOfFirst { it.videoId == videoId }
    val video: CuratedYouTubeVideo? = orderedVideos.getOrNull(currentIndex)
    val nextVideo: CuratedYouTubeVideo? = if (currentIndex >= 0 && currentIndex + 1 < orderedVideos.size) {
        orderedVideos[currentIndex + 1]
    } else null
    val isCompleted = progress?.completedVideoIds?.contains(videoId) == true

    var embedErrorCode by remember(videoId) { mutableStateOf<Int?>(null) }

    LaunchedEffect(category.id, videoId) {
        if (videoId.isNotBlank()) {
            onRecordWatched(category, videoId)
        }
    }

    fun openExternalYouTube() {
        val safeId = videoId.takeIf { SAFE_YOUTUBE_VIDEO_ID_REGEX.matches(it) } ?: return
        val uri = Uri.parse("https://www.youtube.com/watch?v=$safeId")
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1428), YouTubeNeonPalette.ObsidianBg)
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("youtube_player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Back", "वापस"),
                            tint = YouTubeNeonPalette.TextPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = category.label(lang),
                            style = MaterialTheme.typography.titleMedium,
                            color = YouTubeNeonPalette.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (currentIndex >= 0) {
                            Text(
                                text = tr(
                                    "Video ${currentIndex + 1} of ${orderedVideos.size}",
                                    "वीडियो ${currentIndex + 1} / ${orderedVideos.size}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = YouTubeNeonPalette.SkyGlow
                            )
                        }
                    }
                }
            }

            // Official Embedded YouTube IFrame Player
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                        .aspectRatio(16f / 9f)
                        .testTag("youtube_iframe_player")
                ) {
                    if (SAFE_YOUTUBE_VIDEO_ID_REGEX.matches(videoId)) {
                        EmbeddedYouTubeIFramePlayer(
                            videoId = videoId,
                            onEmbedError = { code -> embedErrorCode = code },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tr("Invalid YouTube video ID.", "अमान्य YouTube वीडियो ID।"),
                                color = YouTubeNeonPalette.TextSecondary
                            )
                        }
                    }
                }
            }

            // Embed restriction fallback banner (if video owner restricted embedding: 101/150)
            if (embedErrorCode != null) {
                item {
                    NeonGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("youtube_embed_fallback_banner"),
                        accentColor = YouTubeNeonPalette.NeonAmber
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = YouTubeNeonPalette.NeonAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tr(
                                        "In-app playback restricted by channel (code $embedErrorCode)",
                                        "चैनल द्वारा इन-ऐप प्लेबैक सीमित है (कोड $embedErrorCode)"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = YouTubeNeonPalette.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = tr(
                                    "You can still watch this tutorial directly in the YouTube app or browser.",
                                    "आप इस ट्यूटोरियल को सीधे YouTube ऐप या ब्राउज़र में देख सकते हैं।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = YouTubeNeonPalette.TextSecondary
                            )
                            Button(
                                onClick = ::openExternalYouTube,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = YouTubeNeonPalette.NeonAmber,
                                    contentColor = YouTubeNeonPalette.ObsidianBg
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Watch on YouTube", "YouTube पर देखें"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Action Controls: Mark Completed (+15 XP) + Open in YouTube
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onToggleCompleted(category, videoId) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCompleted) YouTubeNeonPalette.NeonEmerald else YouTubeNeonPalette.ElectricBlue,
                            contentColor = if (isCompleted) Color(0xFF042F2E) else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("youtube_player_mark_complete_button")
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isCompleted) {
                                tr("Completed ✓", "पूरा हुआ ✓")
                            } else {
                                tr("Mark Complete (+15 XP)", "पूरा करें (+15 XP)")
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = ::openExternalYouTube,
                        border = BorderStroke(1.dp, YouTubeNeonPalette.GlassBorder),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("youtube_player_open_external_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = tr("Open in YouTube", "YouTube में खोलें"),
                            tint = YouTubeNeonPalette.NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr("YouTube", "YouTube"),
                            color = YouTubeNeonPalette.NeonCyan,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Video Details & Internal AI Quality Breakdown
            if (video != null) {
                item {
                    NeonGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        accentColor = YouTubeNeonPalette.SkyGlow
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LearningLevelNeonPill(level = video.levelEnum())
                                AiQualityScoreNeonBadge(score = video.aiQualityScore)
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = video.durationLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = YouTubeNeonPalette.TextSecondary
                                )
                            }

                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = YouTubeNeonPalette.TextPrimary,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = video.channelTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = YouTubeNeonPalette.SkyGlow,
                                fontWeight = FontWeight.Medium
                            )

                            // Public YouTube Stats Row (honest when likes hidden)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Visibility,
                                        contentDescription = null,
                                        tint = YouTubeNeonPalette.TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${formatCompactCount(video.viewCount)} ${tr("views", "व्यूज़")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = YouTubeNeonPalette.TextSecondary
                                    )
                                }
                                if (video.likeCount >= 0L) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ThumbUp,
                                            contentDescription = null,
                                            tint = YouTubeNeonPalette.TextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = formatCompactCount(video.likeCount),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = YouTubeNeonPalette.TextSecondary
                                        )
                                    }
                                }
                                if (video.publishedAt.length >= 10) {
                                    Text(
                                        text = video.publishedAt.take(10),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = YouTubeNeonPalette.TextSecondary
                                    )
                                }
                            }

                            if (video.aiRationale.isNotBlank()) {
                                Text(
                                    text = video.aiRationale,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = YouTubeNeonPalette.TextPrimary
                                )
                            }

                            // 4 Sub-score breakdown bars
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = tr("Skill Up AI Analysis Breakdown", "Skill Up AI विश्लेषण विवरण"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = YouTubeNeonPalette.NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                ScoreMetricBar(tr("Skill Relevance", "स्किल प्रासंगिकता"), video.relevanceScore)
                                ScoreMetricBar(tr("Educational Usefulness", "शैक्षिक उपयोगिता"), video.educationalScore)
                                ScoreMetricBar(tr("Engagement Indicators", "एंगेजमेंट संकेतक"), video.engagementScore)
                                ScoreMetricBar(tr("Content Freshness", "कंटेंट नवीनता"), video.freshnessScore)
                                Text(
                                    text = tr(YOUTUBE_AI_SCORE_DISCLAIMER_EN, YOUTUBE_AI_SCORE_DISCLAIMER_HI),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = YouTubeNeonPalette.TextSecondary
                                )
                            }
                        }
                    }
                }

                // Explain in Simple Hindi (AI Tutor Bridge)
                item {
                    NeonGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("youtube_player_ask_hindi_tutor"),
                        accentColor = YouTubeNeonPalette.NeonViolet,
                        onClick = {
                            onExplainInSimpleHindi(
                                "Explain the key concepts from this ${category.titleEn} YouTube tutorial in simple Hindi with practical examples: '${video.title}'"
                            )
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFFC4B5FD),
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Explain This Video in Simple Hindi", "इस वीडियो को सरल हिंदी में समझें"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = YouTubeNeonPalette.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr(
                                        "Open Skill Up AI Tutor for step-by-step notes & practice questions.",
                                        "स्टेप-बाय-स्टेप नोट्स और प्रैक्टिस सवालों के लिए AI ट्यूटर खोलें।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = YouTubeNeonPalette.TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Next Video in Logical Learning Sequence
            if (nextVideo != null) {
                item {
                    NeonGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("youtube_player_next_video_card"),
                        accentColor = YouTubeNeonPalette.NeonCyan,
                        onClick = { onSelectNextVideo(category, nextVideo.videoId) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = null,
                                tint = YouTubeNeonPalette.NeonCyan,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(
                                        "Up Next (#${nextVideo.sequenceOrder} • ${nextVideo.levelEnum().label(lang)})",
                                        "अगला वीडियो (#${nextVideo.sequenceOrder} • ${nextVideo.levelEnum().label(lang)})"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = YouTubeNeonPalette.NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = nextVideo.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = YouTubeNeonPalette.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${nextVideo.channelTitle} • ${nextVideo.durationLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = YouTubeNeonPalette.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreMetricBar(label: String, score: Long) {
    val safe = score.coerceIn(0L, 100L)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = YouTubeNeonPalette.TextSecondary
            )
            Text(
                text = "$safe/100",
                style = MaterialTheme.typography.labelSmall,
                color = YouTubeNeonPalette.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
        LinearProgressIndicator(
            progress = { safe / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = YouTubeNeonPalette.SkyGlow,
            trackColor = Color(0xFF1E293B)
        )
    }
}

private fun formatCompactCount(count: Long): String {
    return when {
        count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedYouTubeIFramePlayer(
    videoId: String,
    onEmbedError: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> webViewRef?.onPause()
                Lifecycle.Event.ON_RESUME -> webViewRef?.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            webViewRef?.apply {
                stopLoading()
                onPause()
                destroy()
            }
            webViewRef = null
        }
    }

    val playerHtml = remember(videoId) { buildYouTubeIFrameHtml(videoId) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val url = request?.url ?: return false
                        val host = url.host.orEmpty().lowercase(Locale.US)
                        // Allow official YouTube embed player assets inside WebView; open external links safely
                        if (host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com") || host.endsWith("ytimg.com") || host.endsWith("googlevideo.com")) {
                            return false
                        }
                        runCatching {
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                        return true
                    }
                }
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onYouTubeError(code: Int) {
                            post { onEmbedError(code) }
                        }
                    },
                    "SkillUpPlayerBridge"
                )
                tag = videoId
                loadDataWithBaseURL(
                    "https://www.youtube.com",
                    playerHtml,
                    "text/html",
                    "UTF-8",
                    null
                )
                webViewRef = this
            }
        },
        update = { webView ->
            if (webView.tag != videoId) {
                webView.tag = videoId
                webView.loadDataWithBaseURL(
                    "https://www.youtube.com",
                    playerHtml,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        }
    )
}

private fun buildYouTubeIFrameHtml(videoId: String): String {
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
            <style>
                html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #000000; overflow: hidden; }
                #player { position: absolute; top: 0; left: 0; width: 100%; height: 100%; }
            </style>
        </head>
        <body>
            <div id="player"></div>
            <script src="https://www.youtube.com/iframe_api"></script>
            <script>
                var player;
                function onYouTubeIframeAPIReady() {
                    player = new YT.Player('player', {
                        width: '100%',
                        height: '100%',
                        videoId: '$videoId',
                        playerVars: {
                            playsinline: 1,
                            rel: 0,
                            modestbranding: 1,
                            origin: 'https://www.youtube.com'
                        },
                        events: {
                            onError: function(event) {
                                if (window.SkillUpPlayerBridge && event && event.data) {
                                    window.SkillUpPlayerBridge.onYouTubeError(event.data);
                                }
                            }
                        }
                    });
                }
            </script>
        </body>
        </html>
    """.trimIndent()
}
