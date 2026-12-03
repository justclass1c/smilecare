package com.class1c.smilecare.features.payments.presentation

sealed interface PaymentsEvent {
    data class SwitchTab(val index: Int) : PaymentsEvent
    data object Refresh : PaymentsEvent
}
