package com.class1c.smilecare.features.payments.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.LoyaltyWin
import com.class1c.smilecare.domain.model.LuckyDrawRules
import com.class1c.smilecare.domain.model.Payment
import com.class1c.smilecare.domain.model.PaymentStatus
import com.class1c.smilecare.domain.model.user.UserRole
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.payments.components.clinicThisMonth
import com.class1c.smilecare.features.payments.components.formatDay
import com.class1c.smilecare.features.payments.components.formatMoney
import com.class1c.smilecare.features.payments.components.itemNames
import com.class1c.smilecare.features.payments.components.paymentStatusLabel
import com.class1c.smilecare.features.payments.components.paymentStatusTone
import com.class1c.smilecare.navigation.Route
import com.class1c.smilecare.ui.components.BalanceCard
import com.class1c.smilecare.ui.components.EmptyState
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTabs
import com.class1c.smilecare.ui.components.StatusPill
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.TextAction
import java.time.format.TextStyle
import java.util.Locale

/**
 * Patient payments and reception billing share one screen. The role decides
 * the summary and whether a payment action is offered.
 */
@Composable
fun PaymentsScreen(
    role: UserRole,
    state: PaymentsUIState,
    onEvent: (PaymentsEvent) -> Unit,
    onInvoiceClick: (String) -> Unit = {},
    onMyTicketsClick: () -> Unit = {},
    onNavigate: (Route) -> Unit = {},
) {
    val nurses = role == UserRole.NURSE
    SmileScreen(
        role = role,
        currentRoute = Route.Payments,
        title = if (nurses) "Billing overview" else "My payments",
        onNavigate = onNavigate,
    ) {
        Text(
            text = if (nurses) {
                "Every payment, accounted for with care."
            } else {
                "Your care, clearly accounted for."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (nurses) {
            val month = clinicThisMonth().month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
            BalanceCard(
                label = "Collected this month",
                amount = formatMoney(state.collectedThisMonth),
                hint = "${state.paidThisMonthCount} invoice(s) paid in $month",
            )
        } else {
            BalanceCard(
                label = "Outstanding balance",
                amount = formatMoney(state.outstanding),
                hint = if (state.pendingCount == 0) {
                    "Nothing to pay. Thank you!"
                } else {
                    "${state.pendingCount} invoice(s) awaiting payment"
                },
                actionLabel = if (state.oldestPendingId != null) "Pay now" else null,
                onActionClick = { state.oldestPendingId?.let(onInvoiceClick) },
            )

            // lucky draw: show unused prizes, and a link to the patient's tickets
            if (state.prizes.isNotEmpty()) {
                PrizeCongratsCard(prizes = state.prizes)
            }
            TextAction(
                text = "My lucky draw tickets",
                onClick = onMyTicketsClick,
                icon = Icons.Filled.ConfirmationNumber,
            )
        }

        SmileTabs(
            options = listOf("All invoices", "Pending", "Paid"),
            selectedIndex = state.selectedTab,
            onSelect = { onEvent(PaymentsEvent.SwitchTab(it)) },
        )

        SectionTitle(title = if (nurses) "Recent invoices" else "Payment history")

        when {
            state.isLoading && state.payments.isEmpty() -> LoadingRow(text = "Loading invoices...")

            state.errorMessage != null -> {
                NoticeCard(
                    text = state.errorMessage,
                    title = "Could not load payments",
                    tone = StatusTone.DANGER,
                )
                TextAction(text = "Try again", onClick = { onEvent(PaymentsEvent.Refresh) })
            }

            state.visiblePayments.isEmpty() -> EmptyState(
                title = when (state.selectedTab) {
                    1 -> "No pending invoices"
                    2 -> "No paid invoices"
                    else -> "No invoices yet"
                },
                message = if (nurses) {
                    "Invoices appear here once they are issued from a completed appointment."
                } else {
                    "Your invoices appear here after your visit."
                },
                icon = Icons.AutoMirrored.Filled.ReceiptLong,
            )

            else -> state.visiblePayments.forEach { payment ->
                InvoiceCard(
                    payment = payment,
                    showPatient = nurses,
                    onClick = { onInvoiceClick(payment.paymentID) },
                )
            }
        }

        NoticeCard(
            text = if (nurses) {
                "Paid invoices are kept for 60 days after payment, then removed from this list automatically."
            } else {
                "Card details are never stored. Paid invoices stay in your history for 60 days."
            },
        )
    }
}

@Composable
private fun PrizeCongratsCard(prizes: List<LoyaltyWin>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    text = "Congratulations, you won the lucky draw!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            prizes.forEach { prize ->
                Text(
                    text = "• ${prize.description} (${LuckyDrawRules.valueLabel(prize)}), " +
                        "valid until ${formatDay(prize.expiryDate)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            Text(
                text = "Reception can apply one prize to your next invoice.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

@Composable
private fun InvoiceCard(payment: Payment, showPatient: Boolean, onClick: () -> Unit) {
    SmileCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = payment.paymentID,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StatusPill(text = paymentStatusLabel(payment.status), tone = paymentStatusTone(payment.status))
        }
        Text(
            text = itemNames(payment),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (showPatient && payment.patientName.isNotBlank()) {
            Text(
                text = payment.patientName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Visit ${formatDay(payment.appointmentDate)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatMoney(payment.totalAmount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (payment.status == PaymentStatus.PENDING) {
            TextAction(text = if (showPatient) "View invoice" else "Pay invoice", onClick = onClick)
        }
    }
}
