package com.class1c.smilecare.features.payments.issueinvoice.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.font.FontWeight
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.appointments.components.formatDate
import com.class1c.smilecare.features.payments.components.MoneyRow
import com.class1c.smilecare.features.payments.components.formatMoney
import com.class1c.smilecare.ui.components.DetailRow
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.OutlineButton
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileAlertDialog
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileDivider
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.StatusTone

/**
 * Nurse issues the invoice for a completed appointment. The amounts shown are a
 * preview; the database works out the real total when the invoice is issued.
 */
@Composable
fun IssueInvoiceScreen(
    appointmentId: String,
    state: IssueInvoiceUIState,
    onEvent: (IssueInvoiceEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onIssued: (String) -> Unit = {},
    onViewInvoiceClick: (String) -> Unit = {},
) {
    LaunchedEffect(Unit) {
        onEvent(IssueInvoiceEvent.Load(appointmentId))
    }
    // go straight to the new invoice once it is created
    LaunchedEffect(state.issuedPaymentId) {
        state.issuedPaymentId?.let(onIssued)
    }

    SmileScreen(
        title = "Issue invoice",
        onBackClick = onBackClick,
    ) {
        val appointment = state.appointment
        val breakdown = state.breakdown

        if (state.isLoading) {
            LoadingRow(text = "Loading appointment...")
            return@SmileScreen
        }
        if (appointment == null || breakdown == null) {
            NoticeCard(
                text = state.errorMessage ?: "This appointment could not be found.",
                title = "Could not load this appointment",
                tone = StatusTone.DANGER,
            )
            return@SmileScreen
        }

        Text(
            text = "Every visit, billed fairly.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )

        SmileCard {
            DetailRow(label = "Patient", value = appointment.patientName)
            SmileDivider()
            DetailRow(label = "Appointment", value = appointment.appointmentID)
            SmileDivider()
            DetailRow(label = "Visit date", value = formatDate(appointment.date))
            SmileDivider()
            DetailRow(label = "Dentist", value = appointment.dentistName)
            SmileDivider()
            DetailRow(label = "Insurance", value = if (state.hasInsurance) "Yes · 50% off" else "No")
        }

        // already issued: nothing to do here except open it
        if (state.existingPaymentId != null) {
            NoticeCard(
                text = "Invoice ${state.existingPaymentId} has already been issued for this appointment.",
                tone = StatusTone.SUCCESS,
            )
            PrimaryButton(
                text = "View invoice",
                onClick = { onViewInvoiceClick(state.existingPaymentId) },
                leadingIcon = Icons.AutoMirrored.Filled.ReceiptLong,
            )
            return@SmileScreen
        }

        SectionTitle(title = "Services rendered")
        SmileCard {
            appointment.services.forEach { service ->
                MoneyRow(label = service.serviceName, amount = formatMoney(service.price.toDouble()))
            }
            SmileDivider()
            MoneyRow(label = "Subtotal", amount = formatMoney(breakdown.subtotal))
            if (breakdown.insuranceDiscount > 0) {
                MoneyRow(label = "Insurance (50%)", amount = "- ${formatMoney(breakdown.insuranceDiscount)}")
            }
            SmileDivider()
            MoneyRow(label = "Total", amount = formatMoney(breakdown.total), isTotal = true)
        }

        if (state.blockedReason != null) {
            NoticeCard(
                text = state.blockedReason,
                title = "This appointment cannot be invoiced",
                tone = StatusTone.WARNING,
            )
            return@SmileScreen
        }

        if (state.errorMessage != null) {
            NoticeCard(
                text = state.errorMessage,
                title = "We couldn't issue this invoice",
                tone = StatusTone.DANGER,
            )
        }

        PrimaryButton(
            text = if (state.isSaving) "Issuing..." else "Issue invoice",
            enabled = !state.isSaving,
            onClick = { onEvent(IssueInvoiceEvent.ShowConfirm) },
            leadingIcon = Icons.AutoMirrored.Filled.ReceiptLong,
        )
        OutlineButton(text = "Not now", onClick = onBackClick)

        NoticeCard(
            text = "Prices are copied into the invoice, so later catalogue changes do not affect it. " +
                "An issued invoice cannot be edited.",
        )
    }

    if (state.showConfirmDialog && state.breakdown != null) {
        SmileAlertDialog(
            title = "Issue this invoice?",
            message = "The patient will be billed ${formatMoney(state.breakdown.total)}. " +
                "An issued invoice cannot be changed.",
            confirmLabel = "Issue invoice",
            onConfirmClick = { onEvent(IssueInvoiceEvent.ConfirmIssue) },
            onDismissClick = { onEvent(IssueInvoiceEvent.DismissConfirm) },
        )
    }
}
