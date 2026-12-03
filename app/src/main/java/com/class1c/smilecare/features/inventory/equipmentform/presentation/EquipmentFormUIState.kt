package com.class1c.smilecare.features.inventory.equipmentform.presentation

data class EquipmentFormUIState(
    val equipmentID: String = "",
    val name: String = "",
    val maintenanceDate: String = "",
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,

    // errors:
    val invalidName: String? = null,
    val invalidMaintenanceDate: String? = null,
)
