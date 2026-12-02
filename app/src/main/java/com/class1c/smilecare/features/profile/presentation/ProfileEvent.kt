package com.class1c.smilecare.features.profile.presentation

sealed interface ProfileEvent {
    data object RequestDelete : ProfileEvent
    data object DismissDelete : ProfileEvent
    data object ConfirmDelete : ProfileEvent
    data object LogOut : ProfileEvent
}