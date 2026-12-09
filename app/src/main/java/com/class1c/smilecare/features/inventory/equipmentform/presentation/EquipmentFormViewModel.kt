package com.class1c.smilecare.features.inventory.equipmentform.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.model.Equipment
import com.class1c.smilecare.domain.model.defaultMaintenanceDate
import com.class1c.smilecare.domain.model.parseMaintenanceDate
import com.class1c.smilecare.domain.repository.EquipmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class EquipmentFormViewModel @Inject constructor(
    private val equipmentRepository: EquipmentRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EquipmentFormUIState(
            // New assets are first serviced one month from today; the date can
            // still be adjusted before saving.
            maintenanceDate = defaultMaintenanceDate().toString(),
        )
    )

    val uiState: StateFlow<EquipmentFormUIState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { equipmentRepository.nextEquipmentId() }
                .onSuccess { id ->
                    _uiState.update { it.copy(equipmentID = id) }
                }
        }
    }

    fun onEvent(event: EquipmentFormEvent) = when (event) {
        is EquipmentFormEvent.UpdateName -> _uiState.update {
            it.copy(name = event.name, invalidName = null, errorMessage = null)
        }

        is EquipmentFormEvent.UpdateMaintenanceDate -> _uiState.update {
            it.copy(
                maintenanceDate = event.maintenanceDate,
                invalidMaintenanceDate = null,
                errorMessage = null,
            )
        }

        is EquipmentFormEvent.ValidateInput -> _uiState.update {
            when (event.field) {
                EquipmentFormField.NAME -> it.copy(invalidName = validateName(it.name))
                EquipmentFormField.MAINTENANCE_DATE -> it.copy(
                    invalidMaintenanceDate = validateMaintenanceDate(it.maintenanceDate),
                )
            }
        }

        EquipmentFormEvent.SaveEquipment -> saveEquipment()
    }

    private fun saveEquipment() {
        val state = _uiState.value
        val nameError = validateName(state.name)
        val dateError = validateMaintenanceDate(state.maintenanceDate)

        if (nameError != null || dateError != null) {
            _uiState.update {
                it.copy(
                    invalidName = nameError,
                    invalidMaintenanceDate = dateError,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                equipmentRepository.insertEquipment(
                    Equipment(
                        equipmentID = state.equipmentID,
                        equipmentName = state.name.trim(),
                        maintenanceDate = state.maintenanceDate.trim(),
                    )
                )
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "Could not save the asset.",
                    )
                }
            }
        }
    }

    private fun validateName(name: String): String? {
        if (name.isBlank()) return "Name cannot be empty."
        if (name.trim().length > 50) return "Name cannot be longer than 50 characters."
        return null
    }

    private fun validateMaintenanceDate(date: String): String? {
        if (date.isBlank()) return "Maintenance date cannot be empty."
        val parsed = parseMaintenanceDate(date) ?: return "Use the format yyyy-MM-dd."
        if (parsed.isBefore(LocalDate.now().minusYears(1))) {
            return "Maintenance date is too far in the past."
        }
        return null
    }
}
