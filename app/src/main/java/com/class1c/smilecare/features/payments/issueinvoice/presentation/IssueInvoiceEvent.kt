package com.class1c.smilecare.features.payments.issueinvoice.presentation

sealed interface IssueInvoiceEvent {
    data class Load(val appointmentId: String) : IssueInvoiceEvent
    data object ShowConfirm : IssueInvoiceEvent
    data object DismissConfirm : IssueInvoiceEvent
    data object ConfirmIssue : IssueInvoiceEvent
}
