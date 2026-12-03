package com.class1c.smilecare.features.payments.invoicedetail.presentation

sealed interface InvoiceDetailEvent {
    data class Load(val paymentId: String) : InvoiceDetailEvent
    data object ShowCashDialog : InvoiceDetailEvent
    data object DismissCashDialog : InvoiceDetailEvent
    data object ConfirmCash : InvoiceDetailEvent
}
