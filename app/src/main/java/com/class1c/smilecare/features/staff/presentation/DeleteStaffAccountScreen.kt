package com.class1c.smilecare.features.staff.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.model.user.Nurse
import com.class1c.smilecare.ui.components.Avatar
import com.class1c.smilecare.ui.components.DetailRow
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.SmileAlertDialog
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTextField
import com.class1c.smilecare.ui.components.StatusTone

/**
 * Delete-user confirmation, shown over the staff detail summary.
 */
@Composable
fun DeleteStaffAccountScreen(
    state: DeleteStaffAccountUIState,
    onEvent: (DeleteStaffAccountEvent) -> Unit,
    onBackClick: () -> Unit = {},
) {
    SmileScreen(
        title = "User details",
        onBackClick = onBackClick,
    ) {
        state.error?.let { error ->
            NoticeCard(text = error, tone = StatusTone.DANGER)
        }

        val user = state.user
        if (user != null) {
            SmileCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(initials = initials(user.name), size = 60.dp)
                    Column {
                        Text(
                            text = user.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            NoticeCard(title = "Contact & account details", text = "Confirm the details below before deleting.")
            SmileCard {
                DetailRow(label = "Email", value = user.email)
                DetailRow(label = "Phone", value = user.phoneNo)
                DetailRow(label = "NRIC", value = user.nric)
                DetailRow(label = "Role", value = when (user) {
                    is Dentist -> "Dentist"
                    is Nurse -> "Nurse"
                    else -> "Patient"
                })
                DetailRow(label = "Staff ID", value = when (user) {
                    is Dentist -> user.dentistId
                    is Nurse -> user.nurseId
                    else -> "-"
                })
            }
        }
    }

    if (state.showDialog) {
        SmileAlertDialog(
            title = "Delete ${state.user?.name ?: "this account"}?",
            message = "Their past appointments and payment records will be kept.",
            confirmLabel = if (state.isDeleting) "Deleting…" else "Delete",
            dismissLabel = "Cancel",
            tone = StatusTone.DANGER,
            onConfirmClick = { onEvent(DeleteStaffAccountEvent.ConfirmDelete) },
            onDismissClick = { onEvent(DeleteStaffAccountEvent.DismissDelete) },
            extraContent = {
                SmileTextField(
                    label = "Your password",
                    value = state.password,
                    onValueChange = { onEvent(DeleteStaffAccountEvent.UpdatePassword(it)) },
                    placeholder = "Enter your password to confirm",
                    isError = state.invalidPassword != null,
                    errorText = state.invalidPassword,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                NoticeCard(
                    text = "This removes their account access.",
                    tone = StatusTone.WARNING,
                )
            },
        )
    }
}

private fun initials(name: String): String = name
    .trim()
    .split(Regex("\\s+"))
    .filter { it.isNotBlank() }
    .take(2)
    .joinToString("") { it.first().uppercase() }
    .ifEmpty { "?" }
