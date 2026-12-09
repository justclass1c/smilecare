package com.class1c.smilecare.features.appointments.completeappointment.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.ClinicSchedule
import com.class1c.smilecare.domain.model.ItemUsageRules
import com.class1c.smilecare.domain.repository.AppointmentRepository
import com.class1c.smilecare.domain.repository.ItemRepository
import com.class1c.smilecare.domain.repository.ServiceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class CompleteAppointmentViewModel @Inject constructor(
    private val appointmentRepository: AppointmentRepository,
    private val serviceRepository: ServiceRepository,
    private val itemRepository: ItemRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CompleteAppointmentUIState())

    val uiState: StateFlow<CompleteAppointmentUIState> = _uiState.asStateFlow()

    fun onEvent(event: CompleteAppointmentEvent) = when (event) {
        is CompleteAppointmentEvent.Load -> load(event.appointmentId)

        is CompleteAppointmentEvent.ToggleService -> _uiState.update {
            val selected = if (event.serviceId in it.selectedServiceIds) {
                it.selectedServiceIds - event.serviceId
            } else {
                it.selectedServiceIds + event.serviceId
            }
            it.copy(selectedServiceIds = selected, invalidServices = null, errorMessage = null)
        }

        is CompleteAppointmentEvent.UpdateNotes -> _uiState.update {
            it.copy(clinicalNotes = event.notes, invalidNotes = null)
        }

        is CompleteAppointmentEvent.SelectItem -> _uiState.update {
            it.copy(selectedItemId = event.itemId, invalidItem = null)
        }

        // numbers only
        is CompleteAppointmentEvent.UpdateQuantity -> _uiState.update {
            it.copy(quantityText = event.quantity.filter { c -> c.isDigit() }.take(6), invalidItem = null)
        }

        CompleteAppointmentEvent.AddItem -> _uiState.update {
            val item = it.inventory.firstOrNull { inv -> inv.itemID == it.selectedItemId }
            val result = ItemUsageRules.add(it.itemsUsed, item, it.quantityText, it.appointment?.appointmentID ?: "")
            if (result.error != null) {
                it.copy(invalidItem = result.error)
            } else {
                // clear the 2 fields for the next item
                it.copy(itemsUsed = result.items, selectedItemId = "", quantityText = "", invalidItem = null, invalidItems = null)
            }
        }

        is CompleteAppointmentEvent.RemoveItem -> _uiState.update {
            it.copy(itemsUsed = it.itemsUsed.filterNot { used -> used.itemID == event.itemId })
        }

        CompleteAppointmentEvent.ConfirmComplete -> complete()
    }

    private fun load(appointmentId: String) {
        // only load once so the ticked services are not reset
        if (appointmentId.isBlank() || _uiState.value.appointment != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val appointment = appointmentRepository.getAppointmentById(appointmentId)
                val services = serviceRepository.listServices().filter { it.isActive }
                // read only: Tan's inventory, for the item picker
                val inventory = itemRepository.listItems().sortedBy { it.itemName.lowercase() }
                Triple(appointment, services, inventory)
            }.onSuccess { (appointment, services, inventory) ->
                if (appointment == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "This appointment no longer exists.") }
                    return@onSuccess
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        appointment = appointment,
                        services = services,
                        inventory = inventory,
                        // tick the service that was booked, the dentist can change it
                        selectedServiceIds = appointment.services.map { service -> service.serviceID }.toSet(),
                        errorMessage = when {
                            appointment.status != AppointmentStatus.SCHEDULED ->
                                "Only scheduled appointments can be completed."
                            !hasStarted(appointment) -> NOT_STARTED_MESSAGE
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

    private fun complete() {
        val state = _uiState.value
        val appointment = state.appointment ?: return
        if (state.isSaving || appointment.status != AppointmentStatus.SCHEDULED) return
        // checked again here in case the screen was opened before the start time
        if (!hasStarted(appointment)) {
            _uiState.update { it.copy(errorMessage = NOT_STARTED_MESSAGE) }
            return
        }

        val servicesError = if (state.selectedServiceIds.isEmpty()) "Select at least one service." else null
        val itemsError = if (state.itemsUsed.isEmpty()) "Add at least one item used." else null
        val notesError = if (state.clinicalNotes.trim().length > 500) {
            "Clinical notes cannot be longer than 500 characters."
        } else {
            null
        }
        if (servicesError != null || itemsError != null || notesError != null) {
            _uiState.update {
                it.copy(invalidServices = servicesError, invalidItems = itemsError, invalidNotes = notesError)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                appointmentRepository.completeAppointment(
                    appointmentId = appointment.appointmentID,
                    serviceIds = state.selectedServiceIds.toList(),
                    clinicalNotes = state.clinicalNotes.trim(),
                    // the db saves these and deducts them from the inventory. the end time
                    // (when the dentist pressed complete) is set by the database too
                    items = state.itemsUsed,
                )
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, isComplete = true) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = error.message ?: "Could not complete this appointment.")
                }
            }
        }
    }

    private fun hasStarted(appointment: Appointment): Boolean {
        return ClinicSchedule.hasStarted(appointment.date, appointment.startTime, LocalDateTime.now())
    }

    private companion object {
        const val NOT_STARTED_MESSAGE = "This appointment has not started yet. It can only be completed from its scheduled time."
    }
}
