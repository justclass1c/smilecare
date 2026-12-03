package com.class1c.smilecare.features.profile.changepassword.presentation

enum class ChangePasswordField {
    CURRENT, NEW, CONFIRM
}

sealed interface ChangePasswordEvent {
    data class UpdateCurrentPassword(val password: String) : ChangePasswordEvent
    data class UpdateNewPassword(val password: String) : ChangePasswordEvent
    data class UpdateConfirmPassword(val password: String) : ChangePasswordEvent
    data class ValidateInput(val field: ChangePasswordField) : ChangePasswordEvent
    data object SavePassword : ChangePasswordEvent
}
