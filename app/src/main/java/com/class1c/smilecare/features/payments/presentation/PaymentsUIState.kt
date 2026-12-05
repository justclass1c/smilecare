package com.class1c.smilecare.features.payments.presentation

import com.class1c.smilecare.domain.model.LoyaltyWin
import com.class1c.smilecare.domain.model.Payment
import com.class1c.smilecare.domain.model.PaymentStatus

data class PaymentsUIState(
    val payments: List<Payment> = emptyList(), // newest first
    val prizes: List<LoyaltyWin> = emptyList(), // patient: unused lucky draw prizes, for the congrats card
    val selectedTab: Int = 0, // 0 = all, 1 = pending, 2 = paid
    val collectedThisMonth: Double = 0.0, // nurse: paid in the current month
    val paidThisMonthCount: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
) {
    val visiblePayments: List<Payment>
        get() = when (selectedTab) {
            1 -> payments.filter { it.status == PaymentStatus.PENDING }
            2 -> payments.filter { it.status == PaymentStatus.PAID }
            else -> payments
        }

    private val pending: List<Payment>
        get() = payments.filter { it.status == PaymentStatus.PENDING }

    // patient: what they still owe
    val outstanding: Double
        get() = pending.sumOf { it.totalAmount }

    val pendingCount: Int
        get() = pending.size

    // "Pay now" on the balance card opens the oldest unpaid invoice
    val oldestPendingId: String?
        get() = pending.lastOrNull()?.paymentID
}
