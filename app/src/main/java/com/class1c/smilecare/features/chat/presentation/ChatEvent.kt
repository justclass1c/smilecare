package com.class1c.smilecare.features.chat.presentation

sealed interface ChatEvent {
    data class UpdateInput(val input: String) : ChatEvent
    data object Send : ChatEvent
    data object Clear : ChatEvent
}
