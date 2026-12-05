package com.class1c.smilecare.features.lucky.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.LoyaltyWin
import com.class1c.smilecare.domain.model.LuckyDrawRules
import com.class1c.smilecare.domain.model.PrizeTier
import com.class1c.smilecare.domain.model.WinStatus
import com.class1c.smilecare.features.payments.components.formatDay
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileTextField
import com.class1c.smilecare.ui.components.StatusPill
import com.class1c.smilecare.ui.components.StatusTone
import java.time.LocalDate

// small helpers shared by the lucky draw screens

fun tierLabel(tier: PrizeTier): String = when (tier) {
    PrizeTier.COMMON -> "Common"
    PrizeTier.UNCOMMON -> "Uncommon"
    PrizeTier.RARE -> "Rare"
}

fun tierTone(tier: PrizeTier): StatusTone = when (tier) {
    PrizeTier.COMMON -> StatusTone.NEUTRAL
    PrizeTier.UNCOMMON -> StatusTone.INFO
    PrizeTier.RARE -> StatusTone.WARNING
}

fun winStatusLabel(status: WinStatus): String = when (status) {
    WinStatus.UNUSED -> "Unused"
    WinStatus.REDEEMED -> "Redeemed"
    WinStatus.EXPIRED -> "Expired"
}

fun winStatusTone(status: WinStatus): StatusTone = when (status) {
    WinStatus.UNUSED -> StatusTone.SUCCESS
    WinStatus.REDEEMED -> StatusTone.INFO
    WinStatus.EXPIRED -> StatusTone.NEUTRAL
}

/** One prize won. [showPatient] for the nurse's history. */
@Composable
fun WinCard(win: LoyaltyWin, today: LocalDate, showPatient: Boolean) {
    val status = win.status(today)
    SmileCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${win.winID} · ${win.drawID}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StatusPill(text = winStatusLabel(status), tone = winStatusTone(status))
        }
        if (showPatient && win.patientName.isNotBlank()) {
            Text(
                text = win.patientName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(text = tierLabel(win.tier), tone = tierTone(win.tier))
            Text(
                text = "${win.description} · ${LuckyDrawRules.valueLabel(win)}",
                style = if (showPatient) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                fontWeight = if (showPatient) FontWeight.Normal else FontWeight.SemiBold,
            )
        }
        Text(
            text = when (status) {
                WinStatus.REDEEMED -> "Used on invoice ${win.redeemedPaymentID}"
                WinStatus.EXPIRED -> "Drawn ${formatDay(win.drawDate)} · expired ${formatDay(win.expiryDate)}"
                WinStatus.UNUSED -> "Drawn ${formatDay(win.drawDate)} · valid until ${formatDay(win.expiryDate)}"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Password box used to confirm the draw and applying a prize. */
@Composable
fun PasswordConfirmField(value: String, onValueChange: (String) -> Unit, errorText: String?) {
    SmileTextField(
        label = "Your password",
        value = value,
        onValueChange = onValueChange,
        placeholder = "Enter your password to confirm",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation(),
        isError = errorText != null,
        errorText = errorText,
    )
}
