package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.Certificate
import com.example.model.Enrollment
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.ui.components.CertificateDiplomaCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SkillUpTopHeader
import com.example.ui.components.StatTileCard
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalIndigo

/**
 * Page 10: Progress & Certificates
 */
@Composable
fun CertificatesScreen(
    enrollments: List<Enrollment>,
    certificatesState: UiState<List<Certificate>>,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenExplore: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val completedEnrollments = enrollments.filter { it.status == "completed" }
    val avgProgress = if (enrollments.isEmpty()) 0 else {
        enrollments.map { it.progressPercent }.average().toInt()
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
                title = tr("Progress & Certificates", "प्रोग्रेस और सर्टिफिकेट"),
                subtitle = tr("Verified skill achievements", "वेरिफाइड स्किल उपलब्धियाँ"),
                onBack = onBack,
                onToggleLanguage = onToggleLanguage
            )
        }

        // Overview Metrics
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTileCard(
                    label = tr("Avg Progress", "औसत प्रगति"),
                    value = "$avgProgress%",
                    icon = Icons.Filled.MenuBook,
                    accentColor = RoyalIndigo,
                    modifier = Modifier.weight(1f)
                )
                StatTileCard(
                    label = tr("Completed", "पूर्ण कोर्स"),
                    value = "${completedEnrollments.size}",
                    icon = Icons.Filled.CheckCircle,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                val certCount = (certificatesState as? UiState.Success)?.data?.count { it.status == "issued" } ?: 0
                StatTileCard(
                    label = tr("Certificates", "सर्टिफिकेट"),
                    value = "$certCount",
                    icon = Icons.Filled.WorkspacePremium,
                    accentColor = ElectricViolet,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Skill Mastery Breakdown across all 7 categories
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = tr("Skill Mastery Across 7 Categories", "7 कैटेगरी में स्किल प्रोग्रेस"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    SkillCategory.entries.forEach { cat ->
                        val matching = enrollments.filter { it.courseCategory == cat.id }
                        val catPct = if (matching.isEmpty()) 0 else {
                            matching.map { it.progressPercent }.average().toInt()
                        }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.label(lang), style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "$catPct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (catPct >= 100) EmeraldSuccess else RoyalIndigo
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { catPct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (catPct >= 100) EmeraldSuccess else RoyalIndigo,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Certificates List
        item {
            Text(
                text = tr("Earned Certificates", "अर्जित सर्टिफिकेट"),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        when (certificatesState) {
            is UiState.Loading -> item { LoadingStateBox(tr("Loading certificates...", "सर्टिफिकेट लोड हो रहे हैं...")) }
            is UiState.Error -> item {
                ErrorStateBanner(certificatesState.message, modifier = Modifier.padding(horizontal = 16.dp))
            }
            is UiState.Success -> {
                val certs = certificatesState.data
                if (certs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.WorkspacePremium,
                            title = tr("No certificates earned yet", "अभी कोई सर्टिफिकेट नहीं मिला है"),
                            subtitle = tr(
                                "Complete all lessons and quizzes in any course to automatically unlock your verified Skill Up AI certificate.",
                                "किसी भी कोर्स के सभी लेसन और क्विज़ पूरे करते ही आपका वेरिफाइड Skill Up AI सर्टिफिकेट अपने आप अनलॉक हो जाएगा।"
                            ),
                            actionLabel = tr("Explore Courses", "कोर्स देखें"),
                            onAction = onOpenExplore,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(certs, key = { it.id }) { cert ->
                        CertificateDiplomaCard(
                            certificate = cert,
                            onShare = {
                                val shareText = "I earned a verified Skill Up AI Certificate in ${cert.courseTitle} " +
                                    "with a ${cert.scorePercent}% score! Verification Code: ${cert.verificationCode}"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Skill Up AI Certificate — ${cert.courseTitle}")
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Certificate"))
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}
