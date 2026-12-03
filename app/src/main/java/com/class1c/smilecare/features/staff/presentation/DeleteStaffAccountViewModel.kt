package com.class1c.smilecare.features.staff.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.repository.UserRepository
import com.class1c.smilecare.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DeleteStaffAccountViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val userSession: UserSession,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _uiState = MutableStateFlow(DeleteStaffAccountUIState())
    val uiState: StateFlow<DeleteStaffAccountUIState> = _uiState.asStateFlow()

    private val targetId: String = savedStateHandle.get<String>(Route.DeleteStaffAccount.ID_ARG).orEmpty()

    fun onEvent(event: DeleteStaffAccountEvent) = when (event) {
        is DeleteStaffAccountEvent.UpdatePassword -> _uiState.update {
            it.copy(password = event.password, invalidPassword = null)
        }
        DeleteStaffAccountEvent.DismissDelete -> _uiState.update {
            it.copy(showDialog = false, password = "", invalidPassword = null)
        }
        DeleteStaffAccountEvent.ConfirmDelete -> {
            val nurse = userSession.currentUser.value
            val entered = _uiState.value.password

            when {
                nurse == null -> _uiState.update { it.copy(error = "No logged-in account found") }
                targetId == nurse.id -> _uiState.update {
                    it.copy(error = "Use Profile → Delete account to remove your own account.")
                }
                entered.isBlank() -> _uiState.update { it.copy(invalidPassword = "Enter your password to confirm.") }
                _uiState.value.isDeleting -> Unit   // ignore double-submit
                else -> {
                    _uiState.update { it.copy(isDeleting = true, invalidPassword = null) }
                    viewModelScope.launch {
                        runCatching { userRepository.loginUser(nurse.email, entered) }
                            .onSuccess { match ->
                                if (match?.id != nurse.id) {
                                    _uiState.update { it.copy(isDeleting = false, invalidPassword = "Incorrect password.") }
                                } else {
                                    runCatching { userRepository.softDeleteUser(targetId) }
                                        .onSuccess {
                                            _uiState.update { it.copy(isDeleting = false, deleted = true, password = "") }
                                        }
                                        .onFailure {
                                            _uiState.update {
                                                it.copy(isDeleting = false, error = "Failed to delete this user. Please try again.")
                                            }
                                        }
                                }
                            }
                            .onFailure {
                                _uiState.update {
                                    it.copy(isDeleting = false, error = "Could not verify password. Check your connection and try again.")
                                }
                            }
                    }
                }
            }
        }
    }

    init {
        _uiState.update { it.copy(userId = targetId) }
        if (targetId.isBlank()) {
            _uiState.update { it.copy(isLoading = false, error = "No account selected") }
        } else {
            _uiState.update { it.copy(isLoading = true) }
            viewModelScope.launch {
                runCatching { userRepository.getUserById(targetId) }
                    .onSuccess { user ->
                        if (user == null) {
                            _uiState.update { it.copy(isLoading = false, error = "Account not found") }
                        } else {
                            _uiState.update { it.copy(user = user, isLoading = false) }
                        }
                    }
                    .onFailure {
                        _uiState.update {
                            it.copy(isLoading = false, error = "Failed to load account. Check your connection and try again.")
                        }
                    }
            }
        }
    }
}
