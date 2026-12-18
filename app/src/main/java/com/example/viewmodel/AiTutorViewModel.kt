package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTutorRepository
import com.example.i18n.AppLanguage
import com.example.model.AiChatMessage
import com.example.model.AiTutorMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AiTutorUiState(
    val selectedMode: AiTutorMode = AiTutorMode.HINDI_EXPLAINER,
    val messages: List<AiChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val lastFailedPrompt: String? = null,
    val lastFailedMode: AiTutorMode? = null
)

class AiTutorViewModel(
    private val aiRepository: AiTutorRepository = AiTutorRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiTutorUiState())
    val uiState: StateFlow<AiTutorUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun selectMode(mode: AiTutorMode) {
        _uiState.update { it.copy(selectedMode = mode, errorMessage = null) }
    }

    fun clearError() {
        _uiState.update {
            it.copy(errorMessage = null, lastFailedPrompt = null, lastFailedMode = null)
        }
    }

    fun clearChat() {
        activeJob?.cancel()
        _uiState.update {
            it.copy(
                messages = emptyList(),
                isLoading = false,
                errorMessage = null,
                lastFailedPrompt = null,
                lastFailedMode = null
            )
        }
    }

    fun sendPrompt(prompt: String, language: AppLanguage, overrideMode: AiTutorMode? = null) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        val mode = overrideMode ?: _uiState.value.selectedMode
        executePrompt(
            cleanPrompt = cleanPrompt,
            language = language,
            mode = mode,
            appendUserMessage = true
        )
    }

    fun retryLastPrompt(language: AppLanguage) {
        val state = _uiState.value
        val promptToRetry = state.lastFailedPrompt
            ?: state.messages.lastOrNull { it.fromUser }?.text
            ?: return
        val modeToRetry = state.lastFailedMode ?: state.selectedMode
        executePrompt(
            cleanPrompt = promptToRetry,
            language = language,
            mode = modeToRetry,
            appendUserMessage = false
        )
    }

    private fun executePrompt(
        cleanPrompt: String,
        language: AppLanguage,
        mode: AiTutorMode,
        appendUserMessage: Boolean
    ) {
        activeJob?.cancel()
        val assistantMsgId = UUID.randomUUID().toString()

        _uiState.update { state ->
            val updatedMessages = if (appendUserMessage) {
                state.messages + AiChatMessage(
                    id = UUID.randomUUID().toString(),
                    fromUser = true,
                    text = cleanPrompt
                )
            } else {
                state.messages
            }
            state.copy(
                selectedMode = mode,
                messages = updatedMessages,
                isLoading = true,
                errorMessage = null,
                lastFailedPrompt = null,
                lastFailedMode = null
            )
        }

        if (mode == AiTutorMode.PRACTICE_QUIZ) {
            activeJob = viewModelScope.launch {
                val result = aiRepository.generatePracticeQuiz(cleanPrompt, language)
                result.onSuccess { quiz ->
                    val intro = if (language == AppLanguage.HINDI) {
                        "यहाँ '${quiz.topic}' पर आपका इंटरैक्टिव प्रैक्टिस क्विज़ तैयार है:"
                    } else {
                        "Here is your interactive practice quiz on '${quiz.topic}':"
                    }
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            messages = state.messages + AiChatMessage(
                                id = assistantMsgId,
                                fromUser = false,
                                text = intro,
                                quiz = quiz
                            )
                        )
                    }
                }.onFailure { err ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Failed to generate practice quiz.",
                            lastFailedPrompt = cleanPrompt,
                            lastFailedMode = mode
                        )
                    }
                }
            }
            return
        }

        activeJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    messages = state.messages + AiChatMessage(
                        id = assistantMsgId,
                        fromUser = false,
                        text = "",
                        streaming = true
                    )
                )
            }
            try {
                aiRepository.streamTutorResponse(cleanPrompt, mode, language).collect { partial ->
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages.map { msg ->
                                if (msg.id == assistantMsgId) {
                                    msg.copy(text = partial, streaming = true)
                                } else msg
                            }
                        )
                    }
                }
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        messages = state.messages.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(streaming = false) else msg
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        messages = state.messages.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                            .map { if (it.id == assistantMsgId) it.copy(streaming = false) else it },
                        errorMessage = e.localizedMessage ?: "AI Tutor request failed. Please try again.",
                        lastFailedPrompt = cleanPrompt,
                        lastFailedMode = mode
                    )
                }
            }
        }
    }
}
