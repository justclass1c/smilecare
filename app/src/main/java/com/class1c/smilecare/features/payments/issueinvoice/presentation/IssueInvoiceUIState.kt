package com.class1c.smilecare.features.payments.issueinvoice.presentation

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.InvoiceBreakdown
import com.class1c.smilecare.domain.model.PrizeOption

data class IssueInvoiceUIState(
    val appointment: Appointment? = null,
    val hasInsurance: Boolean = false,
    val prices: List<Double> = emptyList(), // service prices, used to recalculate when a prize is picked
    val breakdown: InvoiceBreakdown? = null, // preview only, the database calculates the real total
    val prizeOptions: List<PrizeOption> = emptyList(), // patient's usable lucky draw prizes, best value first
    val expiredPrizeCount: Int = 0,
    val selectedWinId: String? = null, // null = no prize
    val existingPaymentId: String? = null, // an invoice was already issued for this appointment
    val showConfirmDialog: Boolean = false,
    val password: String = "", // only needed when a prize is applied
    val invalidPassword: String? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val issuedPaymentId: String? = null, // set when the invoice was created
    val blockedReason: String? = null, // this appointment cannot be invoiced (not completed, no services)
    val errorMessage: String? = null, // loading or issuing failed, can be retried
) {
    val selectedPrize: PrizeOption?
        get() = prizeOptions.firstOrNull { it.win.winID == selectedWinId }
}
