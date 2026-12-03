package com.class1c.smilecare.features.payments.issueinvoice.presentation

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.InvoiceBreakdown

data class IssueInvoiceUIState(
    val appointment: Appointment? = null,
    val hasInsurance: Boolean = false,
    val breakdown: InvoiceBreakdown? = null, // preview only, the database calculates the real total
    val existingPaymentId: String? = null, // an invoice was already issued for this appointment
    val showConfirmDialog: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val issuedPaymentId: String? = null, // set when the invoice was created
    val blockedReason: String? = null, // this appointment cannot be invoiced (not completed, no services)
    val errorMessage: String? = null, // loading or issuing failed, can be retried
)
