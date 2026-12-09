package com.class1c.smilecare.features.payments.payinvoice.presentation

sealed interface PayInvoiceEvent {
    data class Load(val paymentId: String) : PayInvoiceEvent
    data class UpdateCardNumber(val value: String) : PayInvoiceEvent
    data class UpdateExpiry(val value: String) : PayInvoiceEvent
    data class UpdateCvv(val value: String) : PayInvoiceEvent
    data object Pay : PayInvoiceEvent
}
