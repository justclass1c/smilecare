package com.class1c.smilecare.features.profile.changepassword.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.model.user.Nurse
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.repository.UserRepository
import com.class1c.smilecare.util.sha256
import com.class1c.smilecare.util.validatePassword
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChangePasswordViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val userSession: UserSession
) : ViewModel() {
    private val _uiState = MutableStateFlow(ChangePasswordUIState())
    val uiState: StateFlow<ChangePasswordUIState> = _uiState.asStateFlow()

    fun onEvent(event: ChangePasswordEvent) = when (event) {
        is ChangePasswordEvent.UpdateCurrentPassword -> _uiState.update {
            it.copy(currentPassword = event.password, invalidCurrent = null, error = null)
        }
        is ChangePasswordEvent.UpdateNewPassword -> _uiState.update {
            it.copy(newPassword = event.password, invalidNew = null, error = null)
        }
        is ChangePasswordEvent.UpdateConfirmPassword -> _uiState.update {
            it.copy(confirmPassword = event.password, invalidConfirm = null, error = null)
        }
        is ChangePasswordEvent.ValidateInput -> _uiState.update {
            when (event.field) {
                ChangePasswordField.CURRENT -> it.copy(invalidCurrent = if (it.currentPassword.isBlank()) "Enter your current password." else null)
                ChangePasswordField.NEW -> it.copy(invalidNew = validatePassword(it.newPassword))
                ChangePasswordField.CONFIRM -> it.copy(invalidConfirm = if (it.confirmPassword != it.newPassword) "Passwords do not match." else null)
            }
        }
        ChangePasswordEvent.SavePassword -> {
            val state = _uiState.value
            val currentErr = if (state.currentPassword.isBlank()) "Enter your current password." else null
            val newErr = validatePassword(state.newPassword)
            val confirmErr = if (state.confirmPassword != state.newPassword) "Passwords do not match." else null

            if (currentErr != null || newErr != null || confirmErr != null) {
                _uiState.update {
                    it.copy(invalidCurrent = currentErr, invalidNew = newErr, invalidConfirm = confirmErr)
                }
            } else {
                val user = userSession.currentUser.value
                if (user == null) {
                    _uiState.update { it.copy(error = "No logged-in account found") }
                } else if (state.isSaving) {
                    Unit   // ignore double-submit
                } else {
                    _uiState.update { it.copy(isSaving = true, error = null) }
                    viewModelScope.launch {
                        runCatching { userRepository.loginUser(user.email, state.currentPassword) }
                            .onSuccess { match ->
                                if (match?.id != user.id) {
                                    _uiState.update { it.copy(isSaving = false, invalidCurrent = "Current password is incorrect.") }
                                } else {
                                    val updated = when (user) {
                                        is Patient -> user.copy(password = state.newPassword)
                                        is Dentist -> user.copy(password = state.newPassword)
                                        is Nurse -> user.copy(password = state.newPassword)
                                    }
                                    runCatching { userRepository.updateUser(updated) }
                                        .onSuccess {
                                            val sessionCopy = when (user) {
                                                is Patient -> user.copy(password = state.newPassword.sha256())
                                                is Dentist -> user.copy(password = state.newPassword.sha256())
                                                is Nurse -> user.copy(password = state.newPassword.sha256())
                                            }
                                            userSession.setCurrentUser(sessionCopy)
                                            _uiState.update { it.copy(isSaving = false, saved = true) }
                                        }
                                        .onFailure {
                                            _uiState.update {
                                                it.copy(isSaving = false, error = "Failed to change password. Check your connection and try again.")
                                            }
                                        }
                                }
                            }
                            .onFailure {
                                _uiState.update {
                                    it.copy(isSaving = false, error = "Could not verify your current password. Check your connection and try again.")
                                }
                            }
                    }
                }
            }
        }
    }
}
