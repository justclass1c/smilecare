package com.class1c.smilecare.features.appointments.reminders.presentation

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.ReminderRules

val LEAD_TIME_OPTIONS: List<String> = ReminderRules.OPTIONS

data class RemindersUIState(
    val remindersEnabled: Boolean = true,
    val leadTime: String = LEAD_TIME_OPTIONS.first(),
    val nextAppointment: Appointment? = null, // the patient's next scheduled visit, used for the preview
    val nextReminderAt: String? = null, // "Tue, 8 Dec at 2:00 PM". null when no reminder is booked
    val notificationsAllowed: Boolean = true, // false = the phone will block the reminder
    val testSent: Boolean = false,
    val isLoading: Boolean = false,
)

// same text as the real notification
fun RemindersUIState.previewMessage(): String = ReminderRules.message(nextAppointment, leadTime)
