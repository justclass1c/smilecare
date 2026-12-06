package com.class1c.smilecare.features.inventory.equipmentdetail.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.domain.model.EQUIPMENT_STATUSES
import com.class1c.smilecare.ui.components.ChoiceCard
import com.class1c.smilecare.ui.components.DetailRow
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileAlertDialog
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.TextAction

/**
 * Equipment detail. Loads the asset from Supabase and lets the user switch its
 * status between the four supported states.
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
    LaunchedEffect(equipmentName) {
        onLoad(equipmentName)
    }
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onFinished()
    }
    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) onFinished()
    }

    SmileScreen(
        title = "Asset details",
        onBackClick = onBackClick,
    ) {
        Text(
            text = "Choose the status that matches this asset.",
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
                DetailRow(label = "Name", value = state.equipmentName)
                DetailRow(
                    label = "Location",
                    value = state.location.ifBlank { "No location set" },
                )
            }

            SectionTitle(title = "Status")
            EQUIPMENT_STATUSES.forEach { option ->
                ChoiceCard(
                    selected = state.status == option,
                    onClick = { onEvent(EquipmentDetailEvent.SelectStatus(option)) },
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            SmileCard {
                PrimaryButton(
                    text = if (state.isSaving) "Saving..." else "Save status",
                    onClick = { onEvent(EquipmentDetailEvent.SaveStatus) },
                    enabled = !state.isSaving,
                    leadingIcon = Icons.Filled.Check,
                )
            }

            OutlineButton(
                text = "Delete asset",
                onClick = { onEvent(EquipmentDetailEvent.RequestDelete) },
                leadingIcon = Icons.Filled.Delete,
            )
        }
    }
<<<<<<< Updated upstream
=======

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
>>>>>>> Stashed changes
}
