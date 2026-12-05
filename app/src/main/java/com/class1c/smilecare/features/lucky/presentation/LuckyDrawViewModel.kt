package com.class1c.smilecare.features.lucky.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.LuckyDrawRules
import com.class1c.smilecare.domain.repository.LuckyDrawRepository
import com.class1c.smilecare.domain.repository.UserRepository
import com.class1c.smilecare.features.payments.components.clinicThisMonth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LuckyDrawViewModel @Inject constructor(
    private val luckyDrawRepository: LuckyDrawRepository,
    private val userRepository: UserRepository,
    private val userSession: UserSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LuckyDrawUIState())

    val uiState: StateFlow<LuckyDrawUIState> = _uiState.asStateFlow()

    fun onEvent(event: LuckyDrawEvent) = when (event) {
        LuckyDrawEvent.Refresh -> refresh()

        LuckyDrawEvent.AddWinner -> _uiState.update {
            it.copy(winnerCount = (it.winnerCount + 1).coerceAtMost(it.maxWinners.coerceAtLeast(1)))
        }

        LuckyDrawEvent.RemoveWinner -> _uiState.update {
            it.copy(winnerCount = (it.winnerCount - 1).coerceAtLeast(1))
        }

        LuckyDrawEvent.ShowConfirm -> _uiState.update {
            it.copy(showConfirmDialog = true, password = "", invalidPassword = null, errorMessage = null)
        }

        LuckyDrawEvent.DismissConfirm -> _uiState.update {
            it.copy(showConfirmDialog = false, password = "", invalidPassword = null)
        }

        is LuckyDrawEvent.UpdatePassword -> _uiState.update {
            it.copy(password = event.value, invalidPassword = null)
        }

        LuckyDrawEvent.ConfirmDraw -> runDraw()
    }

    /** Reloads the pool, this month's draw and the history. Called every time the screen is shown. */
    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val pool = luckyDrawRepository.countTicketsInPool()
                val draw = luckyDrawRepository.getDrawForMonth(clinicThisMonth().atDay(1).toString())
                val wins = luckyDrawRepository.listWins()
                Triple(pool, draw, wins)
            }.onSuccess { (pool, draw, wins) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        poolSize = pool,
                        thisMonthDraw = draw,
                        wins = wins,
                        // keep the picked number inside 1..max if the pool changed
                        winnerCount = it.winnerCount.coerceIn(1, LuckyDrawRules.maxWinners(pool).coerceAtLeast(1)),
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = error.message ?: "Could not load the lucky draw.")
                }
            }
        }
    }

    private fun runDraw() {
        val state = _uiState.value
        val nurse = userSession.currentUser.value ?: return
        if (state.isDrawing || !state.canDraw) return
        if (state.password.isBlank()) {
            _uiState.update { it.copy(invalidPassword = "Enter your password.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isDrawing = true, invalidPassword = null) }

            // check the password the same way as logging in
            val check = runCatching { userRepository.loginUser(nurse.email, state.password) }
            if (check.isFailure || check.getOrNull() == null) {
                _uiState.update {
                    it.copy(
                        isDrawing = false,
                        invalidPassword = if (check.isFailure) "Could not check your password. Try again." else "Wrong password.",
                    )
                }
                return@launch
            }

            // the db picks the winners and prizes
            runCatching { luckyDrawRepository.runDraw(state.winnerCount, nurse.id) }
                .onSuccess { drawId ->
                    _uiState.update {
                        it.copy(isDrawing = false, showConfirmDialog = false, password = "", lastDrawId = drawId)
                    }
                    refresh()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isDrawing = false,
                            showConfirmDialog = false,
                            password = "",
                            errorMessage = error.message ?: "Could not run the draw.",
                        )
                    }
                }
        }
    }
}
