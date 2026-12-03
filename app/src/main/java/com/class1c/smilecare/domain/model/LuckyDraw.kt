package com.class1c.smilecare.domain.model

import java.time.LocalDate

// lucky draw: 1 ticket per paid invoice, monthly draw, winners get a random prize.
// wins are kept apart from invoices so they stay after the invoice is soft-deleted
data class LoyaltyEntry(
    val entryID: String, // LE00001
    val patientID: String,
    val sourceID: String, // the paid invoice that earned it, e.g. INV00001
    val earnedAt: String,
    val used: Boolean, // true once this ticket has won
)

data class LoyaltyWin(
    val winID: String, // LW00001
    val drawID: String, // DRAW00001
    val entryID: String,
    val patientID: String,
    val tier: PrizeTier,
    val type: PrizeType,
    val description: String, // "15% Off Voucher"
    val prizeValue: Double, // 0.15 for a 15% voucher, or an RM amount for a service credit
    val drawDate: String, // yyyy-MM-dd
    val expiryDate: String, // yyyy-MM-dd, drawDate + 90 days
    val redeemedPaymentID: String?, // the invoice it was used on
    val patientName: String = "",
) {
    fun status(today: LocalDate): WinStatus = when {
        redeemedPaymentID != null -> WinStatus.REDEEMED
        LocalDate.parse(expiryDate).isBefore(today) -> WinStatus.EXPIRED
        else -> WinStatus.UNUSED
    }
}

/** One monthly draw. */
data class LuckyDraw(
    val drawID: String,
    val drawMonth: String, // yyyy-MM-01
    val winnerCount: Int,
    val drawnAt: String,
)

enum class PrizeTier {
    COMMON,
    UNCOMMON,
    RARE,
}

enum class PrizeType {
    DISCOUNT_VOUCHER, // percentage off the invoice
    SERVICE_CREDIT, // RM amount off, worth the price of a free service
}

enum class WinStatus {
    UNUSED,
    REDEEMED,
    EXPIRED,
}
