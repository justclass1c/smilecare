package com.class1c.smilecare

import com.class1c.smilecare.domain.model.InvoiceCalculator
import com.class1c.smilecare.domain.model.LoyaltyWin
import com.class1c.smilecare.domain.model.PrizeTier
import com.class1c.smilecare.domain.model.PrizeType
import com.class1c.smilecare.domain.model.WinStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Test cases for the invoice total: services -> 50% insurance -> lucky draw prize.
 * The same rules are enforced by issue_invoice() in the database.
 */
class InvoiceCalculatorTest {

    private val today = LocalDate.of(2026, 12, 7)

    private fun win(
        id: String,
        type: PrizeType,
        value: Double,
        expiry: String = "2027-03-01",
        redeemedOn: String? = null,
    ) = LoyaltyWin(
        winID = id,
        drawID = "DRAW00001",
        entryID = "LE00001",
        patientID = "p1",
        tier = PrizeTier.COMMON,
        type = type,
        description = id,
        prizeValue = value,
        drawDate = "2026-12-01",
        expiryDate = expiry,
        redeemedPaymentID = redeemedOn,
    )

    @Test
    fun noInsurance_totalIsTheSumOfTheServices() {
        val result = InvoiceCalculator.calculate(listOf(120.0, 80.0), hasInsurance = false)

        assertEquals(200.0, result.subtotal, 0.0)
        assertEquals(0.0, result.insuranceDiscount, 0.0)
        assertEquals(200.0, result.total, 0.0)
    }

    @Test
    fun insurance_takesHalfOff() {
        val result = InvoiceCalculator.calculate(listOf(120.0), hasInsurance = true)

        assertEquals(60.0, result.insuranceDiscount, 0.0)
        assertEquals(60.0, result.total, 0.0)
    }

    @Test
    fun insurance_roundsHalfUpLikeTheDatabase() {
        // 120.25 / 2 = 60.125 -> 60.13 off, 60.12 to pay (same as round() in Postgres)
        val result = InvoiceCalculator.calculate(listOf(120.25), hasInsurance = true)

        assertEquals(60.13, result.insuranceDiscount, 0.0)
        assertEquals(60.12, result.total, 0.0)
    }

    @Test
    fun floatPricesFromTheCatalogue_doNotAddRoundingNoise() {
        val result = InvoiceCalculator.calculate(listOf(49.99f.toDouble(), 0.1f.toDouble()), hasInsurance = false)

        assertEquals(50.09, result.total, 0.0)
    }

    @Test
    fun workedExample_insuranceThenServiceCredit() {
        // RM120 -> 50% insurance -> RM60 -> RM50 credit -> RM10
        val credit = win("LW1", PrizeType.SERVICE_CREDIT, 50.0)
        val result = InvoiceCalculator.calculate(listOf(120.0), hasInsurance = true, prize = credit)

        assertEquals(50.0, result.prizeDiscount, 0.0)
        assertEquals(10.0, result.total, 0.0)
    }

    @Test
    fun voucher_isAPercentageOfTheTotalAfterInsurance() {
        val voucher = win("LW1", PrizeType.DISCOUNT_VOUCHER, 0.15)
        val result = InvoiceCalculator.calculate(listOf(120.0), hasInsurance = true, prize = voucher)

        assertEquals(9.0, result.prizeDiscount, 0.0) // 15% of 60
        assertEquals(51.0, result.total, 0.0)
    }

    @Test
    fun creditBiggerThanTheTotal_neverGoesBelowZero() {
        val credit = win("LW1", PrizeType.SERVICE_CREDIT, 450.0)
        val result = InvoiceCalculator.calculate(listOf(60.0), hasInsurance = false, prize = credit)

        assertEquals(60.0, result.prizeDiscount, 0.0)
        assertEquals(0.0, result.total, 0.0)
    }

    @Test
    fun prizeOptions_sortedBySaving_bestValueFirst_wastedCreditShown() {
        val voucher = win("VOUCHER", PrizeType.DISCOUNT_VOUCHER, 0.30) // 30% of 60 = 18
        val credit = win("CREDIT", PrizeType.SERVICE_CREDIT, 90.0) // 90 but total is 60
        val options = InvoiceCalculator.prizeOptions(listOf(voucher, credit), listOf(120.0), true, today)

        assertEquals(listOf("CREDIT", "VOUCHER"), options.map { it.win.winID })
        assertTrue(options[0].isBestValue)
        assertFalse(options[1].isBestValue)
        assertEquals(60.0, options[0].saving, 0.0)
        assertEquals(30.0, options[0].wastedCredit, 0.0)
        assertEquals(18.0, options[1].saving, 0.0)
    }

    @Test
    fun prizeOptions_leaveOutUsedAndExpiredPrizes() {
        val used = win("USED", PrizeType.DISCOUNT_VOUCHER, 0.5, redeemedOn = "INV00001")
        val expired = win("EXPIRED", PrizeType.DISCOUNT_VOUCHER, 0.5, expiry = "2026-12-06")
        val valid = win("VALID", PrizeType.DISCOUNT_VOUCHER, 0.15)

        val options = InvoiceCalculator.prizeOptions(listOf(used, expired, valid), listOf(100.0), false, today)

        assertEquals(listOf("VALID"), options.map { it.win.winID })
        assertEquals(1, InvoiceCalculator.expiredCount(listOf(used, expired, valid), today))
    }

    @Test
    fun winStatus_validUntilTheEndOfItsExpiryDate() {
        assertEquals(WinStatus.UNUSED, win("A", PrizeType.DISCOUNT_VOUCHER, 0.15, expiry = "2026-12-07").status(today))
        assertEquals(WinStatus.EXPIRED, win("B", PrizeType.DISCOUNT_VOUCHER, 0.15, expiry = "2026-12-06").status(today))
        assertEquals(WinStatus.REDEEMED, win("C", PrizeType.DISCOUNT_VOUCHER, 0.15, redeemedOn = "INV1").status(today))
    }
}
