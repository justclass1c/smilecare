package com.class1c.smilecare.features.payments.issueinvoice.presentation

sealed interface IssueInvoiceEvent {
    data class Load(val appointmentId: String) : IssueInvoiceEvent
    data class SelectPrize(val winId: String?) : IssueInvoiceEvent // null = no prize
    data object ShowConfirm : IssueInvoiceEvent
    data object DismissConfirm : IssueInvoiceEvent
    data class UpdatePassword(val value: String) : IssueInvoiceEvent
    data object ConfirmIssue : IssueInvoiceEvent
}
