package com.class1c.smilecare.features.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val userSession: UserSession
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUIState())
    val uiState: StateFlow<HomeUIState> = _uiState.asStateFlow()

    init {
        _uiState.update { it.copy(date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM")).uppercase()) }
        viewModelScope.launch {
            userSession.currentUser.collect { user ->
                _uiState.update { it.copy(user = user) }
            }
        }
    }

    /** Call from the Home route on entry; repository-backed data goes here later. */
    fun refresh() {
        // Template: load today's appointments / metrics per role, e.g.
        // viewModelScope.launch {
        //     runCatching { appointmentRepository.getTodayCount(user.id) }
        //         .onSuccess { count -> _uiState.update { it.copy(todayAppointmentCount = count) } }
        //         .onFailure { _uiState.update { it.copy(error = "Failed to load dashboard") } }
        // }
    }
}
