package com.class1c.smilecare.features.inventory.equipmentdetail.presentation

import com.class1c.smilecare.domain.model.STATUS_OPERATIONAL

data class EquipmentDetailUIState(
    val equipmentName: String = "",
    val location: String = "",
    val status: String = STATUS_OPERATIONAL,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
<<<<<<< Updated upstream
    val isSaved: Boolean = false,
=======
    val showDeleteDialog: Boolean = false,
    val isDeleted: Boolean = false,
>>>>>>> Stashed changes
    val errorMessage: String? = null,
)
