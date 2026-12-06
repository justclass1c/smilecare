package com.class1c.smilecare.features.lucky.mytickets.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.repository.LuckyDrawRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MyTicketsViewModel @Inject constructor(
    private val luckyDrawRepository: LuckyDrawRepository,
    private val userSession: UserSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyTicketsUIState())

    val uiState: StateFlow<MyTicketsUIState> = _uiState.asStateFlow()

    fun onEvent(event: MyTicketsEvent) = when (event) {
        MyTicketsEvent.Refresh -> refresh()
    }

    /** Loads the logged in patient's tickets and prizes. Called every time the screen is shown. */
    fun refresh() {
        val user = userSession.currentUser.value
        if (user == null) {
            _uiState.update { it.copy(errorMessage = "Please log in again to see your tickets.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                luckyDrawRepository.listTicketsForPatient(user.id) to luckyDrawRepository.listWinsForPatient(user.id)
            }.onSuccess { (tickets, wins) ->
                _uiState.update { it.copy(isLoading = false, tickets = tickets, wins = wins) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = error.message ?: "Could not load your tickets.")
                }
            }
        }
    }
}
