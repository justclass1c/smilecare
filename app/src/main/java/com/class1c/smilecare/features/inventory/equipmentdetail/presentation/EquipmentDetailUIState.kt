package com.class1c.smilecare.features.inventory.equipmentdetail.presentation

import com.class1c.smilecare.domain.model.STATUS_OPERATIONAL

data class EquipmentDetailUIState(
    val equipmentID: String = "",
    val equipmentName: String = "",
    val maintenanceDate: String = "",
    val status: String = STATUS_OPERATIONAL,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val isDeleted: Boolean = false,
    val errorMessage: String? = null,
)
