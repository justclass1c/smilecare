package com.class1c.smilecare.features.appointments.appointmentdetail.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.OfflineException
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.repository.AppointmentRepository
import com.class1c.smilecare.domain.repository.OfflineAppointmentStore
import com.class1c.smilecare.domain.repository.PaymentRepository
import com.class1c.smilecare.domain.repository.UserRepository
import com.class1c.smilecare.features.appointments.components.formatSavedTime
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppointmentDetailViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val userRepository: UserRepository,
    private val paymentRepository: PaymentRepository,
    private val offlineStore: OfflineAppointmentStore,
    private val userSession: UserSession,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppointmentDetailUIState())

    val uiState: StateFlow<AppointmentDetailUIState> = _uiState.asStateFlow()

    fun onEvent(event: AppointmentDetailEvent) = when (event) {
        is AppointmentDetailEvent.Load -> load(event.appointmentId)
    }

    private fun load(appointmentId: String) {
        if (appointmentId.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { appointmentRepository.getAppointmentById(appointmentId) }
                .onSuccess { appointment ->
                    if (appointment == null) {
                        _uiState.update {
                            it.copy(isLoading = false, errorMessage = "This appointment no longer exists.")
                        }
                        return@onSuccess
                    }
                    _uiState.update { it.copy(isLoading = false, appointment = appointment, offlineSince = null) }

                    // staff need to see the patient's allergies and medical notes before treatment
                    if (userSession.currentUser.value !is Patient) {
                        val patient = runCatching { userRepository.getUserById(appointment.patientID) }
                            .getOrNull() as? Patient
                        _uiState.update { it.copy(patient = patient) }
                    }

                    // a completed visit may already have its invoice
                    if (appointment.status == AppointmentStatus.COMPLETED) {
                        val payment = runCatching { paymentRepository.getPaymentForAppointment(appointmentId) }
                            .getOrNull()
                        _uiState.update { it.copy(payment = payment) }

                        // staff also see which items were used
                        if (userSession.currentUser.value !is Patient) {
                            val items = runCatching { appointmentRepository.listItemUsage(appointmentId) }
                                .getOrDefault(emptyList())
                            _uiState.update { it.copy(itemsUsed = items) }
                        }
                    }
                }
                .onFailure { error ->
                    // no internet: a patient can still open it from the saved copy
                    val user = userSession.currentUser.value
                    val saved = if (user is Patient && error is OfflineException) {
                        offlineStore.load(user.id)
                    } else {
                        null
                    }
                    val savedAppointment = saved?.appointments?.firstOrNull { it.appointmentID == appointmentId }
                    if (saved != null && savedAppointment != null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                appointment = savedAppointment,
                                offlineSince = formatSavedTime(saved.savedAt),
                                errorMessage = null,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = error.message ?: "Could not load this appointment.",
                            )
                        }
                    }
                }
        }
    }
}
