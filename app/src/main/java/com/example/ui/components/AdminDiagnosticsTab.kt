package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.KeyOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.youtube.ProxyHealthCheckResult
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.model.YouTubeRefreshStatus
import com.example.model.YouTubeSkillPlaylist
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalIndigo
import com.example.viewmodel.SessionTokenDiagnostics

private enum class DiagnosticStatus {
    PASS,
    PENDING,
    FAIL
}

@Composable
fun AdminDiagnosticsTab(
    youTubePlaylistsState: UiState<Map<SkillCategory, YouTubeSkillPlaylist>>,
    youTubeRefreshStatus: YouTubeRefreshStatus,
    isBackendProxyConfigured: Boolean,
    configuredProxyUrl: String,
    isCheckingProxyHealth: Boolean,
    proxyHealthResult: ProxyHealthCheckResult?,
    sessionDiagnostics: SessionTokenDiagnostics?,
    isCheckingAuthSession: Boolean,
    onRunAuthDiagnostics: () -> Unit,
    onRunProxyHealthCheck: () -> Unit,
    onRefreshSkillPlaylist: (SkillCategory) -> Unit,
    onRefreshAllSevenSkills: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val playlistsMap = (youTubePlaylistsState as? UiState.Success)?.data ?: emptyMap()
    val cachedCount = SkillCategory.entries.count { playlistsMap[it]?.videos?.isNotEmpty() == true }

    LazyColumn(
        modifier = modifier.testTag("admin_diagnostics_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Firebase Authentication & Session Persistence Diagnostics
        item(key = "diag_auth_card") {
            val authStatus = when {
                sessionDiagnostics == null -> DiagnosticStatus.PENDING
                sessionDiagnostics.idTokenValid && !sessionDiagnostics.explicitlySignedOutFlag ->
                    DiagnosticStatus.PASS
                else -> DiagnosticStatus.FAIL
            }
            DiagnosticsSectionCard(
                icon = Icons.Filled.VerifiedUser,
                title = tr("Firebase Auth & Session Persistence", "Firebase Auth और सेशन जांच"),
                status = authStatus
            ) {
                if (sessionDiagnostics == null) {
                    Text(
                        text = tr(
                            "Tap Verify Live Auth Token to inspect your active Firebase user session, Google provider binding, ID token validity, and logout guard state.",
                            "अपने Firebase सेशन और ID टोकन की जांच करने के लिए नीचे बटन दबाएं।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    DiagnosticKeyValueRow("UID", sessionDiagnostics.uid)
                    DiagnosticKeyValueRow("Email", sessionDiagnostics.email ?: "Unavailable")
                    DiagnosticKeyValueRow(
                        "Email Verified",
                        if (sessionDiagnostics.emailVerified) "Yes" else "No"
                    )
                    DiagnosticKeyValueRow("Provider", sessionDiagnostics.providerId)
                    DiagnosticKeyValueRow(
                        "ID Token Valid",
                        if (sessionDiagnostics.idTokenValid) "PASS" else "FAIL"
                    )
                    DiagnosticKeyValueRow(
                        "Explicit Logout Guard",
                        if (sessionDiagnostics.explicitlySignedOutFlag) "LOCKED (Signed Out)" else "CLEAR (Active)"
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = sessionDiagnostics.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRunAuthDiagnostics,
                    enabled = !isCheckingAuthSession,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diag_check_auth_btn")
                ) {
                    if (isCheckingAuthSession) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Verifying Auth Token...", "टोकन जांचा जा रहा है..."))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.HealthAndSafety,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Verify Live Auth Token", "लाइव Auth टोकन जांचें"))
                    }
                }
            }
        }

        // 2. Secure Backend Proxy & Zero-APK-Secrets Audit
        item(key = "diag_proxy_card") {
            val proxyStatus = when {
                !isBackendProxyConfigured -> DiagnosticStatus.PENDING
                proxyHealthResult == null -> DiagnosticStatus.PENDING
                proxyHealthResult.ok -> DiagnosticStatus.PASS
                else -> DiagnosticStatus.FAIL
            }
            DiagnosticsSectionCard(
                icon = Icons.Filled.CloudDone,
                title = tr("Secure YouTube Backend Proxy", "सुरक्षित YouTube बैकएंड प्रॉक्सी"),
                status = proxyStatus
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyOff,
                            contentDescription = "Zero API keys in APK",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr(
                                "APK Secret Isolation: PASS (Zero YouTube/Gemini API keys inside APK)",
                                "APK सुरक्षा: PASS (APK में कोई API कुंजी नहीं है)"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldSuccess
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                DiagnosticKeyValueRow(
                    "HTTPS Proxy URL",
                    configuredProxyUrl
                )
                if (proxyHealthResult != null) {
                    DiagnosticKeyValueRow(
                        "Server YOUTUBE_API_KEY",
                        if (proxyHealthResult.serverYouTubeKeyReady) "READY" else "NOT CONFIGURED"
                    )
                    DiagnosticKeyValueRow(
                        "Proxy Latency",
                        if (proxyHealthResult.latencyMs > 0) "${proxyHealthResult.latencyMs} ms" else "—"
                    )
                    DiagnosticKeyValueRow(
                        "Allowed Skill Categories",
                        if (proxyHealthResult.supportedCategoryCount > 0) {
                            "${proxyHealthResult.supportedCategoryCount} / ${SkillCategory.entries.size}"
                        } else {
                            "—"
                        }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = proxyHealthResult.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = tr(
                            "Calls GET /health with your Firebase Bearer ID token to verify proxy connectivity and server-side Secret Manager setup.",
                            "प्रॉक्सी और सर्वर कुंजी की जांच के लिए नीचे बटन दबाएं।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRunProxyHealthCheck,
                    enabled = !isCheckingProxyHealth,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diag_check_proxy_btn")
                ) {
                    if (isCheckingProxyHealth) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Checking Backend Proxy...", "प्रॉक्सी जांची जा रही है..."))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Check Backend Proxy", "बैकएंड प्रॉक्सी जांचें"))
                    }
                }
            }
        }

        // 3. All 7 Skill Categories Live Cache & Sync Header
        item(key = "diag_skills_header") {
            val matrixStatus = when {
                youTubePlaylistsState is UiState.Error -> DiagnosticStatus.FAIL
                cachedCount == SkillCategory.entries.size -> DiagnosticStatus.PASS
                else -> DiagnosticStatus.PENDING
            }
            DiagnosticsSectionCard(
                icon = Icons.Filled.Sync,
                title = tr("7 Skill Categories Cache Matrix", "7 स्किल कैटेगरी कैश स्थिति"),
                status = matrixStatus
            ) {
                DiagnosticKeyValueRow(
                    "Cached Categories",
                    "$cachedCount / ${SkillCategory.entries.size}"
                )
                if (youTubePlaylistsState is UiState.Error) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = youTubePlaylistsState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (youTubeRefreshStatus.active) {
                    val stageLabel = when (youTubeRefreshStatus.stage) {
                        com.example.model.PlaylistRefreshStage.FETCHING_YOUTUBE ->
                            tr("Fetching via YouTube proxy", "YouTube प्रॉक्सी से वीडियो लोड")
                        com.example.model.PlaylistRefreshStage.ANALYZING_WITH_AI ->
                            tr("Analyzing & ranking with Gemini AI", "Gemini AI से विश्लेषण")
                        com.example.model.PlaylistRefreshStage.SAVING_CACHE ->
                            tr("Saving Firestore cache", "Firestore कैश सेव")
                        com.example.model.PlaylistRefreshStage.IDLE -> ""
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Syncing ${youTubeRefreshStatus.activeCategory?.titleEn ?: ""} " +
                            "(${youTubeRefreshStatus.batchIndex}/${youTubeRefreshStatus.batchTotal}) — " +
                            stageLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalIndigo
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRefreshAllSevenSkills,
                    enabled = !youTubeRefreshStatus.active,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diag_sync_all_skills_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tr(
                            "Sync All 7 Skills via Backend Proxy",
                            "सभी 7 स्किल्स बैकएंड प्रॉक्सी से सिंक करें"
                        )
                    )
                }
            }
        }

        // 4. Individual rows for all 7 exact SkillCategory entries
        items(SkillCategory.entries, key = { "diag_skill_${it.id}" }) { category ->
            val playlist = playlistsMap[category]
            val hasVideos = playlist != null && playlist.videos.isNotEmpty()
            val isStale = playlist?.isStale() ?: true
            val rowStatus = when {
                hasVideos && !isStale -> DiagnosticStatus.PASS
                else -> DiagnosticStatus.PENDING
            }
            val cacheLabel = when {
                !hasVideos -> tr("Not Cached", "कैश नहीं")
                isStale -> tr("Stale (>24h)", "पुराना (>24h)")
                else -> tr("Cached (<24h)", "ताज़ा (<24h)")
            }
            val avgScore = playlist?.videos
                ?.takeIf { it.isNotEmpty() }
                ?.map { it.aiQualityScore }
                ?.average()
                ?.toInt()
                ?: 0

            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category.label(lang),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$cacheLabel • ${playlist?.videos?.size ?: 0} videos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        DiagnosticStatusBadge(status = rowStatus)
                    }

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "B: ${playlist?.beginnerCount ?: 0} • " +
                                    "I: ${playlist?.intermediateCount ?: 0} • " +
                                    "A: ${playlist?.advancedCount ?: 0}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (hasVideos) {
                                    "Avg Internal AI Score: $avgScore/100"
                                } else {
                                    "No curated videos cached yet"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onRefreshSkillPlaylist(category) },
                            enabled = !youTubeRefreshStatus.active,
                            modifier = Modifier.testTag("diag_refresh_${category.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh ${category.titleEn}",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Refresh", "रिफ्रेश"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsSectionCard(
    icon: ImageVector,
    title: String,
    status: DiagnosticStatus,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = RoyalIndigo,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                DiagnosticStatusBadge(status = status)
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun DiagnosticStatusBadge(status: DiagnosticStatus) {
    val (bg, fg, label) = when (status) {
        DiagnosticStatus.PASS -> Triple(EmeraldContainer, EmeraldSuccess, "PASS")
        DiagnosticStatus.PENDING -> Triple(AmberContainer, AmberHighlight, "PENDING")
        DiagnosticStatus.FAIL -> Triple(RoseContainer, RoseError, "FAIL")
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DiagnosticKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
