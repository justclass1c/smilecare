package com.class1c.smilecare.features.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val userSession: UserSession
): ViewModel() {
    private val _uiState = MutableStateFlow<ProfileUIState>(ProfileUIState())
    val uiState: StateFlow<ProfileUIState> = _uiState.asStateFlow()

    fun onEvent(event: ProfileEvent) = when (event) {
        ProfileEvent.RequestDelete -> _uiState.update { it.copy(showDeleteDialog = true, error = null) }
        ProfileEvent.DismissDelete -> _uiState.update { it.copy(showDeleteDialog = false, password = "", invalidPasswordError = null) }
        ProfileEvent.ConfirmDelete -> {
            val user = userSession.currentUser.value
            val id = user?.id
            val entered = _uiState.value.password

            if (id.isNullOrBlank()) {
                _uiState.update { it.copy(showDeleteDialog = false, error = "No account selected") }
            } else if (entered.isBlank()) {
                _uiState.update { it.copy(invalidPasswordError = "Enter your password to confirm.") }
            } else if (_uiState.value.isDeleting) {
                Unit   // guard against double-submit while a check is in flight
            } else {
                _uiState.update { it.copy(isDeleting = true, invalidPasswordError = null) }
                viewModelScope.launch {
                    runCatching { userRepository.loginUser(user.email, entered) }
                        .onSuccess { match ->
                            if (match?.id != id) {
                                _uiState.update { it.copy(isDeleting = false, invalidPasswordError = "Incorrect password.") }
                            } else {
                                runCatching { userRepository.softDeleteUser(id) }
                                    .onSuccess {
                                        userSession.setCurrentUser(null)   // invalidates the session
                                        _uiState.update { it.copy(isDeleting = false, deleted = true, password = "") }
                                    }
                                    .onFailure {
                                        _uiState.update {
                                            it.copy(isDeleting = false, error = "Failed to delete account. Check your connection and try again.")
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
        ProfileEvent.LogOut -> userSession.setCurrentUser(null)
        is ProfileEvent.UpdatePassword -> _uiState.update { it.copy(password = event.password, invalidPasswordError = null) }
    }

    init {
        viewModelScope.launch {
            userSession.currentUser.collect { user ->
                _uiState.update { it.copy(user = user) }
            }
        }
    }
}
