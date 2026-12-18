package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.ui.components.ErrorStateBanner
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoDark
import com.example.viewmodel.AuthSessionState

/**
 * Page 2: Student Registration & Login (Google Sign-In via Jetpack Credential Manager)
 * Driven exclusively by lifecycle-safe AuthSessionViewModel so signup/login coroutines
 * are never cancelled by Activity rotation or Google picker recomposition.
 */
@Composable
fun AuthScreen(
    authState: AuthSessionState,
    onToggleLanguage: () -> Unit,
    onAttemptSilentRestore: (android.content.Context, CredentialManager) -> Unit,
    onGoogleSignInClick: (android.content.Context, CredentialManager) -> Unit
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val lang = LocalAppLanguage.current

    val isSigningIn = authState is AuthSessionState.SigningIn
    val signedOutState = authState as? AuthSessionState.SignedOut
    val isCheckingSession = signedOutState?.isCheckingSilentRestore == true
    val errorMessage = signedOutState?.errorMessage
    val explicitlySignedOut = signedOutState?.explicitlySignedOut == true

    LaunchedEffect(explicitlySignedOut) {
        if (!explicitlySignedOut) {
            onAttemptSilentRestore(context, credentialManager)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                Brush.linearGradient(listOf(RoyalIndigo, ElectricViolet)),
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.School,
                            contentDescription = "Skill Up AI",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Skill Up AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Surface(
                    onClick = onToggleLanguage,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("auth_language_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Translate,
                            contentDescription = tr("Switch language", "भाषा बदलें"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (lang == AppLanguage.ENGLISH) "हिंदी" else "English",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Card(
                shape = MaterialTheme.shapes.extraLarge,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_learning_1796211199979),
                        contentDescription = tr("Skill Up AI learning academy", "स्किल अप AI लर्निंग प्लेटफॉर्म"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    )
                    Column(modifier = Modifier.padding(20.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tr("AI-Powered Career Learning", "AI से करियर स्किल सीखें"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = tr(
                                "Build job-ready skills in English & simple Hindi",
                                "अंग्रेजी और सरल हिंदी में जॉब-रेडी स्किल्स सीखें"
                            ),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = tr(
                                "Master 7 practical career tracks with interactive lessons, daily practice, verified certificates, and a personal Gemini AI tutor.",
                                "इंटरैक्टिव लेसन, दैनिक अभ्यास, सर्टिफिकेट और पर्सनल AI ट्यूटर के साथ 7 करियर स्किल्स सीखें।"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(18.dp))

                        AuthFeatureBullet(
                            icon = Icons.Filled.CheckCircle,
                            text = tr("7 Career Categories & Interactive Quizzes", "7 करियर कैटेगरी और इंटरैक्टिव क्विज़")
                        )
                        Spacer(Modifier.height(8.dp))
                        AuthFeatureBullet(
                            icon = Icons.Filled.AutoAwesome,
                            text = tr("AI Tutor that explains topics in simple Hindi", "कठिन विषय सरल हिंदी में समझाने वाला AI ट्यूटर")
                        )
                        Spacer(Modifier.height(8.dp))
                        AuthFeatureBullet(
                            icon = Icons.Filled.Verified,
                            text = tr("Cloud progress sync & verifiable certificates", "क्लाउड प्रोग्रेस सिंक और वेरिफाइड सर्टिफिकेट")
                        )

                        if (errorMessage != null) {
                            Spacer(Modifier.height(16.dp))
                            ErrorStateBanner(message = errorMessage)
                        }

                        Spacer(Modifier.height(22.dp))

                        Button(
                            onClick = { onGoogleSignInClick(context, credentialManager) },
                            enabled = !isSigningIn,
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalIndigo,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("google_sign_in_button")
                        ) {
                            if (isSigningIn || isCheckingSession) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    if (isSigningIn) {
                                        tr("Signing in...", "साइन इन हो रहा है...")
                                    } else {
                                        tr("Checking Google session...", "सेशन जांचा जा रहा है...")
                                    }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "G",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = RoyalIndigoDark
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = tr("Continue with Google", "Google से साइन इन / रजिस्टर करें"),
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = tr(
                                "New students are automatically registered with secure Firebase cloud sync.",
                                "नए छात्रों का अकाउंट Firebase क्लाउड सिंक के साथ अपने आप बन जाता है।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureBullet(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
