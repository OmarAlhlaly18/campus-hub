package com.campushub.ui.screens.chatbot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campushub.data.remote.dto.ChatMessageDto
import com.campushub.data.repository.ChatbotRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatbotUiState(
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val messages: List<ChatMessageDto> = emptyList(),
    val input: String = ""
)

class ChatbotViewModel : ViewModel() {
    private val repo = ChatbotRepository()

    private val _uiState = MutableStateFlow(ChatbotUiState())
    val uiState: StateFlow<ChatbotUiState> = _uiState.asStateFlow()

    init { loadHistory() }

    fun loadHistory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            repo.getHistory().fold(
                onSuccess = { resp ->
                    _uiState.update {
                        it.copy(isLoading = false, messages = resp.messages, error = null)
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoading = false, error = err.message ?: "Failed to load chat")
                    }
                }
            )
        }
    }

    fun onInputChange(value: String) {
        _uiState.update { it.copy(input = value, notice = null) }
    }

    fun send(text: String = _uiState.value.input) {
        val question = text.trim()
        if (question.isEmpty() || _uiState.value.isSending) return

        val pending = ChatMessageDto(id = -1, sender = "user", message = question)
        _uiState.update {
            it.copy(
                input = "",
                isSending = true,
                notice = null,
                messages = it.messages + pending
            )
        }

        viewModelScope.launch {
            repo.ask(question).fold(
                onSuccess = { resp ->
                    _uiState.update { state ->
                        val withoutPending = state.messages.filterNot { it.id == -1 }
                        val added = buildList {
                            addAll(withoutPending)
                            resp.userMessage?.let { add(it) }
                            resp.assistantMessage?.let { add(it) }
                        }
                        state.copy(isSending = false, messages = added)
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            isSending = false,
                            messages = state.messages.filterNot { it.id == -1 },
                            input = question,
                            notice = err.message ?: "Couldn't reach Campus AI"
                        )
                    }
                }
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, notice = null) }
            repo.clearHistory().fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, messages = emptyList()) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoading = false, notice = err.message ?: "Couldn't clear the chat")
                    }
                }
            )
        }
    }
}
