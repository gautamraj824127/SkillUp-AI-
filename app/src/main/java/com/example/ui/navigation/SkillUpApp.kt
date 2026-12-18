package com.example.ui.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.SkillUpRepository
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.model.AiTutorMode
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CertificatesScreen
import com.example.ui.screens.CourseDetailScreen
import com.example.ui.screens.DailyTasksScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearningScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.YouTubeLearningScreen
import com.example.ui.screens.YouTubePlayerScreen
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.SkillUpAiTheme
import com.example.viewmodel.AiTutorViewModel
import com.example.viewmodel.AuthSessionState
import com.example.viewmodel.AuthSessionViewModel
import com.example.viewmodel.SessionTokenDiagnostics
import com.example.viewmodel.SkillUpViewModel
import com.example.viewmodel.YouTubeLearningViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val DASHBOARD = "dashboard"
    const val EXPLORE = "explore"
    const val COURSE_DETAIL = "course_detail/{courseId}"
    const val LEARNING = "learning/{courseId}/{lessonIndex}"
    const val DAILY_TASKS = "daily_tasks"
    const val AI_TUTOR = "ai_tutor"
    const val PROFILE = "profile"
    const val CERTIFICATES = "certificates"
    const val ADMIN = "admin"
    const val YOUTUBE_LEARNING = "youtube_learning/{categoryId}"
    const val YOUTUBE_PLAYER = "youtube_player/{categoryId}/{videoId}"

    fun courseDetailRoute(courseId: String): String = "course_detail/${Uri.encode(courseId)}"
    fun learningRoute(courseId: String, lessonIndex: Int = 0): String =
        "learning/${Uri.encode(courseId)}/$lessonIndex"
    fun youtubeLearningRoute(category: SkillCategory? = null): String =
        "youtube_learning/${Uri.encode((category ?: SkillCategory.DIGITAL_MARKETING).id)}"
    fun youtubePlayerRoute(category: SkillCategory, videoId: String): String =
        "youtube_player/${Uri.encode(category.id)}/${Uri.encode(videoId)}"
}

private data class TopLevelDestination(
    val route: String,
    val labelEn: String,
    val labelHi: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.HOME, "Home", "होम", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopLevelDestination(Routes.EXPLORE, "Explore", "खोजें", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    TopLevelDestination(Routes.DASHBOARD, "Dashboard", "डैशबोर्ड", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    TopLevelDestination(Routes.AI_TUTOR, "AI Tutor", "AI ट्यूटर", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_tutor"),
    TopLevelDestination(Routes.PROFILE, "Profile", "प्रोफाइल", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun SkillUpRoot() {
    val authViewModel: AuthSessionViewModel = viewModel()
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    var unauthLang by rememberSaveable { mutableStateOf(AppLanguage.ENGLISH) }

    when (val state = authState) {
        is AuthSessionState.RestoringSession, is AuthSessionState.SigningOut -> {
            val statusTextEn = if (state is AuthSessionState.SigningOut) {
                "Signing out safely..."
            } else {
                "Restoring your session..."
            }
            val statusTextHi = if (state is AuthSessionState.SigningOut) {
                "सुरक्षित रूप से साइन आउट हो रहा है..."
            } else {
                "आपका सेशन लोड हो रहा है..."
            }
            CompositionLocalProvider(LocalAppLanguage provides unauthLang) {
                SkillUpAiTheme(isHindi = unauthLang == AppLanguage.HINDI) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(
                                        Brush.linearGradient(listOf(RoyalIndigo, ElectricViolet)),
                                        RoundedCornerShape(18.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.School,
                                    contentDescription = "Skill Up AI",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            CircularProgressIndicator(color = RoyalIndigo, strokeWidth = 3.dp)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = tr(statusTextEn, statusTextHi),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        is AuthSessionState.SignedOut, is AuthSessionState.SigningIn -> {
            CompositionLocalProvider(LocalAppLanguage provides unauthLang) {
                SkillUpAiTheme(isHindi = unauthLang == AppLanguage.HINDI) {
                    AuthScreen(
                        authState = state,
                        onToggleLanguage = {
                            unauthLang = if (unauthLang == AppLanguage.ENGLISH) {
                                AppLanguage.HINDI
                            } else {
                                AppLanguage.ENGLISH
                            }
                        },
                        onAttemptSilentRestore = authViewModel::attemptSilentRestore,
                        onGoogleSignInClick = authViewModel::signInWithGoogle
                    )
                }
            }
        }

        is AuthSessionState.Authenticated -> {
            val user = state.user
            key(user.uid) {
                AuthenticatedSkillUpShell(
                    currentUserId = user.uid,
                    userDisplayName = user.displayName,
                    userEmail = user.email,
                    onSignOut = { credentialManager -> authViewModel.signOut(credentialManager) },
                    onVerifySessionDiagnostics = authViewModel::verifySessionDiagnostics
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedSkillUpShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    onSignOut: (CredentialManager) -> Unit,
    onVerifySessionDiagnostics: suspend () -> SessionTokenDiagnostics
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SkillUpViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SkillUpViewModel(
                    repository = SkillUpRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName
                )
            }
        }
    )

    val aiViewModel: AiTutorViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer { AiTutorViewModel() }
        }
    )

    val youTubeViewModel: YouTubeLearningViewModel = viewModel(
        key = "yt_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                YouTubeLearningViewModel(app)
            }
        }
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isSyncingProfile by viewModel.isSyncingProfile.collectAsStateWithLifecycle()
    val profileSyncError by viewModel.profileSyncError.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val coursesState by viewModel.coursesState.collectAsStateWithLifecycle()
    val enrollmentsState by viewModel.enrollmentsState.collectAsStateWithLifecycle()
    val dailyTasksState by viewModel.dailyTasksState.collectAsStateWithLifecycle()
    val certificatesState by viewModel.certificatesState.collectAsStateWithLifecycle()
    val activeLessonsState by viewModel.activeLessonsState.collectAsStateWithLifecycle()
    val adminStudentsState by viewModel.adminStudentsState.collectAsStateWithLifecycle()
    val adminCertsState by viewModel.adminCertificatesState.collectAsStateWithLifecycle()
    val aiUiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    val youTubePlaylistsState by youTubeViewModel.playlistsState.collectAsStateWithLifecycle()
    val youTubeProgressMap by youTubeViewModel.progressState.collectAsStateWithLifecycle()
    val youTubeRefreshStatus by youTubeViewModel.refreshStatus.collectAsStateWithLifecycle()
    val youTubeStatusMessage by youTubeViewModel.statusMessage.collectAsStateWithLifecycle()
    val youTubeErrorMessage by youTubeViewModel.errorMessage.collectAsStateWithLifecycle()
    val isCheckingProxyHealth by youTubeViewModel.isCheckingProxyHealth.collectAsStateWithLifecycle()
    val proxyHealthResult by youTubeViewModel.proxyHealthResult.collectAsStateWithLifecycle()

    var sessionDiagnostics by remember { mutableStateOf<SessionTokenDiagnostics?>(null) }
    var isCheckingAuthSession by remember { mutableStateOf(false) }

    LaunchedEffect(currentUserId, isAdmin) {
        youTubeViewModel.bindUser(currentUserId, isAdmin)
    }

    val profile = (profileState as? UiState.Success)?.data
    val courses = (coursesState as? UiState.Success)?.data ?: emptyList()
    val enrollments = (enrollmentsState as? UiState.Success)?.data ?: emptyList()
    val certificates = (certificatesState as? UiState.Success)?.data ?: emptyList()
    val favoriteIds = profile?.favoriteCourseIds ?: emptyList()

    var pendingAiRequest by remember { mutableStateOf<Pair<String, AiTutorMode>?>(null) }
    var selectedExploreCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedExploreCategory = selectedExploreCategoryId?.let { SkillCategory.fromId(it) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(youTubeStatusMessage) {
        val msg = youTubeStatusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            youTubeViewModel.clearStatusMessage()
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openAiWithPrompt(prompt: String?, mode: AiTutorMode = AiTutorMode.HINDI_EXPLAINER) {
        if (prompt != null) {
            pendingAiRequest = prompt to mode
        } else {
            aiViewModel.selectMode(mode)
        }
        navigateTopLevel(Routes.AI_TUTOR)
    }

    fun openExploreWithCategory(category: SkillCategory?) {
        selectedExploreCategoryId = category?.id
        navigateTopLevel(Routes.EXPLORE)
    }

    CompositionLocalProvider(LocalAppLanguage provides language) {
        SkillUpAiTheme(isHindi = language == AppLanguage.HINDI) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 680.dp
                val showTopNav = topLevelDestinations.any { currentRoute.startsWith(it.route) }

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail && showTopNav) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentRoute.startsWith(dest.route)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = tr(dest.labelEn, dest.labelHi)
                                            )
                                        },
                                        label = { Text(tr(dest.labelEn, dest.labelHi), maxLines = 1) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        if (useNavRail && showTopNav) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentRoute.startsWith(dest.route)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = tr(dest.labelEn, dest.labelHi)
                                            )
                                        },
                                        label = { Text(tr(dest.labelEn, dest.labelHi)) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = Routes.HOME,
                                modifier = Modifier
                                    .widthIn(max = 840.dp)
                                    .fillMaxSize()
                            ) {
                                // Page 1: Home Page
                                composable(Routes.HOME) {
                                    HomeScreen(
                                        profile = profile,
                                        isSyncingProfile = isSyncingProfile,
                                        profileSyncError = profileSyncError,
                                        onRetrySync = viewModel::retrySync,
                                        coursesState = coursesState,
                                        enrollments = enrollments,
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onOpenExplore = { cat -> openExploreWithCategory(cat) },
                                        onOpenCourse = { courseId ->
                                            viewModel.selectCourseForLessons(courseId)
                                            navController.navigate(Routes.courseDetailRoute(courseId))
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onOpenDashboard = { navigateTopLevel(Routes.DASHBOARD) },
                                        onOpenDailyTasks = { navController.navigate(Routes.DAILY_TASKS) },
                                        onOpenAiTutor = { prompt -> openAiWithPrompt(prompt) },
                                        onOpenCertificates = { navController.navigate(Routes.CERTIFICATES) }
                                    )
                                }

                                // Page 3: Student Dashboard
                                composable(Routes.DASHBOARD) {
                                    DashboardScreen(
                                        profile = profile,
                                        isSyncingProfile = isSyncingProfile,
                                        profileSyncError = profileSyncError,
                                        onRetrySync = viewModel::retrySync,
                                        courses = courses,
                                        enrollmentsState = enrollmentsState,
                                        dailyTasksState = dailyTasksState,
                                        certificates = certificates,
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onOpenExplore = { openExploreWithCategory(null) },
                                        onOpenLearning = { courseId ->
                                            viewModel.selectCourseForLessons(courseId)
                                            navController.navigate(Routes.learningRoute(courseId, 0))
                                        },
                                        onOpenCourse = { courseId ->
                                            viewModel.selectCourseForLessons(courseId)
                                            navController.navigate(Routes.courseDetailRoute(courseId))
                                        },
                                        onToggleDailyTask = viewModel::toggleDailyTask,
                                        onOpenDailyTasks = { navController.navigate(Routes.DAILY_TASKS) },
                                        onOpenCertificates = { navController.navigate(Routes.CERTIFICATES) },
                                        onOpenAiDailyPlan = {
                                            val goal = profile?.careerGoal?.ifBlank { "career skills" } ?: "career skills"
                                            openAiWithPrompt(
                                                prompt = "Create a 30-minute daily learning plan for today focused on $goal.",
                                                mode = AiTutorMode.DAILY_PLAN
                                            )
                                        },
                                        youTubePlaylistsState = youTubePlaylistsState,
                                        youTubeProgressMap = youTubeProgressMap,
                                        onOpenYouTubeHub = { category ->
                                            navController.navigate(Routes.youtubeLearningRoute(category))
                                        },
                                        onWatchYouTubeVideo = { category, videoId ->
                                            navController.navigate(Routes.youtubePlayerRoute(category, videoId))
                                        }
                                    )
                                }

                                // Page 4: Explore Skills
                                composable(Routes.EXPLORE) {
                                    ExploreScreen(
                                        selectedCategory = selectedExploreCategory,
                                        onSelectCategory = { cat -> selectedExploreCategoryId = cat?.id },
                                        coursesState = coursesState,
                                        enrollments = enrollments,
                                        favoriteIds = favoriteIds,
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onOpenCourse = { courseId ->
                                            viewModel.selectCourseForLessons(courseId)
                                            navController.navigate(Routes.courseDetailRoute(courseId))
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite
                                    )
                                }

                                // Page 5: Course Details
                                composable(
                                    route = Routes.COURSE_DETAIL,
                                    arguments = listOf(navArgument("courseId") { type = NavType.StringType })
                                ) { entry ->
                                    val courseId = entry.arguments?.getString("courseId").orEmpty()
                                    LaunchedEffect(courseId) {
                                        if (courseId.isNotBlank()) viewModel.selectCourseForLessons(courseId)
                                    }
                                    val course = courses.firstOrNull { it.id == courseId }
                                    val enrollment = enrollments.firstOrNull { it.courseId == courseId }
                                    CourseDetailScreen(
                                        course = course,
                                        lessonsState = activeLessonsState,
                                        enrollment = enrollment,
                                        isFavorite = favoriteIds.contains(courseId),
                                        isBusy = isBusy,
                                        onBack = { navController.popBackStack() },
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onToggleFavorite = { viewModel.toggleFavorite(courseId) },
                                        onEnrollAndStart = {
                                            if (course != null) {
                                                viewModel.enrollInCourse(course) {
                                                    navController.navigate(Routes.learningRoute(course.id, 0))
                                                }
                                            }
                                        },
                                        onStartLearning = { idx ->
                                            navController.navigate(Routes.learningRoute(courseId, idx))
                                        },
                                        onAskAiAboutCourse = { prompt -> openAiWithPrompt(prompt) }
                                    )
                                }

                                // Page 6: Learning Dashboard
                                composable(
                                    route = Routes.LEARNING,
                                    arguments = listOf(
                                        navArgument("courseId") { type = NavType.StringType },
                                        navArgument("lessonIndex") { type = NavType.IntType }
                                    )
                                ) { entry ->
                                    val courseId = entry.arguments?.getString("courseId").orEmpty()
                                    val lessonIdx = entry.arguments?.getInt("lessonIndex") ?: 0
                                    LaunchedEffect(courseId) {
                                        if (courseId.isNotBlank()) viewModel.selectCourseForLessons(courseId)
                                    }
                                    val course = courses.firstOrNull { it.id == courseId }
                                    val enrollment = enrollments.firstOrNull { it.courseId == courseId }
                                    LearningScreen(
                                        course = course,
                                        initialLessonIndex = lessonIdx,
                                        lessonsState = activeLessonsState,
                                        enrollment = enrollment,
                                        isBusy = isBusy,
                                        onBack = { navController.popBackStack() },
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onCompleteLesson = { lessonId, totalLessons, quizScore ->
                                            if (course != null) {
                                                viewModel.completeLesson(course, lessonId, totalLessons, quizScore)
                                            }
                                        },
                                        onAskAiInSimpleHindi = { prompt -> openAiWithPrompt(prompt) },
                                        onOpenCertificates = { navController.navigate(Routes.CERTIFICATES) }
                                    )
                                }

                                // Page 7: Daily Practice Tasks
                                composable(Routes.DAILY_TASKS) {
                                    DailyTasksScreen(
                                        profile = profile,
                                        dailyTasksState = dailyTasksState,
                                        isBusy = isBusy,
                                        onBack = { navController.popBackStack() },
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onToggleTask = viewModel::toggleDailyTask,
                                        onAddTask = viewModel::addDailyTask,
                                        onDeleteTask = viewModel::deleteDailyTask,
                                        onGenerateAiDailyPlan = {
                                            val goal = profile?.careerGoal?.ifBlank { "career skills" } ?: "career skills"
                                            openAiWithPrompt(
                                                prompt = "Create a 30-minute daily learning plan for today focused on $goal.",
                                                mode = AiTutorMode.DAILY_PLAN
                                            )
                                        }
                                    )
                                }

                                // Page 8: AI Learning Assistant
                                composable(Routes.AI_TUTOR) {
                                    AiTutorScreen(
                                        uiState = aiUiState,
                                        prefillRequest = pendingAiRequest,
                                        onConsumePrefill = { pendingAiRequest = null },
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onSelectMode = aiViewModel::selectMode,
                                        onSendPrompt = { prompt, overrideMode ->
                                            aiViewModel.sendPrompt(prompt, language, overrideMode)
                                        },
                                        onRetryLastPrompt = {
                                            aiViewModel.retryLastPrompt(language)
                                        },
                                        onClearChat = aiViewModel::clearChat
                                    )
                                }

                                // Page 9: Student Profile
                                composable(Routes.PROFILE) {
                                    ProfileScreen(
                                        profileState = profileState,
                                        isSyncingProfile = isSyncingProfile,
                                        profileSyncError = profileSyncError,
                                        onRetrySync = viewModel::retrySync,
                                        userEmail = userEmail,
                                        isAdmin = isAdmin,
                                        isBusy = isBusy,
                                        courses = courses,
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onSaveProfile = viewModel::saveProfile,
                                        onOpenCourse = { courseId ->
                                            viewModel.selectCourseForLessons(courseId)
                                            navController.navigate(Routes.courseDetailRoute(courseId))
                                        },
                                        onOpenCertificates = { navController.navigate(Routes.CERTIFICATES) },
                                        onOpenAdminDashboard = { navController.navigate(Routes.ADMIN) },
                                        onSignOut = {
                                            onSignOut(credentialManager)
                                        }
                                    )
                                }

                                // Page 10: Progress & Certificates
                                composable(Routes.CERTIFICATES) {
                                    CertificatesScreen(
                                        enrollments = enrollments,
                                        certificatesState = certificatesState,
                                        onBack = { navController.popBackStack() },
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onOpenExplore = { navigateTopLevel(Routes.EXPLORE) }
                                    )
                                }

                                // Page 11: Admin Dashboard
                                composable(Routes.ADMIN) {
                                    AdminScreen(
                                        isAdmin = isAdmin,
                                        isBusy = isBusy,
                                        coursesState = coursesState,
                                        activeLessonsState = activeLessonsState,
                                        studentsState = adminStudentsState,
                                        certificatesState = adminCertsState,
                                        onSelectCourseForLessons = viewModel::selectCourseForLessons,
                                        onBack = { navController.popBackStack() },
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onSeedCurriculum = viewModel::adminSeedStarterCurriculum,
                                        onSaveCourse = { id, tEn, tHi, cat, dEn, dHi, lvl, inst, dur, pub, lCount ->
                                            viewModel.adminSaveCourse(id, tEn, tHi, cat, dEn, dHi, lvl, inst, dur, pub, lCount)
                                        },
                                        onDeleteCourse = viewModel::adminDeleteCourse,
                                        onSaveLesson = { cid, lid, ord, tEn, tHi, cEn, cHi, mins, mats, qs, pub, total ->
                                            viewModel.adminSaveLesson(cid, lid, ord, tEn, tHi, cEn, cHi, mins, mats, qs, pub, total)
                                        },
                                        onDeleteLesson = viewModel::adminDeleteLesson,
                                        onIssueCertificate = { s, c, score ->
                                            viewModel.adminIssueCertificate(s, c, score)
                                        },
                                        onToggleCertificateStatus = viewModel::adminToggleCertificateStatus,
                                        youTubePlaylistsState = youTubePlaylistsState,
                                        youTubeRefreshStatus = youTubeRefreshStatus,
                                        isBackendProxyConfigured = youTubeViewModel.isBackendProxyConfigured,
                                        configuredProxyUrl = youTubeViewModel.configuredProxyUrlDisplay,
                                        isCheckingProxyHealth = isCheckingProxyHealth,
                                        proxyHealthResult = proxyHealthResult,
                                        sessionDiagnostics = sessionDiagnostics,
                                        isCheckingAuthSession = isCheckingAuthSession,
                                        onRunAuthDiagnostics = {
                                            if (!isCheckingAuthSession) {
                                                scope.launch {
                                                    isCheckingAuthSession = true
                                                    try {
                                                        sessionDiagnostics = onVerifySessionDiagnostics()
                                                    } finally {
                                                        isCheckingAuthSession = false
                                                    }
                                                }
                                            }
                                        },
                                        onRunProxyHealthCheck = youTubeViewModel::runProxyHealthCheck,
                                        onRefreshSkillPlaylist = { category ->
                                            youTubeViewModel.refreshCategoryPlaylist(category, isAdmin)
                                        },
                                        onRefreshAllSevenSkills = {
                                            youTubeViewModel.refreshAllSevenCategories(isAdmin)
                                        }
                                    )
                                }

                                // Page 12: YouTube AI Learning Hub (7 Existing Skills)
                                composable(
                                    route = Routes.YOUTUBE_LEARNING,
                                    arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
                                ) { entry ->
                                    val cat = SkillCategory.fromId(entry.arguments?.getString("categoryId"))
                                    YouTubeLearningScreen(
                                        initialCategory = cat,
                                        isAdmin = isAdmin,
                                        isBackendProxyConfigured = youTubeViewModel.isBackendProxyConfigured,
                                        playlistsState = youTubePlaylistsState,
                                        progressMap = youTubeProgressMap,
                                        refreshStatus = youTubeRefreshStatus,
                                        errorMessage = youTubeErrorMessage,
                                        onClearError = youTubeViewModel::clearErrorMessage,
                                        onRetryLoad = youTubeViewModel::retryObservePlaylists,
                                        onBack = { navController.popBackStack() },
                                        onToggleLanguage = viewModel::toggleLanguage,
                                        onRefreshCategory = { target ->
                                            youTubeViewModel.refreshCategoryPlaylist(target, isAdmin)
                                        },
                                        onRefreshAllSeven = {
                                            youTubeViewModel.refreshAllSevenCategories(isAdmin)
                                        },
                                        onWatchVideo = { targetCat, vid ->
                                            navController.navigate(Routes.youtubePlayerRoute(targetCat, vid))
                                        },
                                        onToggleCompleted = { targetCat, vid ->
                                            youTubeViewModel.toggleVideoCompleted(targetCat, vid)
                                        }
                                    )
                                }

                                // Page 13: Embedded YouTube IFrame Video Player
                                composable(
                                    route = Routes.YOUTUBE_PLAYER,
                                    arguments = listOf(
                                        navArgument("categoryId") { type = NavType.StringType },
                                        navArgument("videoId") { type = NavType.StringType }
                                    )
                                ) { entry ->
                                    val cat = SkillCategory.fromId(entry.arguments?.getString("categoryId"))
                                    val vid = entry.arguments?.getString("videoId").orEmpty()
                                    val playlist = (youTubePlaylistsState as? UiState.Success)?.data?.get(cat)
                                    val progress = youTubeProgressMap[cat]
                                    YouTubePlayerScreen(
                                        category = cat,
                                        videoId = vid,
                                        playlist = playlist,
                                        progress = progress,
                                        onBack = { navController.popBackStack() },
                                        onRecordWatched = { targetCat, targetVid ->
                                            youTubeViewModel.recordVideoWatched(targetCat, targetVid)
                                        },
                                        onToggleCompleted = { targetCat, targetVid ->
                                            youTubeViewModel.toggleVideoCompleted(targetCat, targetVid)
                                        },
                                        onSelectNextVideo = { targetCat, nextVid ->
                                            navController.navigate(Routes.youtubePlayerRoute(targetCat, nextVid)) {
                                                popUpTo(Routes.YOUTUBE_PLAYER) { inclusive = true }
                                            }
                                        },
                                        onExplainInSimpleHindi = { prompt ->
                                            openAiWithPrompt(prompt, AiTutorMode.HINDI_EXPLAINER)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
