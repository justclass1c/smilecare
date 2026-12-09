package com.class1c.smilecare.features.inventory.equipmentdetail.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.repository.EquipmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EquipmentDetailViewModel @Inject constructor(
    private val equipmentRepository: EquipmentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EquipmentDetailUIState())

    val uiState: StateFlow<EquipmentDetailUIState> = _uiState.asStateFlow()

    /** Loads the asset that matches [equipmentName] from the Equipment table. */
    fun load(equipmentName: String) {
        if (equipmentName.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    equipmentName = equipmentName,
                    isLoading = true,
                    isSaving = false,
                    errorMessage = null,
                )
            }
            runCatching { equipmentRepository.listEquipment() }
                .onSuccess { items ->
                    val equipment = items.firstOrNull { it.equipmentName == equipmentName }
                    if (equipment == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "This asset no longer exists.",
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                equipmentID = equipment.equipmentID,
                                equipmentName = equipment.equipmentName,
                                maintenanceDate = equipment.maintenanceDate,
                                status = equipment.status,
                            )
                        }
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Could not load this asset.",
                        )
                    }
                }
        }
    }

    fun onEvent(event: EquipmentDetailEvent) = when (event) {
        is EquipmentDetailEvent.UpdateMaintenanceDate ->
            updateMaintenanceDate(event.maintenanceDate)

        EquipmentDetailEvent.StartMaintenance -> startMaintenance()
        EquipmentDetailEvent.CompleteMaintenance -> completeMaintenance()
        EquipmentDetailEvent.RequestDelete -> _uiState.update {
            it.copy(showDeleteDialog = true)
        }

        EquipmentDetailEvent.DismissDelete -> _uiState.update {
            it.copy(showDeleteDialog = false)
        }

        EquipmentDetailEvent.ConfirmDelete -> deleteEquipment()
        EquipmentDetailEvent.Reload -> load(_uiState.value.equipmentName)
    }

    private fun updateMaintenanceDate(date: String) {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                equipmentRepository.updateEquipmentMaintenanceDate(
                    equipmentName = state.equipmentName,
                    maintenanceDate = date,
                )
            }.onSuccess {
                load(state.equipmentName)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "Could not update the maintenance date.",
                    )
                }
            }
        }
    }

    private fun startMaintenance() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                equipmentRepository.startEquipmentMaintenance(state.equipmentName)
            }.onSuccess {
                load(state.equipmentName)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "Could not start maintenance.",
                    )
                }
            }
        }
    }

    private fun completeMaintenance() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                equipmentRepository.completeEquipmentMaintenance(state.equipmentName)
            }.onSuccess {
                load(state.equipmentName)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "Could not complete maintenance.",
                    )
                }
            }
        }
    }

    private fun deleteEquipment() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSaving = true, showDeleteDialog = false, errorMessage = null)
            }
            runCatching {
                equipmentRepository.deleteEquipment(state.equipmentName)
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, isDeleted = true) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "Could not delete this asset.",
                    )
                }
            }
        }
    }
}
