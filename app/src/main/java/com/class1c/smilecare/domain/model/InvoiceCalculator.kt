package com.class1c.smilecare.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

// invoice total: services -> 50% off if insured -> lucky draw prize (never below 0).
// same order and rounding as issue_invoice() in the db. only used for the preview,
// the db calculates the real amount
object InvoiceCalculator {

    private val INSURANCE_RATE = BigDecimal("0.50")
    private val ZERO = BigDecimal.ZERO.setScale(2)

    fun calculate(prices: List<Double>, hasInsurance: Boolean, prize: LoyaltyWin? = null): InvoiceBreakdown {
        val subtotal = prices.fold(ZERO) { total, price -> total + money(price) }
        val insurance = if (hasInsurance) round(subtotal * INSURANCE_RATE) else ZERO
        val afterInsurance = subtotal - insurance
        val prizeDiscount = prize?.let { prizeSaving(it, afterInsurance) } ?: ZERO

        return InvoiceBreakdown(
            subtotal = subtotal.toDouble(),
            insuranceDiscount = insurance.toDouble(),
            prizeDiscount = prizeDiscount.toDouble(),
            total = (afterInsurance - prizeDiscount).toDouble(),
        )
    }

    // usable prizes (unused, not expired), biggest saving first = best value
    fun prizeOptions(
        wins: List<LoyaltyWin>,
        prices: List<Double>,
        hasInsurance: Boolean,
        today: LocalDate,
    ): List<PrizeOption> {
        val afterInsurance = money(calculate(prices, hasInsurance).total)

        val options = wins
            .filter { it.status(today) == WinStatus.UNUSED }
            .map { win ->
                val saving = prizeSaving(win, afterInsurance)
                val wasted = when (win.type) {
                    PrizeType.SERVICE_CREDIT -> money(win.prizeValue) - saving // credit above the total is lost
                    PrizeType.DISCOUNT_VOUCHER -> ZERO
                }
                PrizeOption(win = win, saving = saving.toDouble(), wastedCredit = wasted.toDouble(), isBestValue = false)
            }
            .sortedByDescending { it.saving }

        return options.mapIndexed { index, option ->
            option.copy(isBestValue = index == 0 && option.saving > 0)
        }
    }

    fun expiredCount(wins: List<LoyaltyWin>, today: LocalDate): Int =
        wins.count { it.status(today) == WinStatus.EXPIRED }

    // voucher = percentage of the current total, credit = RM amount but never more than the total
    private fun prizeSaving(prize: LoyaltyWin, total: BigDecimal): BigDecimal = when (prize.type) {
        PrizeType.DISCOUNT_VOUCHER -> round(total * BigDecimal.valueOf(prize.prizeValue))
        PrizeType.SERVICE_CREDIT -> money(prize.prizeValue).min(total)
    }

    private fun money(value: Double): BigDecimal = round(BigDecimal.valueOf(value))

    private fun round(value: BigDecimal): BigDecimal = value.setScale(2, RoundingMode.HALF_UP)
}

data class InvoiceBreakdown(
    val subtotal: Double,
    val insuranceDiscount: Double,
    val prizeDiscount: Double,
    val total: Double,
)

data class PrizeOption(
    val win: LoyaltyWin,
    val saving: Double, // how much it takes off this invoice
    val wastedCredit: Double, // part of a service credit that is lost because the total is smaller
    val isBestValue: Boolean,
)
