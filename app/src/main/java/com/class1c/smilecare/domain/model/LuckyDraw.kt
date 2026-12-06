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

// one row of the prize table shown to the nurse (same as lucky_draw_prizes in the db)
data class PrizeChance(
    val tier: PrizeTier,
    val description: String,
    val chance: String,
)

object LuckyDrawRules {
    const val MAX_WINNERS = 10
    const val VALID_DAYS = 90

    val PRIZES = listOf(
        PrizeChance(PrizeTier.COMMON, "15% Off Voucher", "50%"),
        PrizeChance(PrizeTier.COMMON, "Free Dental Check-up", "25%"),
        PrizeChance(PrizeTier.UNCOMMON, "30% Off Voucher", "15%"),
        PrizeChance(PrizeTier.UNCOMMON, "Free Scaling & Polishing", "7%"),
        PrizeChance(PrizeTier.RARE, "50% Off Voucher", "2.5%"),
        PrizeChance(PrizeTier.RARE, "Free Root Canal Treatment", "0.5%"),
    )

    // up to 10 winners, but never more than the tickets in the pool
    fun maxWinners(poolSize: Int): Int = minOf(MAX_WINNERS, poolSize).coerceAtLeast(0)

    // 0.15 -> "15% off", 90.0 -> "RM 90.00 credit"
    fun valueLabel(win: LoyaltyWin): String = when (win.type) {
        PrizeType.DISCOUNT_VOUCHER -> "${Math.round(win.prizeValue * 100)}% off"
        PrizeType.SERVICE_CREDIT -> String.format(java.util.Locale.ENGLISH, "RM %.2f credit", win.prizeValue)
    }
}
