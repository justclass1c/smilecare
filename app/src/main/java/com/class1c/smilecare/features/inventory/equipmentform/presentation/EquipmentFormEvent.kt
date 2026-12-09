package com.class1c.smilecare.features.inventory.equipmentform.presentation

enum class EquipmentFormField {
    NAME, MAINTENANCE_DATE
}

sealed interface EquipmentFormEvent {
    data class UpdateName(val name: String) : EquipmentFormEvent
    data class UpdateMaintenanceDate(val maintenanceDate: String) : EquipmentFormEvent
    data class ValidateInput(val field: EquipmentFormField) : EquipmentFormEvent
    data object SaveEquipment : EquipmentFormEvent
}
