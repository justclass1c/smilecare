package com.class1c.smilecare.features.profile.changepassword.presentation

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTextField
import com.class1c.smilecare.ui.components.StatusTone

@Composable
fun ChangePasswordScreen(
    state: ChangePasswordUIState,
    onEvent: (ChangePasswordEvent) -> Unit,
    onBackClick: () -> Unit = {},
) {
    SmileScreen(
        title = "Change password",
        onBackClick = onBackClick,
    ) {
        Text(
            text = "Keep your account safe.",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Confirm your current password, then choose a new one.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        state.error?.let { error ->
            NoticeCard(text = error, tone = StatusTone.DANGER)
        }

        SectionTitle(title = "Password details")
        SmileCard {
            SmileTextField(
                label = "Current password *",
                value = state.currentPassword,
                onValueChange = { onEvent(ChangePasswordEvent.UpdateCurrentPassword(it)) },
                onBlur = { onEvent(ChangePasswordEvent.ValidateInput(ChangePasswordField.CURRENT)) },
                placeholder = "Enter your current password",
                isError = state.invalidCurrent != null,
                errorText = state.invalidCurrent,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
            )
            SmileTextField(
                label = "New password *",
                value = state.newPassword,
                onValueChange = { onEvent(ChangePasswordEvent.UpdateNewPassword(it)) },
                onBlur = { onEvent(ChangePasswordEvent.ValidateInput(ChangePasswordField.NEW)) },
                placeholder = "At least 8 characters with a number",
                isError = state.invalidNew != null,
                errorText = state.invalidNew,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
            )
            SmileTextField(
                label = "Confirm new password *",
                value = state.confirmPassword,
                onValueChange = { onEvent(ChangePasswordEvent.UpdateConfirmPassword(it)) },
                onBlur = { onEvent(ChangePasswordEvent.ValidateInput(ChangePasswordField.CONFIRM)) },
                placeholder = "Re-enter your new password",
                isError = state.invalidConfirm != null,
                errorText = state.invalidConfirm,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
            )
            Text(
                text = "Your password must include:\n" +
                    "- At least 8 characters\n" +
                    "- At least a number\n" +
                    "- At least a special character",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        PrimaryButton(
            text = if (state.isSaving) "Saving…" else "Change password",
            onClick = { onEvent(ChangePasswordEvent.SavePassword) },
            leadingIcon = Icons.Filled.Check,
            enabled = !state.isSaving,
        )
    }
}
