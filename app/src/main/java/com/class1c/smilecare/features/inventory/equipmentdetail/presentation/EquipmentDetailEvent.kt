package com.class1c.smilecare.features.inventory.equipmentdetail.presentation

sealed interface EquipmentDetailEvent {
    data class UpdateMaintenanceDate(val maintenanceDate: String) : EquipmentDetailEvent
    data object StartMaintenance : EquipmentDetailEvent
    data object CompleteMaintenance : EquipmentDetailEvent
    data object RequestDelete : EquipmentDetailEvent
    data object DismissDelete : EquipmentDetailEvent
    data object ConfirmDelete : EquipmentDetailEvent
    data object Reload : EquipmentDetailEvent
}
