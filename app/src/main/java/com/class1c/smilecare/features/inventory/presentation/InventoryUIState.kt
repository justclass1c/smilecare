package com.class1c.smilecare.features.inventory.presentation

import com.class1c.smilecare.domain.model.Item
import com.class1c.smilecare.domain.model.RestockAdvice

data class InventoryUIState(
    val items: List<Item> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val showAssistance: Boolean = false,
    val advice: RestockAdvice? = null,
    val isAdviceLoading: Boolean = false,
    val adviceErrorMessage: String? = null,
)
