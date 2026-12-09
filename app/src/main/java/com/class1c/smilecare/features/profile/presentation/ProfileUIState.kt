package com.class1c.smilecare.features.profile.presentation

import com.class1c.smilecare.domain.model.user.User

data class ProfileUIState(
    val user: User? = null,
    val showDeleteDialog: Boolean = false,
    val isDeleting: Boolean = false,
    val deleted: Boolean = false,
    val password: String = "",

    // error messages
    val error: String? = null,
    val invalidPasswordError: String? = null
)
