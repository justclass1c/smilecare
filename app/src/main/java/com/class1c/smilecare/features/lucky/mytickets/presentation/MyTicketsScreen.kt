package com.class1c.smilecare.features.lucky.mytickets.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.LuckyDrawRules
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.lucky.components.WinCard
import com.class1c.smilecare.features.payments.components.clinicToday
import com.class1c.smilecare.features.payments.components.formatDateTime
import com.class1c.smilecare.ui.components.EmptyState
import com.class1c.smilecare.ui.components.MetricCard
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.StatusPill
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.TextAction

/** Patient's own tickets and prizes. */
@Composable
fun MyTicketsScreen(
    state: MyTicketsUIState,
    onEvent: (MyTicketsEvent) -> Unit,
    onBackClick: () -> Unit = {},
) {
    val today = clinicToday()

    SmileScreen(
        title = "My lucky draw tickets",
        onBackClick = onBackClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard(
                label = "Tickets earned",
                value = state.tickets.size.toString(),
                hint = "1 per paid invoice",
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = "In the pool",
                value = state.ticketsInPool.toString(),
                hint = "Waiting for a draw",
                modifier = Modifier.weight(1f),
            )
        }

        if (state.errorMessage != null) {
            NoticeCard(text = state.errorMessage, title = "Could not load your tickets", tone = StatusTone.DANGER)
            TextAction(text = "Try again", onClick = { onEvent(MyTicketsEvent.Refresh) })
        }

        if (state.isLoading && state.tickets.isEmpty()) {
            LoadingRow(text = "Loading your tickets...")
        }

        SectionTitle(title = "My prizes")
        if (state.wins.isEmpty()) {
            Text(
                text = "No prizes yet. Every ticket in the pool has a chance in the next monthly draw.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            state.wins.forEach { win -> WinCard(win = win, today = today, showPatient = false) }
        }

        SectionTitle(title = "My tickets")
        if (state.tickets.isEmpty() && !state.isLoading) {
            EmptyState(
                title = "No tickets yet",
                message = "You get 1 ticket for every invoice you pay.",
                icon = Icons.Filled.ConfirmationNumber,
            )
        } else {
            SmileCard {
                state.tickets.forEach { ticket ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = ticket.entryID,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "From ${ticket.sourceID} · ${formatDateTime(ticket.earnedAt).substringBefore(",")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(
                            text = if (ticket.used) "Won" else "In pool",
                            tone = if (ticket.used) StatusTone.SUCCESS else StatusTone.INFO,
                        )
                    }
                }
            }
        }

        NoticeCard(
            text = "Tickets stay in the pool until they win. Prizes are valid for ${LuckyDrawRules.VALID_DAYS} days " +
                "and reception applies them to your next invoice.",
        )
    }
}
