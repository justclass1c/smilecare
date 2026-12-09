package com.class1c.smilecare.features.appointments.reminders.presentation

sealed interface RemindersEvent {
    data class ToggleReminders(val enabled: Boolean) : RemindersEvent
    data class SelectLeadTime(val leadTime: String) : RemindersEvent
    data object SendTest : RemindersEvent
    data object CheckPermission : RemindersEvent // after the permission popup or coming back from settings
}
