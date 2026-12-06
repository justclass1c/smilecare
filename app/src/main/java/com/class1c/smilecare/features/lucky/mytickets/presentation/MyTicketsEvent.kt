package com.class1c.smilecare.features.lucky.mytickets.presentation

sealed interface MyTicketsEvent {
    data object Refresh : MyTicketsEvent
}
