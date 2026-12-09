package com.class1c.smilecare.features.payments.invoicedetail.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.Payment
import com.class1c.smilecare.domain.model.PaymentStatus
import com.class1c.smilecare.domain.model.user.UserRole
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.payments.components.MoneyRow
import com.class1c.smilecare.features.payments.components.formatDateTime
import com.class1c.smilecare.features.payments.components.formatDay
import com.class1c.smilecare.features.payments.components.formatMoney
import com.class1c.smilecare.features.payments.components.paymentMethodLabel
import com.class1c.smilecare.features.payments.components.paymentStatusLabel
import com.class1c.smilecare.features.payments.components.paymentStatusTone
import com.class1c.smilecare.ui.components.DetailRow
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.OutlineButton
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileAlertDialog
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileDivider
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.StatusPill
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.SuccessBanner
import com.class1c.smilecare.ui.components.TextAction

/**
 * One invoice. Patient: pay by card (or pay cash at the counter).
 * Nurse: confirm cash received. Paid invoices show the receipt.
 */
@Composable
fun InvoiceDetailScreen(
    role: UserRole,
    paymentId: String,
    state: InvoiceDetailUIState,
    onEvent: (InvoiceDetailEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onPayByCardClick: () -> Unit = {},
    onDoneClick: () -> Unit = {}, // back to the list this invoice was opened from
) {
    // runs again when coming back from Pay by card, so the status is fresh
    LaunchedEffect(Unit) {
        onEvent(InvoiceDetailEvent.Load(paymentId))
    }

    SmileScreen(
        title = if (state.payment?.status == PaymentStatus.PAID) "Receipt" else "Invoice",
        onBackClick = onBackClick,
    ) {
        val payment = state.payment

        if (payment == null) {
            if (state.errorMessage != null) {
                NoticeCard(
                    text = state.errorMessage,
                    title = "Could not load this invoice",
                    tone = StatusTone.DANGER,
                )
                TextAction(text = "Try again", onClick = { onEvent(InvoiceDetailEvent.Load(paymentId)) })
            } else {
                LoadingRow(text = "Loading invoice...")
            }
            return@SmileScreen
        }

        if (state.successMessage != null) {
            SuccessBanner(state.successMessage)
        }

        InvoiceHeader(payment = payment)

        SectionTitle(title = "Summary")
        SmileCard {
            payment.items.forEach { item ->
                MoneyRow(label = item.serviceName, amount = formatMoney(item.price))
            }
            SmileDivider()
            MoneyRow(label = "Subtotal", amount = formatMoney(payment.subtotal))
            if (payment.insuranceDiscount > 0) {
                MoneyRow(label = "Insurance (50%)", amount = "- ${formatMoney(payment.insuranceDiscount)}")
            }
            if (payment.prizeDiscount > 0) {
                MoneyRow(label = "Lucky draw prize", amount = "- ${formatMoney(payment.prizeDiscount)}")
            }
            SmileDivider()
            MoneyRow(
                label = if (payment.status == PaymentStatus.PAID) "Total paid" else "Total due",
                amount = formatMoney(payment.totalAmount),
                isTotal = true,
            )
        }

        SectionTitle(title = "Details")
        SmileCard {
            DetailRow(label = "Visit date", value = formatDay(payment.appointmentDate))
            SmileDivider()
            DetailRow(label = "Appointment", value = payment.appointmentID)
            SmileDivider()
            DetailRow(label = "Issued", value = formatDateTime(payment.issuedAt))
            if (payment.status == PaymentStatus.PAID) {
                SmileDivider()
                DetailRow(label = "Paid", value = formatDateTime(payment.paidAt))
                SmileDivider()
                DetailRow(label = "Method", value = paymentMethodLabel(payment))
            }
        }

        if (state.errorMessage != null) {
            NoticeCard(text = state.errorMessage, tone = StatusTone.DANGER)
        }

        when {
            payment.status == PaymentStatus.PAID -> {
                NoticeCard(
                    text = "Paid in full. This receipt stays in your history for 60 days after payment.",
                    tone = StatusTone.SUCCESS,
                )
                PrimaryButton(text = "Done", onClick = onDoneClick)
            }

            // a zero total (e.g. a free-service prize covered it) still needs to be closed by reception
            role == UserRole.PATIENT -> {
                if (payment.totalAmount > 0) {
                    PrimaryButton(
                        text = "Pay ${formatMoney(payment.totalAmount)} by card",
                        onClick = onPayByCardClick,
                        leadingIcon = Icons.Filled.CreditCard,
                    )
                }
                NoticeCard(
                    text = if (payment.totalAmount > 0) {
                        "Prefer cash? Pay at the reception counter and reception will mark this invoice as paid."
                    } else {
                        "Nothing to pay: your prize covers this invoice. Reception will close it at the counter."
                    },
                    icon = Icons.Filled.Payments,
                )
            }

            role == UserRole.NURSE -> {
                PrimaryButton(
                    text = if (state.isSaving) "Saving..." else "Confirm cash received",
                    enabled = !state.isSaving,
                    onClick = { onEvent(InvoiceDetailEvent.ShowCashDialog) },
                    leadingIcon = Icons.Filled.Payments,
                )
                NoticeCard(
                    text = "Only confirm after the patient has paid at the counter. " +
                        "If the patient will pay by card in the app, just tap Done.",
                )
                // leaves the invoice unpaid for the patient to pay
                OutlineButton(text = "Done", onClick = onDoneClick)
            }
        }
    }

    val payment = state.payment
    if (state.showCashDialog && payment != null) {
        SmileAlertDialog(
            title = "Cash received?",
            message = "Confirm that ${payment.patientName.ifBlank { "the patient" }} paid " +
                "${formatMoney(payment.totalAmount)} in cash. This cannot be undone.",
            confirmLabel = "Confirm payment",
            onConfirmClick = { onEvent(InvoiceDetailEvent.ConfirmCash) },
            onDismissClick = { onEvent(InvoiceDetailEvent.DismissCashDialog) },
        )
    }
}

@Composable
private fun InvoiceHeader(payment: Payment) {
    SmileCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = payment.paymentID,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = payment.patientName.ifBlank { "Invoice" },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                StatusPill(text = paymentStatusLabel(payment.status), tone = paymentStatusTone(payment.status))
            }
        }
    }
}
