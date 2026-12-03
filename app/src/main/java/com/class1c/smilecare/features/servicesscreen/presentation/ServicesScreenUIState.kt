package com.class1c.smilecare.features.servicesscreen.presentation

import com.class1c.smilecare.domain.model.Service

data class ServicesScreenUIState(
    val services: List<Service>? = null,
    val searchQuery: String = "",
    val error: String? = null
)