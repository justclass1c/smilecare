package com.class1c.smilecare.features.chat.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.repository.ChatRepository
import com.class1c.smilecare.domain.repository.ServiceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val serviceRepository: ServiceRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ChatUIState())
    val uiState: StateFlow<ChatUIState> = _uiState.asStateFlow()

    fun onEvent(event: ChatEvent) = when (event) {
        is ChatEvent.UpdateInput -> _uiState.update { it.copy(input = event.input, error = null) }
        ChatEvent.Clear -> _uiState.update { ChatUIState() }
        ChatEvent.Send -> {
            val question = _uiState.value.input.trim()
            if (question.isBlank() || _uiState.value.isSending) {
                Unit
            } else {
                _uiState.update {
                    it.copy(
                        messages = it.messages + ChatMessage(ChatRole.USER, question),
                        input = "",
                        isSending = true,
                        error = null
                    )
                }
                viewModelScope.launch {
                    runCatching {
                        val services = serviceRepository.listServices()
                        chatRepository.ask(question, services) to services
                    }.onSuccess { (reply, services) ->
                        val suggestions = services.filter { it.serviceID in reply.suggestedServiceIds }
                        _uiState.update {
                            it.copy(
                                messages = it.messages + ChatMessage(
                                    role = ChatRole.ASSISTANT,
                                    text = reply.text,
                                    suggestedServices = suggestions
                                ),
                                isSending = false
                            )
                        }
                    }.onFailure { failure ->
                        _uiState.update { state ->
                            state.copy(
                                isSending = false,
                                error = failure.message ?: "Could not reach the assistant. Check your connection and try again."
                            )
                        }
                    }
                }
            }
        }
    }
}
