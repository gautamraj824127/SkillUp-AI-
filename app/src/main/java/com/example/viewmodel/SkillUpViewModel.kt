package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SkillUpRepository
import com.example.i18n.AppLanguage
import com.example.model.Certificate
import com.example.model.Course
import com.example.model.CourseLevel
import com.example.model.DailyTask
import com.example.model.Enrollment
import com.example.model.Lesson
import com.example.model.LessonMaterial
import com.example.model.QuizQuestion
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "SkillUpVM"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class SkillUpViewModel(
    private val repository: SkillUpRepository,
    val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(repository.isCurrentUserBootstrappedAdmin())
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.ENGLISH)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isSyncingProfile = MutableStateFlow(false)
    val isSyncingProfile: StateFlow<Boolean> = _isSyncingProfile.asStateFlow()

    private val _profileSyncError = MutableStateFlow<String?>(null)
    val profileSyncError: StateFlow<String?> = _profileSyncError.asStateFlow()

    private val _selectedCourseIdForLessons = MutableStateFlow<String?>(null)

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .asUiState("Failed to load profile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val coursesState: StateFlow<UiState<List<Course>>> = _isAdmin
        .flatMapLatest { admin -> repository.observeCourses(admin) }
        .asUiState("Failed to load courses")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val enrollmentsState: StateFlow<UiState<List<Enrollment>>> = repository.observeEnrollments(currentUserId)
        .asUiState("Failed to load enrollments")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val dailyTasksState: StateFlow<UiState<List<DailyTask>>> = repository.observeDailyTasks(currentUserId)
        .asUiState("Failed to load daily practice tasks")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val certificatesState: StateFlow<UiState<List<Certificate>>> = repository.observeUserCertificates(currentUserId)
        .asUiState("Failed to load certificates")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val activeLessonsState: StateFlow<UiState<List<Lesson>>> = combine(
        _selectedCourseIdForLessons,
        _isAdmin
    ) { courseId, admin -> courseId to admin }
        .flatMapLatest { (courseId, admin) ->
            if (courseId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeLessons(courseId, admin)
                    .asUiState("Failed to load lessons")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminStudentsState: StateFlow<UiState<List<UserProfile>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin && repository.isCurrentUserBootstrappedAdmin()) {
                repository.observeAllStudentsForAdmin().asUiState("Failed to load students")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminCertificatesState: StateFlow<UiState<List<Certificate>>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin && repository.isCurrentUserBootstrappedAdmin()) {
                repository.observeAllCertificatesForAdmin().asUiState("Failed to load certificates")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    init {
        initializeUserWorkspace()
        viewModelScope.launch {
            userProfileState.collect { state ->
                if (state is UiState.Success && state.data != null) {
                    _language.value = AppLanguage.fromCode(state.data.language)
                    _profileSyncError.value = null
                }
            }
        }
    }

    fun retrySync() {
        initializeUserWorkspace()
    }

    private fun initializeUserWorkspace() {
        viewModelScope.launch {
            _isSyncingProfile.value = true
            _profileSyncError.value = null
            try {
                val admin = repository.checkIsAdmin(currentUserId)
                _isAdmin.value = admin
                val initRes = repository.ensureUserInitialized(currentUserId, initialDisplayName)
                initRes.onFailure { err ->
                    Log.w(VM_TAG, "User profile sync failed", err)
                    _profileSyncError.value = err.localizedMessage
                        ?: "Could not sync your student profile with cloud storage."
                }
                if (admin) {
                    val seedRes = repository.seedStarterCurriculum(forceOverwrite = false)
                    seedRes.onFailure { err ->
                        Log.w(VM_TAG, "Starter curriculum seed failed", err)
                    }
                }
            } finally {
                _isSyncingProfile.value = false
            }
        }
    }

    fun selectCourseForLessons(courseId: String) {
        if (_selectedCourseIdForLessons.value != courseId) {
            _selectedCourseIdForLessons.value = courseId
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
        _language.value = next
        viewModelScope.launch {
            val res = repository.updateLanguage(currentUserId, next.code)
            res.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not save language preference"
            }
        }
    }

    fun saveProfile(displayName: String, careerGoal: String, language: AppLanguage) {
        viewModelScope.launch {
            _isBusy.value = true
            _language.value = language
            val res = repository.updateProfile(currentUserId, displayName, careerGoal, language.code)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { if (language == AppLanguage.HINDI) "प्रोफाइल सफलतापूर्वक सेव हुई" else "Profile updated successfully" },
                onFailure = { it.localizedMessage ?: "Failed to update profile" }
            )
        }
    }

    fun toggleFavorite(courseId: String) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val currentFavs = profile?.favoriteCourseIds ?: emptyList()
        viewModelScope.launch {
            val res = repository.toggleFavoriteCourse(currentUserId, courseId, currentFavs)
            res.onSuccess { added ->
                _statusMessage.value = if (_language.value == AppLanguage.HINDI) {
                    if (added) "पसंदीदा कोर्स में जोड़ा गया" else "पसंदीदा से हटाया गया"
                } else {
                    if (added) "Saved to favorite courses" else "Removed from favorites"
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not update favorites"
            }
        }
    }

    fun enrollInCourse(course: Course, onEnrolled: () -> Unit = {}) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.enrollInCourse(
                userId = currentUserId,
                course = course,
                currentEnrolledCount = profile?.enrolledCoursesCount ?: 0L
            )
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = if (_language.value == AppLanguage.HINDI) {
                    "कोर्स में एनरोलमेंट सफल (+20 XP)"
                } else {
                    "Enrolled in ${course.titleEn} (+20 XP)"
                }
                onEnrolled()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Enrollment failed"
            }
        }
    }

    fun completeLesson(
        course: Course,
        lessonId: String,
        totalLessonsCount: Int,
        quizScorePercent: Int? = null
    ) {
        val enrollments = (enrollmentsState.value as? UiState.Success)?.data ?: emptyList()
        val enrollment = enrollments.firstOrNull { it.courseId == course.id }
        val profile = (userProfileState.value as? UiState.Success)?.data
        val studentName = profile?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.markLessonCompleted(
                userId = currentUserId,
                course = course,
                lessonId = lessonId,
                totalLessonsCount = totalLessonsCount,
                currentEnrollment = enrollment,
                studentName = studentName,
                currentCompletedCoursesCount = profile?.completedCoursesCount ?: 0L,
                quizScorePercent = quizScorePercent
            )
            _isBusy.value = false
            res.onSuccess { earnedCert ->
                _statusMessage.value = when {
                    earnedCert && _language.value == AppLanguage.HINDI ->
                        "बधाई! कोर्स पूरा हुआ और आपका सर्टिफिकेट जारी हो गया!"
                    earnedCert ->
                        "Congratulations! Course completed and your verified certificate is ready!"
                    _language.value == AppLanguage.HINDI ->
                        "लेसन पूरा हुआ (+35 XP)"
                    else ->
                        "Lesson completed (+35 XP)"
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not save progress"
            }
        }
    }

    fun toggleDailyTask(task: DailyTask) {
        viewModelScope.launch {
            val res = repository.toggleDailyTask(currentUserId, task)
            res.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not update task"
            }
        }
    }

    fun addDailyTask(titleEn: String, titleHi: String, category: SkillCategory, xpReward: Int = 20) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addDailyTask(currentUserId, titleEn, titleHi, category, xpReward)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { if (_language.value == AppLanguage.HINDI) "दैनिक टास्क जोड़ा गया" else "Daily practice task added" },
                onFailure = { it.localizedMessage ?: "Could not add task" }
            )
        }
    }

    fun deleteDailyTask(taskId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteDailyTask(currentUserId, taskId)
            _isBusy.value = false
            res.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not delete task"
            }
        }
    }

    // --- Admin Actions ---

    fun adminSeedStarterCurriculum() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.seedStarterCurriculum(forceOverwrite = true)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { count -> "Seeded $count starter courses across all 7 categories." },
                onFailure = { it.localizedMessage ?: "Failed to seed curriculum" }
            )
        }
    }

    fun adminSaveCourse(
        existingCourseId: String?,
        titleEn: String,
        titleHi: String,
        category: SkillCategory,
        descriptionEn: String,
        descriptionHi: String,
        level: CourseLevel,
        instructor: String,
        durationLabel: String,
        published: Boolean,
        existingLessonCount: Long = 0L,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveCourse(
                existingCourseId = existingCourseId,
                titleEn = titleEn,
                titleHi = titleHi,
                category = category,
                descriptionEn = descriptionEn,
                descriptionHi = descriptionHi,
                level = level,
                instructor = instructor,
                durationLabel = durationLabel,
                published = published,
                existingLessonCount = existingLessonCount
            )
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = if (existingCourseId == null) "Course created" else "Course updated"
                onDone()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save course"
            }
        }
    }

    fun adminDeleteCourse(courseId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteCourse(courseId)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Course deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete course" }
            )
        }
    }

    fun adminSaveLesson(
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
        newTotalLessonCount: Int,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveLesson(
                courseId = courseId,
                existingLessonId = existingLessonId,
                orderIndex = orderIndex,
                titleEn = titleEn,
                titleHi = titleHi,
                contentEn = contentEn,
                contentHi = contentHi,
                durationMinutes = durationMinutes,
                materials = materials,
                quizQuestions = quizQuestions,
                published = published,
                newTotalLessonCount = newTotalLessonCount
            )
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = if (existingLessonId == null) "Lesson added" else "Lesson updated"
                onDone()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to save lesson"
            }
        }
    }

    fun adminDeleteLesson(courseId: String, lessonId: String, remainingCount: Int) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteLesson(courseId, lessonId, remainingCount)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Lesson deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete lesson" }
            )
        }
    }

    fun adminIssueCertificate(student: UserProfile, course: Course, scorePercent: Int, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminIssueCertificate(
                targetUserId = student.userId.ifBlank { student.id },
                studentName = student.displayName,
                course = course,
                scorePercent = scorePercent
            )
            _isBusy.value = false
            res.onSuccess {
                _statusMessage.value = "Certificate issued to ${student.displayName}"
                onDone()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to issue certificate"
            }
        }
    }

    fun adminToggleCertificateStatus(cert: Certificate) {
        val nextStatus = if (cert.status == "issued") "revoked" else "issued"
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminUpdateCertificateStatus(cert.id, nextStatus)
            _isBusy.value = false
            _statusMessage.value = res.fold(
                onSuccess = { "Certificate marked as $nextStatus" },
                onFailure = { it.localizedMessage ?: "Failed to update certificate" }
            )
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackError: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(VM_TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
}
