package com.class1c.smilecare.features.profile.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.model.user.User
import com.class1c.smilecare.domain.model.user.UserRole
import com.class1c.smilecare.navigation.Route
import com.class1c.smilecare.ui.components.Avatar
import com.class1c.smilecare.ui.components.DetailRow
import com.class1c.smilecare.ui.components.LogoutAction
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.OutlineButton
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.RoleBadge
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileAlertDialog
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileDivider
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTextField
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.TextAction

/**
 * Profile for every role. Dentists have read-only details; patients and
 * reception can edit their own information.
 */
@Composable
fun ProfileScreen(
    state: ProfileUIState,
    onEvent: (ProfileEvent) -> Unit,
    onEditProfileClick: () -> Unit = {},
    onChangePasswordClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onNavigate: (Route) -> Unit = {},
) {
    val user: User? = state.user

    SmileScreen(
        role = state.user?.role,
        currentRoute = Route.Profile,
        onNavigate = onNavigate,
    ) {
        SmileCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Avatar(
                    initials = initials(state.user?.name.orEmpty()),
                    size = 76.dp,
                )
                Text(
                    text = user?.name ?: "Guest",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                RoleBadge(role = state.user?.role)
            }
        }

        SectionTitle(title = "Personal information")
        SmileCard {
            DetailRow(label = "Full name", value = user?.name ?: "Guest")
            SmileDivider()
            DetailRow(label = "Email", value = user?.email ?: "Not logged in")
            SmileDivider()
            DetailRow(label = "Phone", value = user?.phoneNo ?: "Not logged in")
            SmileDivider()
            when (user) {
                is Patient -> {
                    DetailRow(label = "Date of birth", value = user.dateOfBirth ?: "Not logged in")
                    SmileDivider()
                    DetailRow(label = "Gender", value = user.gender.toString()) // TODO: Write out full gender
                    SmileDivider()
                    DetailRow(label = "NRIC", value = user.nric)
                    SmileDivider()
                    DetailRow(label = "Allergies", value = if (user.allergies == "") "None" else user.allergies ?: "")
                    SmileDivider()
                    DetailRow(label = "Medical Notes", value = if (user.medicalNotes == "") "None" else user.medicalNotes ?: "")
                }

                is Dentist -> {
                    DetailRow(label = "Specialisation", value = user.specialty)
                    SmileDivider()
                    DetailRow(label = "Dentist ID", value = user.dentistId)
                }

                is Nurse -> {
                    DetailRow(label = "Nurse ID", value = user.nurseId)
                }

                null -> Unit   // session cleared (logout / delete) — render nothing
            }
        }

        if (user is Dentist) {
            NoticeCard(
                text = "Your details are read-only. Contact reception if anything needs updating.",
                title = "Managed by reception",
            )
        }

        when (user) {
            is Patient -> {
                PrimaryButton(
                    text = "Edit profile",
                    onClick = onEditProfileClick,
                )
                OutlineButton(
                    text = "Change password",
                    onClick = onChangePasswordClick,
                )
                TextAction(
                    text = "Delete account",
                    onClick = { onEvent(ProfileEvent.RequestDelete) },
                    color = MaterialTheme.colorScheme.error,
                )
            }

            is Dentist -> {
                OutlineButton(
                    text = "Change password",
                    onClick = onChangePasswordClick,
                )
            }

            is Nurse -> {
                PrimaryButton(
                    text = "Edit profile",
                    onClick = onEditProfileClick,
                )
                OutlineButton(
                    text = "Change password",
                    onClick = onChangePasswordClick,
                )
            }

            null -> Unit   // session cleared — navigation to Login is handled by the route
        }

        LogoutAction(onClick = onLogoutClick)

        state.error?.let { error ->
            NoticeCard(text = error, tone = StatusTone.DANGER)
        }

        if (state.showDeleteDialog) {
            SmileAlertDialog(
                title = "Delete your account?",
                message = "Your account will be deactivated. Clinic records are kept for accuracy.",
                confirmLabel = if (state.isDeleting) "Deleting…" else "Delete account",
                dismissLabel = "Keep account",
                tone = StatusTone.DANGER,
                onConfirmClick = { onEvent(ProfileEvent.ConfirmDelete) },
                onDismissClick = { onEvent(ProfileEvent.DismissDelete) },
                extraContent = {
                    SmileTextField(
                        label = "Password",
                        value = state.password,
                        onValueChange = { onEvent(ProfileEvent.UpdatePassword(it)) },
                        placeholder = "Enter your password",
                        isError = state.invalidPasswordError != null,
                        errorText = state.invalidPasswordError,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )

                    NoticeCard(
                        text = "You will lose access to your SmileCare account.",
                        title = "This cannot be undone. Reversal of this action requires contacting the staff.",
                        tone = StatusTone.WARNING,
                    )
                },
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Your information. Handled with care.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun initials(name: String): String = name
    .trim()
    .split(Regex("\\s+"))
    .filter { it.isNotBlank() }
    .take(2)
    .joinToString("") { it.first().uppercase() }
    .ifEmpty { "?" }
