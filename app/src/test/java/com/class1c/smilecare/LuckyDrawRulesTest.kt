package com.class1c.smilecare

import com.class1c.smilecare.domain.model.LoyaltyWin
import com.class1c.smilecare.domain.model.LuckyDrawRules
import com.class1c.smilecare.domain.model.PrizeTier
import com.class1c.smilecare.domain.model.PrizeType
import org.junit.Assert.assertEquals
import org.junit.Test

/** Test cases for the lucky draw limits and prize labels. */
class LuckyDrawRulesTest {

    private fun win(type: PrizeType, value: Double) = LoyaltyWin(
        winID = "LW00001",
        drawID = "DRAW00001",
        entryID = "LE00001",
        patientID = "p1",
        tier = PrizeTier.COMMON,
        type = type,
        description = "prize",
        prizeValue = value,
        drawDate = "2026-12-01",
        expiryDate = "2027-03-01",
        redeemedPaymentID = null,
    )

    @Test
    fun maxWinners_isTenOrTheTicketsInThePool() {
        assertEquals(10, LuckyDrawRules.maxWinners(25))
        assertEquals(3, LuckyDrawRules.maxWinners(3))
        assertEquals(0, LuckyDrawRules.maxWinners(0))
    }

    @Test
    fun valueLabel_voucherShowsPercent_creditShowsRinggit() {
        assertEquals("15% off", LuckyDrawRules.valueLabel(win(PrizeType.DISCOUNT_VOUCHER, 0.15)))
        assertEquals("RM 90.00 credit", LuckyDrawRules.valueLabel(win(PrizeType.SERVICE_CREDIT, 90.0)))
    }

    @Test
    fun prizeChances_addUpTo100() {
        val total = LuckyDrawRules.PRIZES.sumOf { it.chance.removeSuffix("%").toDouble() }
        assertEquals(100.0, total, 0.0001)
    }
}
