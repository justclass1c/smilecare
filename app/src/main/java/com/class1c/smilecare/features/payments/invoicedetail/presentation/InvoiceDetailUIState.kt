package com.class1c.smilecare.features.payments.invoicedetail.presentation

import com.class1c.smilecare.domain.model.Payment

data class InvoiceDetailUIState(
    val payment: Payment? = null,
    val showCashDialog: Boolean = false, // nurse: "did you receive the cash?"
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null,
)
