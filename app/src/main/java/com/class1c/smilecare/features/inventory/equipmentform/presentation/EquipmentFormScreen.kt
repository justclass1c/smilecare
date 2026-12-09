package com.class1c.smilecare.features.inventory.equipmentform.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.font.FontWeight
import com.class1c.smilecare.domain.model.STATUS_OPERATIONAL
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTextField
import com.class1c.smilecare.ui.components.StatusTone

/**
 * Create form for a clinic asset. Validation is presented from the state's error
 * fields; [onSaved] fires once the repository accepted the new record.
 *
 * The id and status are assigned by the system. Only the maintenance date can
 * be adjusted, and it defaults to one month from today.
 */
@Composable
fun EquipmentFormScreen(
    state: EquipmentFormUIState,
    onEvent: (EquipmentFormEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onSaved: () -> Unit = {},
) {
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onSaved()
    }

    SmileScreen(
        title = "Add equipment",
        onBackClick = onBackClick,
    ) {
        Text(
            text = "Keep every chair, drill and X-ray ready for care.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Register a new asset so maintenance stays on schedule.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "Fields marked * are required.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (state.invalidName != null || state.invalidMaintenanceDate != null) {
            NoticeCard(
                text = "Please check the highlighted fields below.",
                title = "A few details need your attention",
                tone = StatusTone.DANGER,
            )
        }

        if (state.errorMessage != null) {
            NoticeCard(
                text = state.errorMessage,
                title = "Could not save the asset",
                tone = StatusTone.DANGER,
            )
        }

        SectionTitle(title = "Equipment details")
        SmileTextField(
            label = "Equipment ID",
            value = state.equipmentID.ifBlank { "Generating..." },
            readOnly = true,
        )

        SmileTextField(
            label = "Name *",
            value = state.name,
            onValueChange = { onEvent(EquipmentFormEvent.UpdateName(it)) },
            onBlur = { onEvent(EquipmentFormEvent.ValidateInput(EquipmentFormField.NAME)) },
            placeholder = "e.g. Dental chair",
            isError = state.invalidName != null,
            errorText = state.invalidName,
        )

        SmileTextField(
            label = "Status",
            value = STATUS_OPERATIONAL,
            readOnly = true,
        )

        SmileTextField(
            label = "Next maintenance date *",
            value = state.maintenanceDate,
            onValueChange = { onEvent(EquipmentFormEvent.UpdateMaintenanceDate(it)) },
            onBlur = {
                onEvent(EquipmentFormEvent.ValidateInput(EquipmentFormField.MAINTENANCE_DATE))
            },
            placeholder = "yyyy-MM-dd",
            isError = state.invalidMaintenanceDate != null,
            errorText = state.invalidMaintenanceDate,
        )

        SmileCard {
            PrimaryButton(
                text = if (state.isSaving) "Saving..." else "Save equipment",
                onClick = { onEvent(EquipmentFormEvent.SaveEquipment) },
                enabled = !state.isSaving,
                leadingIcon = Icons.Filled.Check,
            )
            Text(
                text = "The new asset is added to the equipment register. Its status " +
                    "is updated automatically from the maintenance date.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
