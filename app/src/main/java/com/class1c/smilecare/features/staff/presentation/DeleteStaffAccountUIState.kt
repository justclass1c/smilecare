package com.class1c.smilecare.features.staff.presentation

import com.class1c.smilecare.domain.model.user.User

data class DeleteStaffAccountUIState(
    val userId: String = "",
    val user: User? = null,
    val showDialog: Boolean = true,
    val password: String = "",
    val invalidPassword: String? = null,
    val isLoading: Boolean = false,
    val isDeleting: Boolean = false,
    val error: String? = null,
    val deleted: Boolean = false
)
