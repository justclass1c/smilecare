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

    private val _uiState = MutableStateFlow(ManageClinicUIState())

    val uiState: StateFlow<ManageClinicUIState> = _uiState.asStateFlow()

    /**
     * Reloads the inventory and equipment counts from Supabase.
     *
     * Each total is fetched independently: a failure in one source (for example
     * the staff list) must never reset the Inventory / Equipment counts to zero.
     * The two counts shown on the Manage page therefore always reflect the real
     * number of items and assets whenever their tables are reachable.
     */
    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val inventory = runCatching { itemRepository.listItems().size }
            val equipment = runCatching { equipmentRepository.listEquipment().size }
            val users = runCatching { userRepository.listUsers(3).size }.getOrDefault(0)
            val services = runCatching { serviceRepository.listServices().size }.getOrDefault(0)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    userCount = users,
                    serviceCount = services,
                    inventoryCount = inventory.getOrDefault(0),
                    equipmentCount = equipment.getOrDefault(0),
                    errorMessage = if (inventory.isFailure || equipment.isFailure) {
                        "Could not load clinic totals. Check your connection and try again."
                    } else {
                        null
                    },
                )
            }
        }
    }
}
