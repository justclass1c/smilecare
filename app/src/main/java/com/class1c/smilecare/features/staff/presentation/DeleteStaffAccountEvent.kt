package com.class1c.smilecare.features.staff.presentation

sealed interface DeleteStaffAccountEvent {
    data class UpdatePassword(val password: String) : DeleteStaffAccountEvent
    data object DismissDelete : DeleteStaffAccountEvent
    data object ConfirmDelete : DeleteStaffAccountEvent
}
