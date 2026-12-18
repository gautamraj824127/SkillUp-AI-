package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.youtube.ProxyHealthCheckResult
import com.example.data.youtube.YouTubeAiAnalyzer
import com.example.data.youtube.YouTubeApiException
import com.example.data.youtube.YouTubeDataClient
import com.example.data.youtube.YouTubeFirestoreRepository
import com.example.model.PlaylistRefreshStage
import com.example.model.SkillCategory
import com.example.model.UiState
import com.example.model.YouTubeRefreshStatus
import com.example.model.YouTubeSkillPlaylist
import com.example.model.YouTubeSkillProgress
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private const val TAG = "YouTubeLearningVM"

class YouTubeLearningViewModel(application: Application) : AndroidViewModel(application) {

    private val firestoreRepository = YouTubeFirestoreRepository(application.applicationContext)
    private val youTubeDataClient = YouTubeDataClient()
    private val aiAnalyzer = YouTubeAiAnalyzer()

    private val _playlistsState =
        MutableStateFlow<UiState<Map<SkillCategory, YouTubeSkillPlaylist>>>(UiState.Loading)
    val playlistsState: StateFlow<UiState<Map<SkillCategory, YouTubeSkillPlaylist>>> =
        _playlistsState.asStateFlow()

    private val _progressState =
        MutableStateFlow<Map<SkillCategory, YouTubeSkillProgress>>(emptyMap())
    val progressState: StateFlow<Map<SkillCategory, YouTubeSkillProgress>> =
        _progressState.asStateFlow()

    private val _refreshStatus = MutableStateFlow(YouTubeRefreshStatus())
    val refreshStatus: StateFlow<YouTubeRefreshStatus> = _refreshStatus.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isCheckingProxyHealth = MutableStateFlow(false)
    val isCheckingProxyHealth: StateFlow<Boolean> = _isCheckingProxyHealth.asStateFlow()

    private val _proxyHealthResult = MutableStateFlow<ProxyHealthCheckResult?>(null)
    val proxyHealthResult: StateFlow<ProxyHealthCheckResult?> = _proxyHealthResult.asStateFlow()

    val isBackendProxyConfigured: Boolean
        get() = youTubeDataClient.isProxyConfigured()

    val configuredProxyUrlDisplay: String
        get() = youTubeDataClient.validatedProxyBaseUrl() ?: "Not configured (placeholder URL)"

    private var boundUid: String? = null
    private var boundAdmin: Boolean = false
    private var playlistsJob: Job? = null
    private var progressJob: Job? = null
    private var curationJob: Job? = null

    fun bindUser(userId: String, isAdmin: Boolean) {
        if (boundUid == userId && boundAdmin == isAdmin && playlistsJob?.isActive == true) {
            return
        }
        boundUid = userId
        boundAdmin = isAdmin

        playlistsJob?.cancel()
        progressJob?.cancel()
        _playlistsState.value = UiState.Loading

        playlistsJob = viewModelScope.launch {
            firestoreRepository.observePlaylists(isAdmin)
                .catch { err ->
                    val fsErr = unwrapFirestoreException(err)
                    if (fsErr == null && err is CancellationException) throw err
                    Log.e(TAG, "Error observing YouTube playlists", err)
                    _playlistsState.value = UiState.Error(
                        fsErr?.localizedMessage ?: err.localizedMessage ?: "Failed to load YouTube playlists."
                    )
                }
                .collect { playlists ->
                    _playlistsState.value = UiState.Success(playlists)
                }
        }

        progressJob = viewModelScope.launch {
            firestoreRepository.observeUserProgress(userId)
                .catch { err ->
                    val fsErr = unwrapFirestoreException(err)
                    if (fsErr == null && err is CancellationException) throw err
                    Log.e(TAG, "Error observing user YouTube progress", err)
                }
                .collect { progress ->
                    _progressState.value = progress
                }
        }
    }

    fun retryObservePlaylists() {
        val uid = boundUid ?: Firebase.auth.currentUser?.uid ?: return
        playlistsJob?.cancel()
        playlistsJob = null
        bindUser(uid, boundAdmin)
    }

    fun runProxyHealthCheck() {
        if (_isCheckingProxyHealth.value) return
        viewModelScope.launch {
            _isCheckingProxyHealth.value = true
            try {
                _proxyHealthResult.value = youTubeDataClient.checkProxyHealth()
            } finally {
                _isCheckingProxyHealth.value = false
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun canRefreshCategory(category: SkillCategory, isAdmin: Boolean): Boolean {
        if (isAdmin) return true
        val existing = (_playlistsState.value as? UiState.Success)?.data?.get(category)
        return existing == null || existing.isStale()
    }

    fun refreshCategoryPlaylist(category: SkillCategory, isAdmin: Boolean) {
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            _errorMessage.value = "Please sign in with Google before curating playlists."
            return
        }
        if (_refreshStatus.value.active) {
            _statusMessage.value = "A playlist curation job is already running."
            return
        }
        if (!isAdmin && !canRefreshCategory(category, isAdmin = false)) {
            _statusMessage.value =
                "${category.titleEn} playlist is freshly cached (< 24h) to protect YouTube API quotas."
            return
        }

        curationJob?.cancel()
        curationJob = viewModelScope.launch {
            _errorMessage.value = null
            try {
                curateSingleCategory(category = category, uid = uid, batchIndex = 1, batchTotal = 1)
                _statusMessage.value =
                    "${category.titleEn} AI learning playlist curated and cached in Firestore."
            } catch (e: CancellationException) {
                throw e
            } catch (e: YouTubeApiException) {
                _errorMessage.value = e.message ?: "YouTube backend proxy error."
            } catch (e: Exception) {
                Log.e(TAG, "Failed curating playlist for ${category.id}", e)
                _errorMessage.value = e.localizedMessage ?: "Could not curate ${category.titleEn} playlist."
            } finally {
                _refreshStatus.value = YouTubeRefreshStatus()
            }
        }
    }

    fun refreshAllSevenCategories(isAdmin: Boolean) {
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            _errorMessage.value = "Please sign in with Google first."
            return
        }
        if (!isAdmin) {
            _errorMessage.value = "Only Admins can batch-refresh all 7 skill playlists at once."
            return
        }
        if (_refreshStatus.value.active) {
            _statusMessage.value = "A playlist curation job is already running."
            return
        }

        curationJob?.cancel()
        curationJob = viewModelScope.launch {
            _errorMessage.value = null
            val allCategories = SkillCategory.entries
            var succeeded = 0
            var firstError: String? = null
            try {
                allCategories.forEachIndexed { index, category ->
                    try {
                        curateSingleCategory(
                            category = category,
                            uid = uid,
                            batchIndex = index + 1,
                            batchTotal = allCategories.size
                        )
                        succeeded++
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Batch curation failed on ${category.id}", e)
                        if (firstError == null) {
                            firstError = "${category.titleEn}: ${e.localizedMessage ?: "failed"}"
                        }
                        if (e is YouTubeApiException) {
                            throw e
                        }
                    }
                }
                if (succeeded == allCategories.size) {
                    _statusMessage.value = "All 7 skill playlists refreshed and cached in Firestore."
                } else if (succeeded > 0) {
                    _statusMessage.value = "Refreshed $succeeded of ${allCategories.size} playlists."
                    if (firstError != null) _errorMessage.value = firstError
                } else {
                    _errorMessage.value = firstError ?: "Could not refresh playlists."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: YouTubeApiException) {
                _errorMessage.value = e.message ?: "YouTube proxy error during batch sync."
            } finally {
                _refreshStatus.value = YouTubeRefreshStatus()
            }
        }
    }

    private suspend fun curateSingleCategory(
        category: SkillCategory,
        uid: String,
        batchIndex: Int,
        batchTotal: Int
    ) {
        _refreshStatus.value = YouTubeRefreshStatus(
            activeCategory = category,
            stage = PlaylistRefreshStage.FETCHING_YOUTUBE,
            batchIndex = batchIndex,
            batchTotal = batchTotal
        )
        val fetched = youTubeDataClient.fetchCandidatesForSkill(category)

        _refreshStatus.value = YouTubeRefreshStatus(
            activeCategory = category,
            stage = PlaylistRefreshStage.ANALYZING_WITH_AI,
            batchIndex = batchIndex,
            batchTotal = batchTotal
        )
        val playlist = aiAnalyzer.analyzeAndBuildPlaylist(
            category = category,
            searchQueryUsed = fetched.queryUsed,
            candidates = fetched.candidates,
            refreshedBy = uid
        )

        _refreshStatus.value = YouTubeRefreshStatus(
            activeCategory = category,
            stage = PlaylistRefreshStage.SAVING_CACHE,
            batchIndex = batchIndex,
            batchTotal = batchTotal
        )
        firestoreRepository.saveCuratedPlaylist(playlist).getOrThrow()
    }

    fun recordVideoWatched(category: SkillCategory, videoId: String) {
        val uid = boundUid ?: Firebase.auth.currentUser?.uid ?: return
        val playlist = (_playlistsState.value as? UiState.Success)?.data?.get(category)
        val totalCount = playlist?.videos?.size ?: 0
        val current = _progressState.value[category]
        viewModelScope.launch {
            firestoreRepository.recordVideoWatched(
                userId = uid,
                category = category,
                videoId = videoId,
                totalVideosCount = totalCount,
                currentProgress = current
            )
        }
    }

    fun toggleVideoCompleted(category: SkillCategory, videoId: String) {
        val uid = boundUid ?: Firebase.auth.currentUser?.uid ?: return
        val playlist = (_playlistsState.value as? UiState.Success)?.data?.get(category)
        val totalCount = playlist?.videos?.size ?: 1
        val current = _progressState.value[category]
        viewModelScope.launch {
            firestoreRepository.toggleVideoCompleted(
                userId = uid,
                category = category,
                videoId = videoId,
                totalVideosCount = totalCount,
                currentProgress = current
            ).onSuccess { newlyCompleted ->
                _statusMessage.value = if (newlyCompleted) {
                    "Video marked completed! +15 XP added."
                } else {
                    "Removed from completed videos."
                }
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Could not update video progress."
            }
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
