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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.Course
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SkillUpTopHeader
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalIndigo

/**
 * Page 9: Student Profile
 */
@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    isSyncingProfile: Boolean,
    profileSyncError: String?,
    onRetrySync: () -> Unit,
    userEmail: String?,
    isAdmin: Boolean,
    isBusy: Boolean,
    courses: List<Course>,
    onToggleLanguage: () -> Unit,
    onSaveProfile: (displayName: String, careerGoal: String, language: AppLanguage) -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenCertificates: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val profile = (profileState as? UiState.Success)?.data
    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var careerGoal by remember(profile?.careerGoal) { mutableStateOf(profile?.careerGoal ?: "") }
    var selectedLang by remember(lang) { mutableStateOf(lang) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        if (profile != null) {
            if (displayName.isBlank()) displayName = profile.displayName
            if (careerGoal.isBlank()) careerGoal = profile.careerGoal
        }
    }

    val favoriteCourses = courses.filter { profile?.favoriteCourseIds?.contains(it.id) == true }
    val initials = displayName.trim().split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "SU" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SkillUpTopHeader(
                title = tr("Student Profile", "स्टूडेंट प्रोफाइल"),
                subtitle = userEmail ?: tr("Synced with Firebase Cloud", "Firebase क्लाउड से सिंक"),
                onToggleLanguage = onToggleLanguage
            )
            if (isSyncingProfile) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = RoyalIndigo
                )
            }
        }

        if (profileState is UiState.Loading) {
            item {
                LoadingStateBox(tr("Loading your profile from cloud...", "क्लाउड से प्रोफाइल लोड हो रही है..."))
            }
        }

        val effectiveError = (profileState as? UiState.Error)?.message ?: profileSyncError
        if (effectiveError != null) {
            item {
                ErrorStateBanner(
                    message = effectiveError,
                    actionLabel = tr("Retry Sync", "दोबारा सिंक"),
                    onAction = onRetrySync,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Identity Header Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .background(Brush.linearGradient(listOf(RoyalIndigo, ElectricViolet)), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName.ifBlank { tr("Skill Up Learner", "स्किल अप लर्नर") },
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isAdmin) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (isAdmin) tr("Admin & Learner", "एडमिन और छात्र") else tr("Student Account", "स्टूडेंट अकाउंट"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAdmin) ElectricViolet else RoyalIndigo,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "${profile?.xp ?: 0} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Admin Dashboard Entry (Only Visible for Verified Admins)
        if (isAdmin) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(onClick = onOpenAdminDashboard)
                        .testTag("open_admin_dashboard_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(ElectricViolet, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, null, tint = Color.White)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Admin Dashboard", "एडमिन डैशबोर्ड"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = tr(
                                    "Manage courses, lessons, quizzes, students & certificates",
                                    "कोर्स, लेसन, क्विज़, छात्र और सर्टिफिकेट मैनेज करें"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = ElectricViolet)
                    }
                }
            }
        }

        // Progress & Certificates Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenCertificates)
                    .testTag("profile_certificates_card"),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Progress & Certificates", "प्रोग्रेस और सर्टिफिकेट"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = tr("View skill mastery and share earned certificates", "अपनी स्किल प्रोग्रेस और सर्टिफिकेट देखें"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null)
                }
            }
        }

        // Editable Profile Form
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
                        text = tr("Edit Learning Profile", "प्रोफाइल संपादित करें"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(tr("Full Name (shown on certificates)", "पूरा नाम (सर्टिफिकेट पर दिखेगा)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )
                    OutlinedTextField(
                        value = careerGoal,
                        onValueChange = { careerGoal = it },
                        label = { Text(tr("Career Goal / Target Skill", "करियर लक्ष्य")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_goal_input")
                    )
                    Text(
                        text = tr("App & AI Language", "ऐप और AI भाषा"),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = selectedLang == AppLanguage.ENGLISH,
                            onClick = { selectedLang = AppLanguage.ENGLISH },
                            label = { Text("English") }
                        )
                        FilterChip(
                            selected = selectedLang == AppLanguage.HINDI,
                            onClick = { selectedLang = AppLanguage.HINDI },
                            label = { Text("सरल हिंदी (Hindi)") }
                        )
                    }
                    Button(
                        onClick = {
                            if (displayName.isNotBlank()) {
                                onSaveProfile(displayName, careerGoal, selectedLang)
                            }
                        },
                        enabled = !isBusy && displayName.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_profile_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.Save, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr("Save Changes", "बदलाव सेव करें"))
                        }
                    }
                }
            }
        }

        // Saved Favorites
        if (favoriteCourses.isNotEmpty()) {
            item {
                Text(
                    text = tr("Saved Favorite Courses", "पसंदीदा कोर्स"),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(favoriteCourses, key = { it.id }) { fav ->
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
                        Icon(Icons.Filled.Favorite, null, tint = Color(0xFFE11D48), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fav.title(lang), style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = fav.categoryEnum().label(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Sign Out Button
        item {
            OutlinedButton(
                onClick = { showSignOutDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("Sign Out", "साइन आउट करें"))
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text(tr("Sign Out?", "क्या आप साइन आउट करना चाहते हैं?")) },
            text = {
                Text(
                    tr(
                        "Your learning progress, daily tasks, and certificates stay safely synced in Firebase Cloud.",
                        "आपकी लर्निंग प्रोग्रेस, दैनिक टास्क और सर्टिफिकेट Firebase क्लाउड में सुरक्षित रहेंगे।"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Text(tr("Sign Out", "साइन आउट"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text(tr("Cancel", "रद्द करें"))
                }
            }
        )
    }
}
