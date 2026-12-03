package com.class1c.smilecare.features.payments.issueinvoice.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.InvoiceCalculator
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.repository.AppointmentRepository
import com.class1c.smilecare.domain.repository.PaymentRepository
import com.class1c.smilecare.domain.repository.UserRepository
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
) : ViewModel() {

    private val _uiState = MutableStateFlow(IssueInvoiceUIState())

    val uiState: StateFlow<IssueInvoiceUIState> = _uiState.asStateFlow()

    fun onEvent(event: IssueInvoiceEvent) = when (event) {
        is IssueInvoiceEvent.Load -> load(event.appointmentId)
        IssueInvoiceEvent.ShowConfirm -> _uiState.update { it.copy(showConfirmDialog = true) }
        IssueInvoiceEvent.DismissConfirm -> _uiState.update { it.copy(showConfirmDialog = false) }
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
                Triple(appointment, patient, existing)
            }.onSuccess { (appointment, patient, existing) ->
                if (appointment == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "This appointment no longer exists.") }
                    return@onSuccess
                }
                val hasInsurance = patient?.hasInsurance ?: false
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        appointment = appointment,
                        hasInsurance = hasInsurance,
                        breakdown = InvoiceCalculator.calculate(
                            prices = appointment.services.map { service -> service.price.toDouble() },
                            hasInsurance = hasInsurance,
                        ),
                        existingPaymentId = existing?.paymentID,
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

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, showConfirmDialog = false, errorMessage = null) }
            // the database recalculates everything; the app only says which appointment
            runCatching { paymentRepository.issueInvoice(appointment.appointmentID, winId = null) }
                .onSuccess { paymentId ->
                    _uiState.update { it.copy(isSaving = false, issuedPaymentId = paymentId) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = error.message ?: "Could not issue the invoice.")
                    }
                }
        }
    }
}
