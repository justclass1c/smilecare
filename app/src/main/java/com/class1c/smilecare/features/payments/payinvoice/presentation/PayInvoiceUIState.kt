package com.class1c.smilecare.features.payments.payinvoice.presentation

import com.class1c.smilecare.domain.model.Payment

// card details only live in memory while this screen is open, cleared after paying
data class PayInvoiceUIState(
    val payment: Payment? = null,
    val cardNumber: String = "", // digits only, shown as "4242 4242 4242 4242"
    val expiry: String = "", // digits only (MMYY), shown as "MM/YY"
    val cvv: String = "",
    val invalidCardNumber: String? = null,
    val invalidExpiry: String? = null,
    val invalidCvv: String? = null,
    val isLoading: Boolean = false,
    val isProcessing: Boolean = false,
    val isPaid: Boolean = false,
    val paidLast4: String? = null,
    val errorMessage: String? = null,
)
