package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.youtube.ProxyHealthCheckResult
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.Certificate
import com.example.model.Course
import com.example.model.CourseLevel
import com.example.model.Lesson
import com.example.model.LessonMaterial
import com.example.model.QuizQuestion
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.YouTubeRefreshStatus
import com.example.model.YouTubeSkillPlaylist
import com.example.ui.components.AdminDiagnosticsTab
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SkillUpTopHeader
import com.example.ui.components.StatTileCard
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalIndigo
import com.example.viewmodel.SessionTokenDiagnostics

/**
 * Page 11: Admin Dashboard (Role-Protected Courses, Lessons/Materials/Quizzes, Students & Certificates CRUD)
 */
@Composable
fun AdminScreen(
    isAdmin: Boolean,
    isBusy: Boolean,
    coursesState: UiState<List<Course>>,
    activeLessonsState: UiState<List<Lesson>>,
    studentsState: UiState<List<UserProfile>>,
    certificatesState: UiState<List<Certificate>>,
    onSelectCourseForLessons: (String) -> Unit,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSeedCurriculum: () -> Unit,
    onSaveCourse: (
        existingId: String?,
        titleEn: String,
        titleHi: String,
        category: SkillCategory,
        descEn: String,
        descHi: String,
        level: CourseLevel,
        instructor: String,
        duration: String,
        published: Boolean,
        existingLessonCount: Long
    ) -> Unit,
    onDeleteCourse: (String) -> Unit,
    onSaveLesson: (
        courseId: String,
        existingLessonId: String?,
        orderIndex: Int,
        titleEn: String,
        titleHi: String,
        contentEn: String,
        contentHi: String,
        durationMinutes: Int,
        materials: List<LessonMaterial>,
        quizQuestions: List<QuizQuestion>,
        published: Boolean,
        newTotalLessonCount: Int
    ) -> Unit,
    onDeleteLesson: (courseId: String, lessonId: String, remainingCount: Int) -> Unit,
    onIssueCertificate: (UserProfile, Course, Int) -> Unit,
    onToggleCertificateStatus: (Certificate) -> Unit,
    youTubePlaylistsState: UiState<Map<SkillCategory, YouTubeSkillPlaylist>> = UiState.Loading,
    youTubeRefreshStatus: YouTubeRefreshStatus = YouTubeRefreshStatus(),
    isBackendProxyConfigured: Boolean = false,
    configuredProxyUrl: String = "Not configured",
    isCheckingProxyHealth: Boolean = false,
    proxyHealthResult: ProxyHealthCheckResult? = null,
    sessionDiagnostics: SessionTokenDiagnostics? = null,
    isCheckingAuthSession: Boolean = false,
    onRunAuthDiagnostics: () -> Unit = {},
    onRunProxyHealthCheck: () -> Unit = {},
    onRefreshSkillPlaylist: (SkillCategory) -> Unit = {},
    onRefreshAllSevenSkills: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingCourse by remember { mutableStateOf<Course?>(null) }
    var showCourseDialog by remember { mutableStateOf(false) }

    var selectedCourseIdForAdminLessons by remember { mutableStateOf<String?>(null) }
    var editingLesson by remember { mutableStateOf<Lesson?>(null) }
    var showLessonDialog by remember { mutableStateOf(false) }

    var showIssueCertDialog by remember { mutableStateOf(false) }

    if (!isAdmin) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            SkillUpTopHeader(
                title = tr("Admin Dashboard", "एडमिन डैशबोर्ड"),
                onBack = onBack,
                onToggleLanguage = onToggleLanguage
            )
            EmptyStateCard(
                icon = Icons.Filled.Lock,
                title = tr("Administrator access required", "एडमिन अनुमति आवश्यक है"),
                subtitle = tr(
                    "This workspace is protected by Firebase RBAC security rules and available only to authorized Skill Up AI administrators.",
                    "यह पैनल Firebase सुरक्षा नियमों से सुरक्षित है और केवल अधिकृत एडमिन के लिए उपलब्ध है।"
                ),
                actionLabel = tr("Go Back", "वापस जाएं"),
                onAction = onBack,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    val courses = (coursesState as? UiState.Success)?.data ?: emptyList()
    val students = (studentsState as? UiState.Success)?.data ?: emptyList()
    val certs = (certificatesState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(courses, selectedTab) {
        if (selectedTab == 1 && selectedCourseIdForAdminLessons == null && courses.isNotEmpty()) {
            selectedCourseIdForAdminLessons = courses.first().id
            onSelectCourseForLessons(courses.first().id)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SkillUpTopHeader(
            title = tr("Admin Dashboard", "एडमिन डैशबोर्ड"),
            subtitle = tr("Live Firestore Management", "लाइव Firestore प्रबंधन"),
            onBack = onBack,
            onToggleLanguage = onToggleLanguage
        )

        // Overview KPIs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTileCard(
                label = tr("Courses", "कोर्स"),
                value = "${courses.size}",
                icon = Icons.Filled.MenuBook,
                accentColor = RoyalIndigo,
                modifier = Modifier.weight(1f)
            )
            StatTileCard(
                label = tr("Students", "छात्र"),
                value = "${students.size}",
                icon = Icons.Filled.Group,
                accentColor = ElectricViolet,
                modifier = Modifier.weight(1f)
            )
            StatTileCard(
                label = tr("Certificates", "सर्टिफिकेट"),
                value = "${certs.size}",
                icon = Icons.Filled.WorkspacePremium,
                accentColor = EmeraldSuccess,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        val tabTitles = listOf(
            tr("Courses", "कोर्स"),
            tr("Lessons & Quiz", "लेसन और क्विज़"),
            tr("Students", "छात्र"),
            tr("Certificates", "सर्टिफिकेट"),
            tr("Diagnostics", "डायग्नोस्टिक्स")
        )
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            tabTitles.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label) },
                    modifier = Modifier.testTag("admin_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> {
                // TAB 1: Courses Manager
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    editingCourse = null
                                    showCourseDialog = true
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_add_course_btn")
                            ) {
                                Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Add Course", "नया कोर्स"))
                            }
                            OutlinedButton(
                                onClick = onSeedCurriculum,
                                enabled = !isBusy,
                                modifier = Modifier.testTag("admin_seed_courses_btn")
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Seed 7 Tracks", "7 कोर्स सीड"))
                            }
                        }
                    }

                    when (coursesState) {
                        is UiState.Loading -> item { LoadingStateBox("Loading courses...") }
                        is UiState.Error -> item { ErrorStateBanner(coursesState.message) }
                        is UiState.Success -> {
                            items(courses, key = { it.id }) { course ->
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(course.title(lang), style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "${course.categoryEnum().label(lang)} • ${course.lessonCount} lessons • ${if (course.published) "Published" else "Draft"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                editingCourse = course
                                                showCourseDialog = true
                                            },
                                            modifier = Modifier.testTag("admin_edit_course_${course.id}")
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit course", tint = RoyalIndigo)
                                        }
                                        IconButton(
                                            onClick = { onDeleteCourse(course.id) },
                                            modifier = Modifier.testTag("admin_delete_course_${course.id}")
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete course", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // TAB 2: Lessons, Materials & Quizzes Manager
                val activeLessons = (activeLessonsState as? UiState.Success)?.data ?: emptyList()
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(tr("Select Course", "कोर्स चुनें"), style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(courses, key = { it.id }) { course ->
                                FilterChip(
                                    selected = selectedCourseIdForAdminLessons == course.id,
                                    onClick = {
                                        selectedCourseIdForAdminLessons = course.id
                                        onSelectCourseForLessons(course.id)
                                    },
                                    label = { Text(course.title(lang)) }
                                )
                            }
                        }
                    }

                    if (selectedCourseIdForAdminLessons != null) {
                        item {
                            Button(
                                onClick = {
                                    editingLesson = null
                                    showLessonDialog = true
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_add_lesson_btn")
                            ) {
                                Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Add Lesson, Material & Quiz", "नया लेसन, सामग्री और क्विज़ जोड़ें"))
                            }
                        }
                    }

                    when (activeLessonsState) {
                        is UiState.Loading -> item { LoadingStateBox("Loading lessons...") }
                        is UiState.Error -> item { ErrorStateBanner(activeLessonsState.message) }
                        is UiState.Success -> {
                            items(activeLessons, key = { it.id }) { lesson ->
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${lesson.orderIndex + 1}. ${lesson.title(lang)}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "${lesson.durationMinutes} min • ${lesson.materials.size} materials • ${lesson.quizQuestions.size} quiz Qs",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = {
                                            editingLesson = lesson
                                            showLessonDialog = true
                                        }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit lesson", tint = RoyalIndigo)
                                        }
                                        IconButton(onClick = {
                                            val cid = selectedCourseIdForAdminLessons ?: return@IconButton
                                            onDeleteLesson(cid, lesson.id, (activeLessons.size - 1).coerceAtLeast(0))
                                        }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete lesson", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // TAB 3: Students & Progress Overview
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (studentsState) {
                        is UiState.Loading -> item { LoadingStateBox("Loading students...") }
                        is UiState.Error -> item { ErrorStateBanner(studentsState.message) }
                        is UiState.Success -> {
                            if (students.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.Group,
                                        title = "No student records yet",
                                        subtitle = "Registered learners will appear here with live XP and progress."
                                    )
                                }
                            } else {
                                items(students, key = { it.id }) { student ->
                                    Card(
                                        shape = MaterialTheme.shapes.medium,
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(student.displayName, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "${student.xp} XP",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = RoyalIndigo
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Goal: ${student.careerGoal.ifBlank { "General Skills" }} • Streak: ${student.streakDays}d",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Enrolled: ${student.enrolledCoursesCount} • Completed: ${student.completedCoursesCount} • Lang: ${student.language.uppercase()}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ElectricViolet
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                // TAB 4: Certificates Manager
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = { showIssueCertDialog = true },
                            enabled = !isBusy && students.isNotEmpty() && courses.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_issue_cert_btn")
                        ) {
                            Icon(Icons.Filled.WorkspacePremium, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Issue Certificate to Student", "छात्र को सर्टिफिकेट जारी करें"))
                        }
                    }

                    when (certificatesState) {
                        is UiState.Loading -> item { LoadingStateBox("Loading certificates...") }
                        is UiState.Error -> item { ErrorStateBanner(certificatesState.message) }
                        is UiState.Success -> {
                            items(certs, key = { it.id }) { cert ->
                                val isIssued = cert.status == "issued"
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cert.studentName, style = MaterialTheme.typography.titleSmall)
                                            Text(cert.courseTitle, style = MaterialTheme.typography.bodySmall, color = RoyalIndigo)
                                            Text(
                                                text = "${cert.verificationCode} • Score ${cert.scorePercent}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isIssued) EmeraldContainer else MaterialTheme.colorScheme.errorContainer
                                        ) {
                                            Text(
                                                text = cert.status.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isIssued) EmeraldSuccess else MaterialTheme.colorScheme.error,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        TextButton(onClick = { onToggleCertificateStatus(cert) }) {
                                            Text(if (isIssued) "Revoke" else "Restore")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // TAB 5: Live Security, Auth & 7-Skill YouTube Proxy Diagnostics
                AdminDiagnosticsTab(
                    youTubePlaylistsState = youTubePlaylistsState,
                    youTubeRefreshStatus = youTubeRefreshStatus,
                    isBackendProxyConfigured = isBackendProxyConfigured,
                    configuredProxyUrl = configuredProxyUrl,
                    isCheckingProxyHealth = isCheckingProxyHealth,
                    proxyHealthResult = proxyHealthResult,
                    sessionDiagnostics = sessionDiagnostics,
                    isCheckingAuthSession = isCheckingAuthSession,
                    onRunAuthDiagnostics = onRunAuthDiagnostics,
                    onRunProxyHealthCheck = onRunProxyHealthCheck,
                    onRefreshSkillPlaylist = onRefreshSkillPlaylist,
                    onRefreshAllSevenSkills = onRefreshAllSevenSkills,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showCourseDialog) {
        CourseEditorDialog(
            initial = editingCourse,
            onDismiss = { showCourseDialog = false },
            onSave = { titleEn, titleHi, cat, descEn, descHi, level, instructor, duration, published ->
                onSaveCourse(
                    editingCourse?.id,
                    titleEn,
                    titleHi,
                    cat,
                    descEn,
                    descHi,
                    level,
                    instructor,
                    duration,
                    published,
                    editingCourse?.lessonCount ?: 0L
                )
                showCourseDialog = false
            }
        )
    }

    if (showLessonDialog && selectedCourseIdForAdminLessons != null) {
        val currentLessons = (activeLessonsState as? UiState.Success)?.data ?: emptyList()
        LessonEditorDialog(
            initial = editingLesson,
            nextOrderIndex = editingLesson?.orderIndex?.toInt() ?: currentLessons.size,
            onDismiss = { showLessonDialog = false },
            onSave = { titleEn, titleHi, contentEn, contentHi, minutes, materials, quizzes, published ->
                val newTotal = if (editingLesson == null) currentLessons.size + 1 else currentLessons.size
                onSaveLesson(
                    selectedCourseIdForAdminLessons!!,
                    editingLesson?.id,
                    editingLesson?.orderIndex?.toInt() ?: currentLessons.size,
                    titleEn,
                    titleHi,
                    contentEn,
                    contentHi,
                    minutes,
                    materials,
                    quizzes,
                    published,
                    newTotal
                )
                showLessonDialog = false
            }
        )
    }

    if (showIssueCertDialog) {
        var pickedStudent by remember { mutableStateOf(students.firstOrNull()) }
        var pickedCourse by remember { mutableStateOf(courses.firstOrNull()) }
        var scoreText by remember { mutableStateOf("92") }

        AlertDialog(
            onDismissRequest = { showIssueCertDialog = false },
            title = { Text("Issue Verified Certificate") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select Student", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(students, key = { it.id }) { s ->
                            FilterChip(
                                selected = pickedStudent?.id == s.id,
                                onClick = { pickedStudent = s },
                                label = { Text(s.displayName) }
                            )
                        }
                    }
                    Text("Select Course", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(courses, key = { it.id }) { c ->
                            FilterChip(
                                selected = pickedCourse?.id == c.id,
                                onClick = { pickedCourse = c },
                                label = { Text(c.titleEn) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = scoreText,
                        onValueChange = { scoreText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Score Percent (0-100)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val s = pickedStudent
                        val c = pickedCourse
                        if (s != null && c != null) {
                            onIssueCertificate(s, c, (scoreText.toIntOrNull() ?: 90).coerceIn(0, 100))
                            showIssueCertDialog = false
                        }
                    }
                ) { Text("Issue") }
            },
            dismissButton = {
                TextButton(onClick = { showIssueCertDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CourseEditorDialog(
    initial: Course?,
    onDismiss: () -> Unit,
    onSave: (
        titleEn: String,
        titleHi: String,
        category: SkillCategory,
        descEn: String,
        descHi: String,
        level: CourseLevel,
        instructor: String,
        duration: String,
        published: Boolean
    ) -> Unit
) {
    var titleEn by remember { mutableStateOf(initial?.titleEn ?: "") }
    var titleHi by remember { mutableStateOf(initial?.titleHi ?: "") }
    var category by remember { mutableStateOf(initial?.categoryEnum() ?: SkillCategory.DIGITAL_MARKETING) }
    var descEn by remember { mutableStateOf(initial?.descriptionEn ?: "") }
    var descHi by remember { mutableStateOf(initial?.descriptionHi ?: "") }
    var level by remember { mutableStateOf(initial?.levelEnum() ?: CourseLevel.BEGINNER) }
    var instructor by remember { mutableStateOf(initial?.instructor ?: "Skill Up Mentor") }
    var duration by remember { mutableStateOf(initial?.durationLabel ?: "3 Weeks") }
    var published by remember { mutableStateOf(initial?.published ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create New Course" else "Edit Course") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it; error = null }, label = { Text("Title (English)*") }, singleLine = true)
                OutlinedTextField(value = titleHi, onValueChange = { titleHi = it }, label = { Text("Title (Hindi)") }, singleLine = true)
                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SkillCategory.entries) { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.titleEn) })
                    }
                }
                Text("Level", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CourseLevel.entries.forEach { lvl ->
                        FilterChip(selected = level == lvl, onClick = { level = lvl }, label = { Text(lvl.labelEn) })
                    }
                }
                OutlinedTextField(value = descEn, onValueChange = { descEn = it; error = null }, label = { Text("Description (English)*") }, minLines = 2)
                OutlinedTextField(value = descHi, onValueChange = { descHi = it }, label = { Text("Description (Hindi)") }, minLines = 2)
                OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text("Instructor") }, singleLine = true)
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Duration (e.g. 4 Weeks)") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Published", modifier = Modifier.weight(1f))
                    Switch(checked = published, onCheckedChange = { published = it })
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (titleEn.trim().length < 2 || descEn.trim().length < 5) {
                        error = "Title (2+ chars) and Description (5+ chars) are required."
                    } else {
                        onSave(titleEn, titleHi, category, descEn, descHi, level, instructor, duration, published)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LessonEditorDialog(
    initial: Lesson?,
    nextOrderIndex: Int,
    onDismiss: () -> Unit,
    onSave: (
        titleEn: String,
        titleHi: String,
        contentEn: String,
        contentHi: String,
        durationMinutes: Int,
        materials: List<LessonMaterial>,
        quizQuestions: List<QuizQuestion>,
        published: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var titleEn by remember { mutableStateOf(initial?.titleEn ?: "") }
    var titleHi by remember { mutableStateOf(initial?.titleHi ?: "") }
    var contentEn by remember { mutableStateOf(initial?.contentEn ?: "") }
    var contentHi by remember { mutableStateOf(initial?.contentHi ?: "") }
    var durationText by remember { mutableStateOf((initial?.durationMinutes ?: 12L).toString()) }
    var materialTitle by remember { mutableStateOf(initial?.materials?.firstOrNull()?.title ?: "") }
    var materialUrl by remember { mutableStateOf(initial?.materials?.firstOrNull()?.url ?: "") }
    var quizQuestion by remember { mutableStateOf(initial?.quizQuestions?.firstOrNull()?.question ?: "") }
    var optA by remember { mutableStateOf(initial?.quizQuestions?.firstOrNull()?.options?.getOrNull(0) ?: "") }
    var optB by remember { mutableStateOf(initial?.quizQuestions?.firstOrNull()?.options?.getOrNull(1) ?: "") }
    var optC by remember { mutableStateOf(initial?.quizQuestions?.firstOrNull()?.options?.getOrNull(2) ?: "") }
    var optD by remember { mutableStateOf(initial?.quizQuestions?.firstOrNull()?.options?.getOrNull(3) ?: "") }
    var published by remember { mutableStateOf(initial?.published ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android SAF document picker for attaching learning material metadata
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var fileName = "Study Material"
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            fileName = cursor.getString(0) ?: fileName
                        }
                    }
            }
            materialTitle = fileName
            materialUrl = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Lesson #${nextOrderIndex + 1}" else "Edit Lesson") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it; error = null }, label = { Text("Lesson Title (EN)*") }, singleLine = true)
                OutlinedTextField(value = titleHi, onValueChange = { titleHi = it }, label = { Text("Lesson Title (Hindi)") }, singleLine = true)
                OutlinedTextField(value = contentEn, onValueChange = { contentEn = it; error = null }, label = { Text("Study Notes (EN)* (10+ chars)") }, minLines = 3)
                OutlinedTextField(value = contentHi, onValueChange = { contentHi = it }, label = { Text("Study Notes (Hindi)") }, minLines = 2)
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Duration Minutes") },
                    singleLine = true
                )
                Text("Learning Material (Link or Document)", style = MaterialTheme.typography.labelLarge)
                OutlinedButton(
                    onClick = { docPicker.launch(arrayOf("application/pdf", "text/*", "image/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AttachFile, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick File (Zero-Permission SAF)")
                }
                OutlinedTextField(value = materialTitle, onValueChange = { materialTitle = it }, label = { Text("Material Title") }, singleLine = true)
                OutlinedTextField(value = materialUrl, onValueChange = { materialUrl = it }, label = { Text("Material URL / URI") }, singleLine = true)

                Text("Lesson Quiz Question (Option A = Correct)", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(value = quizQuestion, onValueChange = { quizQuestion = it }, label = { Text("Question") }, singleLine = true)
                OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option A (Correct)") }, singleLine = true)
                OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option B") }, singleLine = true)
                OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option C") }, singleLine = true)
                OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option D") }, singleLine = true)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Published", modifier = Modifier.weight(1f))
                    Switch(checked = published, onCheckedChange = { published = it })
                }
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (titleEn.trim().length < 2 || contentEn.trim().length < 10) {
                        error = "Lesson title (2+ chars) and notes (10+ chars) are required."
                    } else {
                        val existingExtraMaterials = initial?.materials?.drop(1).orEmpty()
                        val mats = if (materialTitle.isNotBlank() && materialUrl.isNotBlank()) {
                            val firstType = initial?.materials?.firstOrNull()?.type ?: "RESOURCE"
                            listOf(LessonMaterial(materialTitle.trim(), firstType, materialUrl.trim())) + existingExtraMaterials
                        } else existingExtraMaterials

                        val existingExtraQuizzes = initial?.quizQuestions?.drop(1).orEmpty()
                        val quizzes = if (quizQuestion.isNotBlank() && optA.isNotBlank() && optB.isNotBlank()) {
                            val opts = listOf(optA, optB, optC, optD).map { it.trim() }.filter { it.isNotEmpty() }
                            val firstCorrectIdx = (initial?.quizQuestions?.firstOrNull()?.correctIndex ?: 0L)
                                .coerceIn(0L, (opts.lastIndex).toLong())
                            val firstExplanation = initial?.quizQuestions?.firstOrNull()?.explanation
                                ?.takeIf { it.isNotBlank() }
                                ?: "Correct answer: ${opts.getOrNull(firstCorrectIdx.toInt()) ?: optA.trim()}"
                            listOf(
                                QuizQuestion(
                                    question = quizQuestion.trim(),
                                    options = opts,
                                    correctIndex = firstCorrectIdx,
                                    explanation = firstExplanation
                                )
                            ) + existingExtraQuizzes
                        } else existingExtraQuizzes
                        onSave(
                            titleEn,
                            titleHi,
                            contentEn,
                            contentHi,
                            (durationText.toIntOrNull() ?: 12).coerceIn(1, 180),
                            mats,
                            quizzes,
                            published
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalIndigo)
            ) { Text("Save Lesson") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
