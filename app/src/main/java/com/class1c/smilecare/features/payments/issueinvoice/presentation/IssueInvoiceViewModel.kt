package com.class1c.smilecare.features.payments.issueinvoice.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.InvoiceCalculator
import com.class1c.smilecare.domain.model.LoyaltyWin
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.repository.AppointmentRepository
import com.class1c.smilecare.domain.repository.LuckyDrawRepository
import com.class1c.smilecare.domain.repository.PaymentRepository
import com.class1c.smilecare.domain.repository.UserRepository
import com.class1c.smilecare.features.payments.components.clinicToday
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class IssueInvoiceViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val paymentRepository: PaymentRepository,
    private val userRepository: UserRepository,
    private val luckyDrawRepository: LuckyDrawRepository,
    private val userSession: UserSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(IssueInvoiceUIState())

    val uiState: StateFlow<IssueInvoiceUIState> = _uiState.asStateFlow()

    fun onEvent(event: IssueInvoiceEvent) = when (event) {
        is IssueInvoiceEvent.Load -> load(event.appointmentId)

        // recalculate the preview with the picked prize
        is IssueInvoiceEvent.SelectPrize -> _uiState.update {
            val prize = it.prizeOptions.firstOrNull { option -> option.win.winID == event.winId }?.win
            it.copy(
                selectedWinId = prize?.winID,
                breakdown = InvoiceCalculator.calculate(it.prices, it.hasInsurance, prize),
                errorMessage = null,
            )
        }

        IssueInvoiceEvent.ShowConfirm -> _uiState.update {
            it.copy(showConfirmDialog = true, password = "", invalidPassword = null)
        }

        IssueInvoiceEvent.DismissConfirm -> _uiState.update {
            it.copy(showConfirmDialog = false, password = "", invalidPassword = null)
        }

        is IssueInvoiceEvent.UpdatePassword -> _uiState.update {
            it.copy(password = event.value, invalidPassword = null)
        }

        IssueInvoiceEvent.ConfirmIssue -> issue()
    }

    private fun load(appointmentId: String) {
        if (appointmentId.isBlank() || _uiState.value.appointment != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val appointment = appointmentRepository.getAppointmentById(appointmentId)
                val patient = appointment?.let { userRepository.getUserById(it.patientID) } as? Patient
                val existing = appointment?.let { paymentRepository.getPaymentForAppointment(it.appointmentID) }
                // prizes are optional, the invoice can still be issued if they can't be loaded
                val wins = appointment?.let {
                    runCatching { luckyDrawRepository.listWinsForPatient(it.patientID) }.getOrDefault(emptyList())
                } ?: emptyList()
                Loaded(appointment, patient, existing?.paymentID, wins)
            }.onSuccess { loaded ->
                val appointment = loaded.appointment
                if (appointment == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "This appointment no longer exists.") }
                    return@onSuccess
                }
                val hasInsurance = loaded.patient?.hasInsurance ?: false
                val prices = appointment.services.map { service -> service.price.toDouble() }
                val today = clinicToday()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        appointment = appointment,
                        hasInsurance = hasInsurance,
                        prices = prices,
                        breakdown = InvoiceCalculator.calculate(prices, hasInsurance),
                        prizeOptions = InvoiceCalculator.prizeOptions(loaded.wins, prices, hasInsurance, today),
                        expiredPrizeCount = InvoiceCalculator.expiredCount(loaded.wins, today),
                        existingPaymentId = loaded.existingPaymentId,
                        blockedReason = when {
                            appointment.status != AppointmentStatus.COMPLETED ->
                                "An invoice can only be issued for a completed appointment."
                            appointment.services.isEmpty() -> "This appointment has no services to bill."
                            else -> null
                        },
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = error.message ?: "Could not load this appointment.")
                }
            }
        }
    }

    private fun issue() {
        val state = _uiState.value
        val appointment = state.appointment ?: return
        if (state.isSaving || state.existingPaymentId != null || state.blockedReason != null) return

        // applying a prize can't be undone, so the nurse confirms with their password
        val nurse = userSession.currentUser.value
        if (state.selectedWinId != null && state.password.isBlank()) {
            _uiState.update { it.copy(invalidPassword = "Enter your password.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, invalidPassword = null) }

            if (state.selectedWinId != null) {
                val check = runCatching { nurse?.let { userRepository.loginUser(it.email, state.password) } }
                if (check.isFailure || check.getOrNull() == null) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            invalidPassword = if (check.isFailure) "Could not check your password. Try again." else "Wrong password.",
                        )
                    }
                    return@launch
                }
            }

            // the database recalculates everything; the app only says which appointment and prize
            runCatching { paymentRepository.issueInvoice(appointment.appointmentID, winId = state.selectedWinId) }
                .onSuccess { paymentId ->
                    _uiState.update {
                        it.copy(isSaving = false, showConfirmDialog = false, password = "", issuedPaymentId = paymentId)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            showConfirmDialog = false,
                            password = "",
                            errorMessage = error.message ?: "Could not issue the invoice.",
                        )
                    }
                }
        }
    }

    // what load() needs from the repositories
    private data class Loaded(
        val appointment: Appointment?,
        val patient: Patient?,
        val existingPaymentId: String?,
        val wins: List<LoyaltyWin>,
    )
}
