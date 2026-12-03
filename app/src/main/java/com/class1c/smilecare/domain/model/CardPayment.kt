package com.class1c.smilecare.domain.model

import java.time.YearMonth

// card checks for the Pay by card screen. card details stay on the phone,
// only the last 4 digits are sent to the db
object CardValidator {

    fun digits(input: String): String = input.filter { it.isDigit() }

    /** 16 digits that pass the Luhn check (the checksum every real card number has). */
    fun isValidNumber(input: String): Boolean {
        val number = digits(input)
        return number.length == 16 && passesLuhn(number)
    }

    // from the right, double every second digit (subtract 9 if it goes above 9),
    // add everything up, and the sum must be a multiple of 10
    fun passesLuhn(number: String): Boolean {
        if (number.isEmpty() || !number.all { it.isDigit() }) return false
        val sum = number.reversed().mapIndexed { index, char ->
            val digit = char.digitToInt()
            if (index % 2 == 1) {
                val doubled = digit * 2
                if (doubled > 9) doubled - 9 else doubled
            } else {
                digit
            }
        }.sum()
        return sum % 10 == 0
    }

    /** Expiry as MM/YY, a real month, and not before the current month. */
    fun isValidExpiry(input: String, now: YearMonth = YearMonth.now()): Boolean {
        val match = Regex("""^(\d{2})/(\d{2})$""").matchEntire(input.trim()) ?: return false
        val month = match.groupValues[1].toInt()
        val year = 2000 + match.groupValues[2].toInt()
        if (month !in 1..12) return false
        val expiry = YearMonth.of(year, month)
        return !expiry.isBefore(now) && expiry.isBefore(now.plusYears(20))
    }

    fun isValidCvv(input: String): Boolean = input.length == 3 && input.all { it.isDigit() }

    fun last4(input: String): String = digits(input).takeLast(4)

    /** "4242424242424242" -> "4242 4242 4242 4242" */
    fun formatNumber(input: String): String = digits(input).take(16).chunked(4).joinToString(" ")

    /** "1226" -> "12/26" while typing */
    fun formatExpiry(input: String): String {
        val d = digits(input).take(4)
        return if (d.length > 2) "${d.take(2)}/${d.drop(2)}" else d
    }
}

// fake payment gateway for the demo, no real money moves.
// a real one (e.g. stripe) would confirm the payment to our server instead
object MockPaymentGateway {

    /** Like the test cards real gateways provide: this number is always declined. */
    const val DECLINED_TEST_CARD = "4000000000000002"

    /** A test card that is always approved. */
    const val APPROVED_TEST_CARD = "4242424242424242"

    fun charge(cardNumber: String): Boolean = CardValidator.digits(cardNumber) != DECLINED_TEST_CARD
}
