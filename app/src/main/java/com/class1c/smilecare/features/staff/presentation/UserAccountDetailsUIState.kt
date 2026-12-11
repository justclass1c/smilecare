package com.class1c.smilecare.features.staff.presentation

import com.class1c.smilecare.domain.model.user.User

data class UserAccountDetailsUIState(
    val userId: String = "",
    val staffId: String = "",
    val user: User? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)
