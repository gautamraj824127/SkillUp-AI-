package com.example.data.youtube

import android.content.Context
import com.example.R
import com.example.data.SkillUpRepository
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.SkillCategory
import com.example.model.YouTubeSkillPlaylist
import com.example.model.YouTubeSkillProgress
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

class YouTubeFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing YouTube playlists.")
    }

    private fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(SkillUpRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) &&
            user.isEmailVerified
    }

    fun observePlaylists(isAdmin: Boolean): Flow<Map<SkillCategory, YouTubeSkillPlaylist>> = flow {
        val uid = requireUserId()
        val path = "youtubePlaylists"
        val query = if (isAdmin && isCurrentUserBootstrappedAdmin()) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(
                        YouTubeSkillPlaylist::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { it.categoryEnum() }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeUserProgress(userId: String): Flow<Map<SkillCategory, YouTubeSkillProgress>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/youtubeProgress"
        emitAll(
            db.collection("users").document(userId).collection("youtubeProgress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        YouTubeSkillProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associateBy { SkillCategory.fromId(it.categoryId) }
                }
                .catch { error ->
                    logStreamErrorIfStillSignedIn(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveCuratedPlaylist(playlist: YouTubeSkillPlaylist): Result<Unit> {
        val categoryId = playlist.categoryEnum().id
        val path = "youtubePlaylists/$categoryId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("youtubePlaylists").document(categoryId)
            val existing = docRef.get().await()

            val videoMaps = playlist.videos.take(18).map { it.toFirestoreMap() }
            val channels = playlist.featuredChannels
                .map { it.trim().take(100) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(8)

            val commonPayload = mutableMapOf<String, Any>(
                "skillNameEn" to playlist.skillNameEn.trim().ifBlank { playlist.categoryEnum().titleEn }.take(80),
                "skillNameHi" to playlist.skillNameHi.trim().ifBlank { playlist.categoryEnum().titleHi }.take(80),
                "searchQueryUsed" to playlist.searchQueryUsed.trim().ifBlank { playlist.categoryEnum().titleEn }.take(160),
                "sourceScopeNote" to playlist.sourceScopeNote.trim().take(300),
                "published" to true,
                "videoCount" to videoMaps.size.toLong(),
                "beginnerCount" to playlist.beginnerCount.coerceIn(0L, 18L),
                "intermediateCount" to playlist.intermediateCount.coerceIn(0L, 18L),
                "advancedCount" to playlist.advancedCount.coerceIn(0L, 18L),
                "averageAiScore" to playlist.averageAiScore.coerceIn(0L, 100L),
                "featuredChannels" to channels,
                "videos" to videoMaps,
                "refreshedBy" to uid,
                "refreshedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (!existing.exists()) {
                commonPayload["categoryId"] = categoryId
                commonPayload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(commonPayload).await()
            } else {
                docRef.update(commonPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordVideoWatched(
        userId: String,
        category: SkillCategory,
        videoId: String,
        totalVideosCount: Int,
        currentProgress: YouTubeSkillProgress?
    ): Result<Unit> {
        val path = "users/$userId/youtubeProgress/${category.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user progress write refused." }
            val cleanVideoId = videoId.trim().take(32)
            require(cleanVideoId.isNotBlank()) { "Video ID is required." }

            val docRef = db.collection("users").document(userId)
                .collection("youtubeProgress").document(category.id)
            val safeTotal = totalVideosCount.coerceIn(0, 18)
            val completed = currentProgress?.completedVideoIds.orEmpty().distinct().take(50)
            val progressPct = if (safeTotal <= 0) 0L else ((completed.size * 100) / safeTotal).coerceIn(0, 100).toLong()

            if (currentProgress == null) {
                val snap = docRef.get().await()
                if (!snap.exists()) {
                    docRef.set(
                        mapOf(
                            "userId" to userId,
                            "categoryId" to category.id,
                            "completedVideoIds" to completed,
                            "lastWatchedVideoId" to cleanVideoId,
                            "totalVideosCount" to safeTotal.toLong(),
                            "progressPercent" to progressPct,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    return Result.success(Unit)
                }
            }

            docRef.update(
                mapOf(
                    "lastWatchedVideoId" to cleanVideoId,
                    "totalVideosCount" to safeTotal.toLong(),
                    "progressPercent" to progressPct,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleVideoCompleted(
        userId: String,
        category: SkillCategory,
        videoId: String,
        totalVideosCount: Int,
        currentProgress: YouTubeSkillProgress?
    ): Result<Boolean> {
        val path = "users/$userId/youtubeProgress/${category.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user progress write refused." }
            val cleanVideoId = videoId.trim().take(32)
            require(cleanVideoId.isNotBlank()) { "Video ID is required." }

            ensureUserProfileExists(userId)
            val docRef = db.collection("users").document(userId)
                .collection("youtubeProgress").document(category.id)

            val existingSnap = if (currentProgress == null) docRef.get().await() else null
            val existingCompleted = currentProgress?.completedVideoIds
                ?: existingSnap?.toObject(YouTubeSkillProgress::class.java)?.completedVideoIds
                ?: emptyList()

            val newlyCompleted = !existingCompleted.contains(cleanVideoId)
            val updatedCompleted = if (newlyCompleted) {
                (existingCompleted + cleanVideoId).distinct().take(50)
            } else {
                existingCompleted.filterNot { it == cleanVideoId }
            }

            val safeTotal = totalVideosCount.coerceIn(1, 18)
            val progressPct = ((updatedCompleted.size * 100) / safeTotal).coerceIn(0, 100).toLong()

            val batch = db.batch()
            val existsAlready = currentProgress != null || (existingSnap?.exists() == true)
            if (!existsAlready) {
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to userId,
                        "categoryId" to category.id,
                        "completedVideoIds" to updatedCompleted,
                        "lastWatchedVideoId" to cleanVideoId,
                        "totalVideosCount" to safeTotal.toLong(),
                        "progressPercent" to progressPct,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    docRef,
                    mapOf(
                        "completedVideoIds" to updatedCompleted,
                        "lastWatchedVideoId" to cleanVideoId,
                        "totalVideosCount" to safeTotal.toLong(),
                        "progressPercent" to progressPct,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (newlyCompleted) {
                batch.update(
                    db.collection("users").document(userId),
                    mapOf(
                        "xp" to FieldValue.increment(15L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(newlyCompleted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureUserProfileExists(userId: String) {
        val userRef = db.collection("users").document(userId)
        val snap = userRef.get().await()
        if (!snap.exists()) {
            val safeName = (auth.currentUser?.displayName ?: "Skill Up Learner")
                .trim()
                .ifBlank { "Skill Up Learner" }
                .take(60)
            userRef.set(
                mapOf(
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
            ).await()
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
