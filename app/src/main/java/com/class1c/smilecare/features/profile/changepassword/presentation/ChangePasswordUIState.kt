package com.class1c.smilecare.features.profile.changepassword.presentation

data class ChangePasswordUIState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",

    val invalidCurrent: String? = null,
    val invalidNew: String? = null,
    val invalidConfirm: String? = null,

    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null
)
