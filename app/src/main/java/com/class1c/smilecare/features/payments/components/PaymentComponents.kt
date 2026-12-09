package com.class1c.smilecare.features.payments.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.class1c.smilecare.domain.model.CardValidator
import com.class1c.smilecare.domain.model.Payment
import com.class1c.smilecare.domain.model.PaymentMethod
import com.class1c.smilecare.domain.model.PaymentStatus
import com.class1c.smilecare.ui.components.StatusTone
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// small helpers shared by all the payment screens

// the clinic is in Malaysia, the database stores times in UTC
val CLINIC_ZONE: ZoneId = ZoneId.of("Asia/Kuala_Lumpur")

fun clinicToday(): LocalDate = LocalDate.now(CLINIC_ZONE)

fun clinicThisMonth(): YearMonth = YearMonth.now(CLINIC_ZONE)

// 60.0 -> "RM 60.00"
fun formatMoney(amount: Double): String = String.format(Locale.ENGLISH, "RM %.2f", amount)

// "2026-12-03T06:15:30.12+00:00" -> "03/12/2026, 2:15 PM" in Malaysia time
fun formatDateTime(isoDateTime: String?): String {
    val time = parseDateTime(isoDateTime) ?: return "-"
    return time.format(DateTimeFormatter.ofPattern("dd/MM/yyyy, h:mm a", Locale.ENGLISH))
}

// "2026-12-03" -> "03/12/2026"
fun formatDay(date: String): String {
    if (date.isBlank()) return "-"
    return LocalDate.parse(date).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
}

/** The month a paid invoice was paid in (Malaysia time), or null if not paid. */
fun paidMonth(payment: Payment): YearMonth? =
    parseDateTime(payment.paidAt)?.let { YearMonth.from(it) }

private fun parseDateTime(isoDateTime: String?): java.time.ZonedDateTime? {
    if (isoDateTime.isNullOrBlank()) return null
    return runCatching { OffsetDateTime.parse(isoDateTime).atZoneSameInstant(CLINIC_ZONE) }.getOrNull()
}

fun paymentStatusLabel(status: PaymentStatus): String = when (status) {
    PaymentStatus.PENDING -> "Pending"
    PaymentStatus.PAID -> "Paid"
}

fun paymentStatusTone(status: PaymentStatus): StatusTone = when (status) {
    PaymentStatus.PENDING -> StatusTone.WARNING
    PaymentStatus.PAID -> StatusTone.SUCCESS
}

// "Card •••• 4242" or "Cash"
fun paymentMethodLabel(payment: Payment): String = when (payment.method) {
    PaymentMethod.CARD -> "Card •••• ${payment.cardLast4 ?: "----"}"
    PaymentMethod.CASH -> "Cash"
    null -> "-"
}

// "Scaling, Filling"
fun itemNames(payment: Payment): String {
    if (payment.items.isEmpty()) return "Dental treatment"
    return payment.items.joinToString(", ") { it.serviceName }
}

/** Label on the left, money on the right. Bold for the total line. */
@Composable
fun MoneyRow(label: String, amount: String, isTotal: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = if (isTotal) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (isTotal) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isTotal) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = amount,
            style = if (isTotal) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (isTotal) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isTotal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Shows "4242424242424242" as "4242 4242 4242 4242" without changing what is stored,
 * so the cursor stays where the user is typing.
 */
object CardNumberTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val shown = CardValidator.formatNumber(digits)
        val mapping = object : OffsetMapping {
            // a space is added after every 4 digits
            override fun originalToTransformed(offset: Int): Int =
                (offset + if (offset > 0) (offset - 1) / 4 else 0).coerceAtMost(shown.length)

            // spaces sit at positions 4, 9, 14
            override fun transformedToOriginal(offset: Int): Int =
                (offset - offset / 5).coerceIn(0, digits.length)
        }
        return TransformedText(AnnotatedString(shown), mapping)
    }
}

/** Shows "1228" as "12/28" without changing what is stored. */
object ExpiryTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val shown = CardValidator.formatExpiry(digits)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                (if (offset <= 2) offset else offset + 1).coerceAtMost(shown.length)

            override fun transformedToOriginal(offset: Int): Int =
                (if (offset <= 2) offset else offset - 1).coerceIn(0, digits.length)
        }
        return TransformedText(AnnotatedString(shown), mapping)
    }
}

// blocks screenshots / screen recording / recent-apps preview while the card form is open
@Composable
fun SecureScreen() {
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
