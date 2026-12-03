package com.class1c.smilecare

import com.class1c.smilecare.domain.model.CardValidator
import com.class1c.smilecare.domain.model.MockPaymentGateway
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

/** Test cases for the card checks on the Pay by card screen and the mock gateway. */
class CardValidatorTest {

    private val now = YearMonth.of(2026, 12)

    @Test
    fun validCardNumber_passesLuhn() {
        assertTrue(CardValidator.isValidNumber("4242424242424242"))
        assertTrue(CardValidator.isValidNumber("4242 4242 4242 4242")) // spaces are ignored
    }

    @Test
    fun wrongLastDigit_failsLuhn() {
        assertFalse(CardValidator.isValidNumber("4242424242424241"))
    }

    @Test
    fun cardNumber_mustHave16Digits() {
        assertFalse(CardValidator.isValidNumber("424242424242424"))
        assertFalse(CardValidator.isValidNumber(""))
    }

    @Test
    fun expiry_thisMonthIsStillValid_lastMonthIsNot() {
        assertTrue(CardValidator.isValidExpiry("12/26", now))
        assertTrue(CardValidator.isValidExpiry("01/27", now))
        assertFalse(CardValidator.isValidExpiry("11/26", now))
    }

    @Test
    fun expiry_mustBeARealMonthInMmYy() {
        assertFalse(CardValidator.isValidExpiry("13/27", now))
        assertFalse(CardValidator.isValidExpiry("00/27", now))
        assertFalse(CardValidator.isValidExpiry("1/27", now))
        assertFalse(CardValidator.isValidExpiry("1227", now))
    }

    @Test
    fun cvv_isExactlyThreeDigits() {
        assertTrue(CardValidator.isValidCvv("123"))
        assertFalse(CardValidator.isValidCvv("12"))
        assertFalse(CardValidator.isValidCvv("1234"))
        assertFalse(CardValidator.isValidCvv("12a"))
    }

    @Test
    fun onlyTheLastFourDigitsAreKept() {
        assertEquals("4242", CardValidator.last4("4242 4242 4242 4242"))
    }

    @Test
    fun formatting_whileTyping() {
        assertEquals("4242 4242 4242 4242", CardValidator.formatNumber("4242424242424242"))
        assertEquals("12/26", CardValidator.formatExpiry("1226"))
        assertEquals("1", CardValidator.formatExpiry("1"))
    }

    @Test
    fun mockGateway_declinesTheTestCard_approvesOthers() {
        assertFalse(MockPaymentGateway.charge(MockPaymentGateway.DECLINED_TEST_CARD))
        assertTrue(MockPaymentGateway.charge(MockPaymentGateway.APPROVED_TEST_CARD))
        // the declined test card is a valid card number, so it gets past the form checks
        assertTrue(CardValidator.isValidNumber(MockPaymentGateway.DECLINED_TEST_CARD))
    }
}
