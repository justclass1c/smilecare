package com.class1c.smilecare.features.services.servicedetail.presentation

sealed interface ServiceDetailEvent {
    data object RequestDelete : ServiceDetailEvent
    data object DismissDelete : ServiceDetailEvent
    data object ConfirmDelete : ServiceDetailEvent
    data object ToggleActive : ServiceDetailEvent
}
