package com.class1c.smilecare.features.chat.presentation

import com.class1c.smilecare.domain.model.Service

enum class ChatRole { USER, ASSISTANT }

data class ChatMessage(
    val role: ChatRole,
    val text: String,
    val suggestedServices: List<Service> = emptyList()
)

data class ChatUIState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            role = ChatRole.ASSISTANT,
            text = "Hi! Tell me what you need and I'll suggest suitable services."
        )
    ),
    val input: String = "",
    val isSending: Boolean = false,
    val error: String? = null
)
