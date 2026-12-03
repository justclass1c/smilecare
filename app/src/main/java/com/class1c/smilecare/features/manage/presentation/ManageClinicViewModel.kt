package com.class1c.smilecare.features.manage.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.repository.EquipmentRepository
import com.class1c.smilecare.domain.repository.ItemRepository
import com.class1c.smilecare.domain.repository.ServiceRepository
import com.class1c.smilecare.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ManageClinicViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val serviceRepository: ServiceRepository,
    private val itemRepository: ItemRepository,
    private val equipmentRepository: EquipmentRepository,
) : ViewModel() {

    private data class ClinicCounts(
        val users: Int,
        val services: Int,
        val inventory: Int,
        val equipment: Int
    )

    private val _uiState = MutableStateFlow(ManageClinicUIState())

    val uiState: StateFlow<ManageClinicUIState> = _uiState.asStateFlow()

    /** Reloads the inventory and equipment counts from Supabase. */
    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                ClinicCounts(
                    users = userRepository.listUsers(3).size,
                    services = serviceRepository.listServices().size,
                    inventory = itemRepository.listItems().size,
                    equipment = equipmentRepository.listEquipment().size
                )
            }.onSuccess { counts ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        userCount = counts.users,
                        serviceCount = counts.services,
                        inventoryCount = counts.inventory,
                        equipmentCount = counts.equipment,
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Could not load clinic totals. Check your connection and try again.",
                    )
                }
            }
        }
    }
}
