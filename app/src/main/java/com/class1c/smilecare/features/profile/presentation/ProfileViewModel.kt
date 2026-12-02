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
        ProfileEvent.DismissDelete -> _uiState.update { it.copy(showDeleteDialog = false) }
        ProfileEvent.ConfirmDelete -> { // add password
            val id = userSession.currentUser.value?.id
            if (id.isNullOrBlank()) {
                _uiState.update { it.copy(showDeleteDialog = false, error = "No account selected") }
            } else {
                _uiState.update { it.copy(isDeleting = true, showDeleteDialog = false) }
                viewModelScope.launch {
                    runCatching { userRepository.softDeleteUser(id) }
                        .onSuccess {
                            userSession.setCurrentUser(null)   // invalidates the session
                            _uiState.update { it.copy(isDeleting = false, deleted = true) }
                        }
                        .onFailure {
                            _uiState.update {
                                it.copy(isDeleting = false, error = "Failed to delete account. Check your connection and try again.")
                            }
                        }
                }
            }
        }
        ProfileEvent.LogOut -> userSession.setCurrentUser(null)
    }

    init {
        viewModelScope.launch {
            userSession.currentUser.collect { user ->
                _uiState.update { it.copy(user = user) }
            }
        }
    }
}
