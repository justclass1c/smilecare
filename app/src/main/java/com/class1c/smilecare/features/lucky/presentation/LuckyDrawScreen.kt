package com.class1c.smilecare.features.lucky.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.LuckyDrawRules
import com.class1c.smilecare.domain.model.user.UserRole
import com.class1c.smilecare.features.appointments.components.LoadingRow
import com.class1c.smilecare.features.lucky.components.PasswordConfirmField
import com.class1c.smilecare.features.lucky.components.WinCard
import com.class1c.smilecare.features.lucky.components.tierLabel
import com.class1c.smilecare.features.lucky.components.tierTone
import com.class1c.smilecare.features.payments.components.clinicThisMonth
import com.class1c.smilecare.features.payments.components.clinicToday
import com.class1c.smilecare.features.payments.components.formatDateTime
import com.class1c.smilecare.navigation.Route
import com.class1c.smilecare.ui.components.EmptyState
import com.class1c.smilecare.ui.components.MetricCard
import com.class1c.smilecare.ui.components.NoticeCard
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
import java.time.format.TextStyle
import java.util.Locale

/**
 * Monthly lucky draw for the nurse: tickets in the pool, run this month's draw
 * (password confirm), the prize table and every winner so far.
 */
@Composable
fun LuckyDrawScreen(
    state: LuckyDrawUIState,
    onEvent: (LuckyDrawEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onNavigate: (Route) -> Unit = {},
) {
    val month = clinicThisMonth()
    val monthName = month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    val today = clinicToday()

    SmileScreen(
        role = UserRole.NURSE,
        currentRoute = Route.LuckyDraw,
        title = "Lucky draw",
        onBackClick = onBackClick,
        onNavigate = onNavigate,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                StatusPill(
                    text = if (state.thisMonthDraw == null) "Draw open" else "Drawn this month",
                    tone = if (state.thisMonthDraw == null) StatusTone.SUCCESS else StatusTone.NEUTRAL,
                )
                Text(
                    text = "A little extra reason to smile.",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${monthName.uppercase()} ${month.year} REWARDS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricCard(
                label = "Tickets in pool",
                value = state.poolSize.toString(),
                hint = "1 per paid invoice",
                modifier = Modifier.weight(1f),
            )
            MetricCard(
                label = "This month",
                value = if (state.thisMonthDraw == null) "Open" else "Done",
                hint = state.thisMonthDraw?.let { "Drawn ${formatDateTime(it.drawnAt).substringBefore(",")}" }
                    ?: "Not drawn yet",
                modifier = Modifier.weight(1f),
            )
        }

        if (state.errorMessage != null) {
            NoticeCard(text = state.errorMessage, title = "Something went wrong", tone = StatusTone.DANGER)
            TextAction(text = "Try again", onClick = { onEvent(LuckyDrawEvent.Refresh) })
        }

        // winners of the draw that was just run
        if (state.lastDrawWins.isNotEmpty()) {
            SuccessBanner("Draw complete: ${state.lastDrawWins.size} winner(s) this month.")
            state.lastDrawWins.forEach { win -> WinCard(win = win, today = today, showPatient = true) }
        }

        SectionTitle(title = "Run this month's draw")
        when {
            state.isLoading && state.wins.isEmpty() && state.poolSize == 0 -> LoadingRow(text = "Loading...")

            state.thisMonthDraw != null -> NoticeCard(
                text = "The $monthName draw has been run (${state.thisMonthDraw.winnerCount} winner(s)). " +
                    "The next draw opens next month.",
            )

            state.poolSize == 0 -> NoticeCard(
                text = "No tickets in the pool yet. Patients get 1 ticket for every paid invoice.",
            )

            else -> {
                SmileCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Winners",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "1 to ${state.maxWinners}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onEvent(LuckyDrawEvent.RemoveWinner) },
                                enabled = state.winnerCount > 1,
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Fewer winners")
                            }
                            Text(
                                text = state.winnerCount.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            IconButton(
                                onClick = { onEvent(LuckyDrawEvent.AddWinner) },
                                enabled = state.winnerCount < state.maxWinners,
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "More winners")
                            }
                        }
                    }
                }
                PrimaryButton(
                    text = if (state.isDrawing) "Drawing..." else "Run draw",
                    enabled = !state.isDrawing,
                    onClick = { onEvent(LuckyDrawEvent.ShowConfirm) },
                    leadingIcon = Icons.Filled.CardGiftcard,
                )
            }
        }

        SectionTitle(title = "Prizes")
        SmileCard {
            LuckyDrawRules.PRIZES.forEachIndexed { index, prize ->
                if (index > 0) SmileDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(text = tierLabel(prize.tier), tone = tierTone(prize.tier))
                        Text(text = prize.description, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        text = prize.chance,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        SectionTitle(title = "Draw history")
        if (state.wins.isEmpty()) {
            EmptyState(
                title = "No winners yet",
                message = "Winners show up here after the first draw.",
                icon = Icons.Filled.CardGiftcard,
            )
        } else {
            state.wins.forEach { win -> WinCard(win = win, today = today, showPatient = true) }
        }

        NoticeCard(
            text = "Prizes are valid for ${LuckyDrawRules.VALID_DAYS} days. Reception applies one prize " +
                "when issuing the winner's next invoice.",
        )
    }

    if (state.showConfirmDialog) {
        SmileAlertDialog(
            title = "Run the $monthName draw?",
            message = "${state.winnerCount} winner(s) will be picked from ${state.poolSize} ticket(s). " +
                "This can only be done once this month.",
            confirmLabel = if (state.isDrawing) "Drawing..." else "Run draw",
            onConfirmClick = { onEvent(LuckyDrawEvent.ConfirmDraw) },
            onDismissClick = { onEvent(LuckyDrawEvent.DismissConfirm) },
            extraContent = {
                PasswordConfirmField(
                    value = state.password,
                    onValueChange = { onEvent(LuckyDrawEvent.UpdatePassword(it)) },
                    errorText = state.invalidPassword,
                )
            },
        )
    }
}
