package com.class1c.smilecare.features.inventory.equipmentdetail.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.STATUS_DUE_SOON
import com.class1c.smilecare.domain.model.STATUS_OVERDUE
import com.class1c.smilecare.domain.model.STATUS_UNDER_REPAIR
import com.class1c.smilecare.domain.model.formatMaintenanceDate
import com.class1c.smilecare.domain.model.parseMaintenanceDate
import com.class1c.smilecare.ui.components.DetailRow
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.OutlineButton
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileAlertDialog
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.StatusPill
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.TextAction
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Maintenance view for one asset. The status is read-only because it is derived
 * automatically from the maintenance date; this screen only lets the user
 * adjust that date or start/finish maintenance.
 */
@Composable
fun EquipmentDetailScreen(
    equipmentName: String,
    state: EquipmentDetailUIState,
    onEvent: (EquipmentDetailEvent) -> Unit,
    onLoad: (String) -> Unit,
    onBackClick: () -> Unit = {},
    onFinished: () -> Unit = {},
) {
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(equipmentName) {
        onLoad(equipmentName)
    }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) showDatePicker = false
    }
    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) onFinished()
    }

    SmileScreen(
        title = "Maintenance",
        onBackClick = onBackClick,
    ) {
        Text(
            text = "Check the maintenance date or record the asset's repair.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (state.isLoading) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator()
                Text(
                    text = "Loading asset...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (state.equipmentName.isEmpty() && state.errorMessage != null) {
            NoticeCard(
                text = state.errorMessage,
                title = "Could not load this asset",
                tone = StatusTone.DANGER,
            )
            TextAction(
                text = "Try again",
                onClick = { onEvent(EquipmentDetailEvent.Reload) },
            )
        } else {
            if (state.errorMessage != null) {
                NoticeCard(
                    text = state.errorMessage,
                    title = "Something went wrong",
                    tone = StatusTone.DANGER,
                )
            }

            SectionTitle(title = "Asset")
            SmileCard {
                DetailRow(label = "Equipment ID", value = state.equipmentID)
                DetailRow(label = "Name", value = state.equipmentName)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    StatusPill(
                        text = state.status,
                        tone = equipmentStatusTone(state.status),
                    )
                }
                DetailRow(
                    label = "Next maintenance",
                    value = formatMaintenanceDate(state.maintenanceDate),
                )
            }

            SectionTitle(title = "Maintenance")
            SmileCard {
                if (state.status == STATUS_UNDER_REPAIR) {
                    PrimaryButton(
                        text = if (state.isSaving) "Saving..." else "Complete maintenance",
                        onClick = { onEvent(EquipmentDetailEvent.CompleteMaintenance) },
                        enabled = !state.isSaving,
                        leadingIcon = Icons.Filled.Check,
                    )
                    Text(
                        text = "Completing maintenance schedules the next check one month " +
                            "from today and returns the status to Operational.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    OutlineButton(
                        text = "Start maintenance",
                        onClick = { onEvent(EquipmentDetailEvent.StartMaintenance) },
                        leadingIcon = Icons.Filled.Build,
                    )
                    Text(
                        text = "Starting maintenance sets the status to Under repair until " +
                            "it is completed.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlineButton(
                    text = "Change maintenance date",
                    onClick = { showDatePicker = true },
                    leadingIcon = Icons.Filled.CalendarMonth,
                )
            }

            OutlineButton(
                text = "Delete asset",
                onClick = { onEvent(EquipmentDetailEvent.RequestDelete) },
                leadingIcon = Icons.Filled.Delete,
            )
        }
    }


    if (state.showDeleteDialog) {
        SmileAlertDialog(
            title = "Delete this asset?",
            message = "\"${state.equipmentName}\" will be removed from the equipment " +
                "register. This cannot be undone.",
            confirmLabel = "Delete",
            onConfirmClick = { onEvent(EquipmentDetailEvent.ConfirmDelete) },
            dismissLabel = "Cancel",
            onDismissClick = { onEvent(EquipmentDetailEvent.DismissDelete) },
            tone = StatusTone.DANGER,
        )
    }

    if (showDatePicker) {
        MaintenanceDateDialog(
            initialDate = state.maintenanceDate,
            onDismiss = { showDatePicker = false },
            onConfirm = { date ->
                showDatePicker = false
                onEvent(EquipmentDetailEvent.UpdateMaintenanceDate(date))
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaintenanceDateDialog(
    initialDate: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val initialMillis = remember(initialDate) {
        parseMaintenanceDate(initialDate)
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli()
    }
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    val date = millis?.let {
                        Instant.ofEpochMilli(it)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                    }
                    if (date != null) onConfirm(date.toString())
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

private fun equipmentStatusTone(status: String): StatusTone = when (status) {
    STATUS_OVERDUE -> StatusTone.DANGER
    STATUS_DUE_SOON -> StatusTone.WARNING
    STATUS_UNDER_REPAIR -> StatusTone.INFO
    else -> StatusTone.SUCCESS
}
