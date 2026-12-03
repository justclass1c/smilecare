package com.class1c.smilecare.features.servicesscreen.presentation

sealed interface ServicesScreenEvent {
    data class UpdateSearchQuery(val query: String) : ServicesScreenEvent
}
