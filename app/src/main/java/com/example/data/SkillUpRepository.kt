package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.Certificate
import com.example.model.Course
import com.example.model.CourseLevel
import com.example.model.DailyTask
import com.example.model.Enrollment
import com.example.model.Lesson
import com.example.model.LessonMaterial
import com.example.model.QuizQuestion
import com.example.model.SkillCategory
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class SkillUpRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "gautam824127000@gmail.com"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    suspend fun checkIsAdmin(userId: String): Boolean {
        if (isCurrentUserBootstrappedAdmin()) return true
        return try {
            val snap = db.collection("admins").document(userId).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$userId")
            false
        }
    }

    // --- Courses & Lessons Observation ---

    fun observeCourses(isAdmin: Boolean): Flow<List<Course>> = flow {
        val uid = requireUserId()
        val path = "courses"
        val query = if (isAdmin && isCurrentUserBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.titleEn.lowercase(Locale.US) }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeLessons(courseId: String, isAdmin: Boolean): Flow<List<Lesson>> = flow {
        val uid = requireUserId()
        val path = "courses/$courseId/lessons"
        val baseRef = db.collection("courses").document(courseId).collection("lessons")
        val query = if (isAdmin && isCurrentUserBootstrappedAdmin()) {
            baseRef
        } else {
            baseRef.whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Lesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.orderIndex }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    // --- User Profile, Enrollments, Daily Tasks, Certificates Observation ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeEnrollments(userId: String): Flow<List<Enrollment>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/enrollments"
        emitAll(
            db.collection("users").document(userId).collection("enrollments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Enrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeDailyTasks(userId: String): Flow<List<DailyTask>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/dailyTasks"
        emitAll(
            db.collection("users").document(userId).collection("dailyTasks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DailyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<DailyTask> { it.completed }.thenBy { it.titleEn })
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeUserCertificates(userId: String): Flow<List<Certificate>> = flow {
        val uid = requireUserId()
        val path = "certificates"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Certificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    // --- Admin Observation Flows ---

    fun observeAllStudentsForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.xp }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllCertificatesForAdmin(): Flow<List<Certificate>> = flow {
        val uid = requireUserId()
        val path = "certificates"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Certificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    // --- Bootstrap User Profile, Daily Tasks & Admin Starter Curriculum ---

    suspend fun ensureUserInitialized(
        userId: String,
        fallbackName: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Authenticated user mismatch" }
            val userRef = db.collection("users").document(userId)
            ensureUserProfileDocumentExists(userId, fallbackName)

            // Ensure starter daily tasks exist if empty
            val tasksRef = userRef.collection("dailyTasks")
            val existingTasks = tasksRef.limit(1).get().await()
            if (existingTasks.isEmpty) {
                val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val batch = db.batch()
                CurriculumSeeder.starterDailyTasks.forEach { task ->
                    val docRef = tasksRef.document(task.id)
                    batch.set(
                        docRef,
                        mapOf(
                            "userId" to userId,
                            "titleEn" to task.titleEn,
                            "titleHi" to task.titleHi,
                            "category" to task.category.id,
                            "xpReward" to task.xpReward.toLong(),
                            "dateKey" to todayKey,
                            "completed" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureUserProfileDocumentExists(
        userId: String,
        fallbackName: String = auth.currentUser?.displayName ?: "Skill Up Learner"
    ) {
        val userRef = db.collection("users").document(userId)
        val snap = userRef.get().await()
        if (!snap.exists()) {
            val safeName = fallbackName.trim().ifBlank { "Skill Up Learner" }.take(60)
            val profilePayload = mapOf(
                "userId" to userId,
                "displayName" to safeName,
                "careerGoal" to "Practical Digital & AI Skills",
                "language" to "en",
                "xp" to 50L,
                "streakDays" to 1L,
                "favoriteCourseIds" to emptyList<String>(),
                "enrolledCoursesCount" to 0L,
                "completedCoursesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(profilePayload).await()
        }
    }

    suspend fun seedStarterCurriculum(forceOverwrite: Boolean = false): Result<Int> {
        val path = "courses"
        return try {
            val uid = requireUserId()
            if (!forceOverwrite) {
                val existing = db.collection("courses").limit(1).get().await()
                if (!existing.isEmpty) return Result.success(0)
            }
            var seededCount = 0
            for (course in CurriculumSeeder.starterCourses) {
                val courseRef = db.collection("courses").document(course.id)
                val existingCourse = courseRef.get().await()
                if (!existingCourse.exists() || forceOverwrite) {
                    val batch = db.batch()
                    batch.set(
                        courseRef,
                        mapOf(
                            "titleEn" to course.titleEn,
                            "titleHi" to course.titleHi,
                            "category" to course.category.id,
                            "descriptionEn" to course.descriptionEn,
                            "descriptionHi" to course.descriptionHi,
                            "level" to course.level.id,
                            "instructor" to course.instructor,
                            "durationLabel" to course.durationLabel,
                            "thumbnailKey" to course.category.thumbnailKey,
                            "rating" to course.rating,
                            "lessonCount" to course.lessons.size.toLong(),
                            "published" to true,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    course.lessons.forEach { lesson ->
                        val lessonRef = courseRef.collection("lessons").document(lesson.id)
                        batch.set(
                            lessonRef,
                            mapOf(
                                "courseId" to course.id,
                                "orderIndex" to lesson.orderIndex.toLong(),
                                "titleEn" to lesson.titleEn,
                                "titleHi" to lesson.titleHi,
                                "contentEn" to lesson.contentEn,
                                "contentHi" to lesson.contentHi,
                                "durationMinutes" to lesson.durationMinutes.toLong(),
                                "materials" to lesson.materials.map { mat ->
                                    mapOf("title" to mat.title, "type" to mat.type, "url" to mat.url)
                                },
                                "quizQuestions" to lesson.quizQuestions.map { q ->
                                    mapOf(
                                        "question" to q.question,
                                        "options" to q.options,
                                        "correctIndex" to q.correctIndex,
                                        "explanation" to q.explanation
                                    )
                                },
                                "published" to true,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                    seededCount++
                }
            }
            Result.success(seededCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Student Mutations ---

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        careerGoal: String,
        languageCode: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user profile write refused." }
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            val cleanGoal = careerGoal.trim().take(120)
            val safeLang = if (languageCode == "hi") "hi" else "en"
            ensureUserProfileDocumentExists(userId, cleanName)
            db.collection("users").document(userId).update(
                mapOf(
                    "displayName" to cleanName,
                    "careerGoal" to cleanGoal,
                    "language" to safeLang,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(userId: String, languageCode: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLang = if (languageCode == "hi") "hi" else "en"
            ensureUserProfileDocumentExists(userId)
            db.collection("users").document(userId).update(
                mapOf(
                    "language" to safeLang,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavoriteCourse(
        userId: String,
        courseId: String,
        currentFavorites: List<String>
    ): Result<Boolean> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val isNowFavorite = !currentFavorites.contains(courseId)
            val updatedList = if (isNowFavorite) {
                (currentFavorites + courseId).distinct().take(50)
            } else {
                currentFavorites.filterNot { it == courseId }
            }
            ensureUserProfileDocumentExists(userId)
            db.collection("users").document(userId).update(
                mapOf(
                    "favoriteCourseIds" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(isNowFavorite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun enrollInCourse(
        userId: String,
        course: Course,
        currentEnrolledCount: Long
    ): Result<Unit> {
        val path = "users/$userId/enrollments/${course.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(course.id.isNotBlank()) { "Course ID is required." }
            ensureUserProfileDocumentExists(userId)
            val enrollRef = db.collection("users").document(userId)
                .collection("enrollments").document(course.id)
            val existing = enrollRef.get().await()
            if (!existing.exists()) {
                val batch = db.batch()
                batch.set(
                    enrollRef,
                    mapOf(
                        "userId" to userId,
                        "courseId" to course.id,
                        "courseTitle" to course.titleEn.take(120),
                        "courseCategory" to course.category,
                        "completedLessonIds" to emptyList<String>(),
                        "progressPercent" to 0L,
                        "quizBestScore" to 0L,
                        "status" to "active",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("users").document(userId),
                    mapOf(
                        "enrolledCoursesCount" to (currentEnrolledCount + 1L).coerceAtMost(200L),
                        "xp" to FieldValue.increment(20L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markLessonCompleted(
        userId: String,
        course: Course,
        lessonId: String,
        totalLessonsCount: Int,
        currentEnrollment: Enrollment?,
        studentName: String,
        currentCompletedCoursesCount: Long,
        quizScorePercent: Int? = null
    ): Result<Boolean> {
        val path = "users/$userId/enrollments/${course.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            ensureUserProfileDocumentExists(userId, studentName)
            val enrollRef = db.collection("users").document(userId)
                .collection("enrollments").document(course.id)

            val existingLessons = currentEnrollment?.completedLessonIds ?: emptyList()
            val updatedLessons = (existingLessons + lessonId).distinct().take(100)
            val denom = totalLessonsCount.coerceAtLeast(1)
            val progress = ((updatedLessons.size * 100) / denom).coerceIn(0, 100).toLong()
            val bestQuiz = maxOf(
                currentEnrollment?.quizBestScore ?: 0L,
                (quizScorePercent ?: 0).toLong()
            ).coerceIn(0L, 100L)
            val isCompleted = progress >= 100L || currentEnrollment?.status == "completed"
            val newStatus = if (isCompleted) "completed" else "active"
            val newlyCompletedCourse = isCompleted && currentEnrollment?.status != "completed"

            val batch = db.batch()
            if (currentEnrollment == null) {
                batch.set(
                    enrollRef,
                    mapOf(
                        "userId" to userId,
                        "courseId" to course.id,
                        "courseTitle" to course.titleEn.take(120),
                        "courseCategory" to course.category,
                        "completedLessonIds" to updatedLessons,
                        "progressPercent" to progress,
                        "quizBestScore" to bestQuiz,
                        "status" to newStatus,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    enrollRef,
                    mapOf(
                        "completedLessonIds" to updatedLessons,
                        "progressPercent" to progress,
                        "quizBestScore" to bestQuiz,
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val xpGain = if (existingLessons.contains(lessonId)) 10L else 35L
            val userUpdates = mutableMapOf<String, Any>(
                "xp" to FieldValue.increment(xpGain),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (currentEnrollment == null) {
                userUpdates["enrolledCoursesCount"] = FieldValue.increment(1L)
            }
            if (newlyCompletedCourse) {
                userUpdates["completedCoursesCount"] = (currentCompletedCoursesCount + 1L).coerceAtMost(200L)
            }
            batch.update(db.collection("users").document(userId), userUpdates)

            // Auto-issue verifiable certificate when course reaches 100% completion
            if (newlyCompletedCourse) {
                val certId = "cert_${userId.take(12)}_${course.id.take(24)}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val certRef = db.collection("certificates").document(certId)
                val codeSuffix = UUID.randomUUID().toString().take(6).uppercase(Locale.US)
                batch.set(
                    certRef,
                    mapOf(
                        "userId" to userId,
                        "studentName" to studentName.trim().ifBlank { "Skill Up Learner" }.take(80),
                        "courseId" to course.id,
                        "courseTitle" to course.titleEn.take(120),
                        "scorePercent" to bestQuiz.coerceAtLeast(80L),
                        "verificationCode" to "SUA-2026-$codeSuffix",
                        "status" to "issued",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(newlyCompletedCourse)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDailyTask(userId: String, task: DailyTask): Result<Unit> {
        val path = "users/$userId/dailyTasks/${task.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val newDone = !task.completed
            val batch = db.batch()
            batch.update(
                db.collection("users").document(userId).collection("dailyTasks").document(task.id),
                mapOf(
                    "completed" to newDone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (newDone) {
                ensureUserProfileDocumentExists(userId)
                batch.update(
                    db.collection("users").document(userId),
                    mapOf(
                        "xp" to FieldValue.increment(task.xpReward),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addDailyTask(
        userId: String,
        titleEn: String,
        titleHi: String,
        category: SkillCategory,
        xpReward: Int = 20
    ): Result<Unit> {
        val taskId = "task_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/$userId/dailyTasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanEn = titleEn.trim().take(160)
            require(cleanEn.length >= 2) { "Task title must be at least 2 characters." }
            val cleanHi = titleHi.trim().ifBlank { cleanEn }.take(160)
            val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            db.collection("users").document(userId).collection("dailyTasks").document(taskId)
                .set(
                    mapOf(
                        "userId" to userId,
                        "titleEn" to cleanEn,
                        "titleHi" to cleanHi,
                        "category" to category.id,
                        "xpReward" to xpReward.coerceIn(5, 500).toLong(),
                        "dateKey" to todayKey,
                        "completed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyTask(userId: String, taskId: String): Result<Unit> {
        val path = "users/$userId/dailyTasks/$taskId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(userId).collection("dailyTasks").document(taskId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Admin Mutations (Courses, Lessons, Materials, Quizzes, Certificates) ---

    suspend fun saveCourse(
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
        existingLessonCount: Long = 0L
    ): Result<String> {
        val courseId = existingCourseId?.takeIf { it.isNotBlank() }
            ?: "course_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "courses/$courseId"
        return try {
            val uid = requireUserId()
            val cleanEn = titleEn.trim().take(120)
            val cleanHi = titleHi.trim().ifBlank { cleanEn }.take(120)
            val cleanDescEn = descriptionEn.trim().take(1000)
            val cleanDescHi = descriptionHi.trim().ifBlank { cleanDescEn }.take(1000)
            val cleanInstructor = instructor.trim().ifBlank { "Skill Up Mentor" }.take(80)
            val cleanDuration = durationLabel.trim().ifBlank { "3 Weeks" }.take(40)
            require(cleanEn.length >= 2) { "Course title must be at least 2 characters." }
            require(cleanDescEn.length >= 5) { "Course description must be at least 5 characters." }

            val ref = db.collection("courses").document(courseId)
            if (existingCourseId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "titleEn" to cleanEn,
                        "titleHi" to cleanHi,
                        "category" to category.id,
                        "descriptionEn" to cleanDescEn,
                        "descriptionHi" to cleanDescHi,
                        "level" to level.id,
                        "instructor" to cleanInstructor,
                        "durationLabel" to cleanDuration,
                        "thumbnailKey" to category.thumbnailKey,
                        "rating" to 4.8,
                        "lessonCount" to existingLessonCount,
                        "published" to published,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "titleEn" to cleanEn,
                        "titleHi" to cleanHi,
                        "category" to category.id,
                        "descriptionEn" to cleanDescEn,
                        "descriptionHi" to cleanDescHi,
                        "level" to level.id,
                        "instructor" to cleanInstructor,
                        "durationLabel" to cleanDuration,
                        "thumbnailKey" to category.thumbnailKey,
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(courseId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCourse(courseId: String): Result<Unit> {
        val path = "courses/$courseId"
        return try {
            requireUserId()
            db.collection("courses").document(courseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLesson(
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
    ): Result<String> {
        val lessonId = existingLessonId?.takeIf { it.isNotBlank() }
            ?: "lesson_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val path = "courses/$courseId/lessons/$lessonId"
        return try {
            requireUserId()
            val cleanEn = titleEn.trim().take(120)
            val cleanHi = titleHi.trim().ifBlank { cleanEn }.take(120)
            val cleanContentEn = contentEn.trim().take(8000)
            val cleanContentHi = contentHi.trim().ifBlank { cleanContentEn }.take(8000)
            require(cleanEn.length >= 2) { "Lesson title must be at least 2 characters." }
            require(cleanContentEn.length >= 10) { "Lesson notes must be at least 10 characters." }

            val materialsMaps = materials.take(10).map { m ->
                mapOf("title" to m.title.take(120), "type" to m.type.take(24), "url" to m.url.take(500))
            }
            val quizMaps = quizQuestions.take(10).map { q ->
                mapOf(
                    "question" to q.question.take(300),
                    "options" to q.options.take(4),
                    "correctIndex" to q.correctIndex.coerceIn(0L, 3L),
                    "explanation" to q.explanation.take(400)
                )
            }

            val courseRef = db.collection("courses").document(courseId)
            val lessonRef = courseRef.collection("lessons").document(lessonId)
            val batch = db.batch()
            if (existingLessonId.isNullOrBlank()) {
                batch.set(
                    lessonRef,
                    mapOf(
                        "courseId" to courseId,
                        "orderIndex" to orderIndex.coerceIn(0, 200).toLong(),
                        "titleEn" to cleanEn,
                        "titleHi" to cleanHi,
                        "contentEn" to cleanContentEn,
                        "contentHi" to cleanContentHi,
                        "durationMinutes" to durationMinutes.coerceIn(1, 180).toLong(),
                        "materials" to materialsMaps,
                        "quizQuestions" to quizMaps,
                        "published" to published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    courseRef,
                    mapOf(
                        "lessonCount" to newTotalLessonCount.coerceIn(0, 100).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    lessonRef,
                    mapOf(
                        "orderIndex" to orderIndex.coerceIn(0, 200).toLong(),
                        "titleEn" to cleanEn,
                        "titleHi" to cleanHi,
                        "contentEn" to cleanContentEn,
                        "contentHi" to cleanContentHi,
                        "durationMinutes" to durationMinutes.coerceIn(1, 180).toLong(),
                        "materials" to materialsMaps,
                        "quizQuestions" to quizMaps,
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(lessonId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLesson(courseId: String, lessonId: String, remainingCount: Int): Result<Unit> {
        val path = "courses/$courseId/lessons/$lessonId"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("courses").document(courseId).collection("lessons").document(lessonId))
            batch.update(
                db.collection("courses").document(courseId),
                mapOf(
                    "lessonCount" to remainingCount.coerceIn(0, 100).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminIssueCertificate(
        targetUserId: String,
        studentName: String,
        course: Course,
        scorePercent: Int
    ): Result<Unit> {
        val certId = "cert_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "certificates/$certId"
        return try {
            requireUserId()
            val codeSuffix = UUID.randomUUID().toString().take(6).uppercase(Locale.US)
            db.collection("certificates").document(certId).set(
                mapOf(
                    "userId" to targetUserId.trim().take(128),
                    "studentName" to studentName.trim().ifBlank { "Student" }.take(80),
                    "courseId" to course.id,
                    "courseTitle" to course.titleEn.take(120),
                    "scorePercent" to scorePercent.coerceIn(0, 100).toLong(),
                    "verificationCode" to "SUA-2026-$codeSuffix",
                    "status" to "issued",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateCertificateStatus(certificateId: String, newStatus: String): Result<Unit> {
        val path = "certificates/$certificateId"
        return try {
            requireUserId()
            val safeStatus = if (newStatus == "revoked") "revoked" else "issued"
            db.collection("certificates").document(certificateId).update(
                mapOf(
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfStillSignedIn(
        error: Throwable,
        expectedUid: String,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
