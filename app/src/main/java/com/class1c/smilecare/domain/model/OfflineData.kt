package com.class1c.smilecare.domain.model

// thrown when the phone can't reach the server (no internet), so a screen can show
// the saved copy instead of an error
class OfflineException(message: String) : IllegalStateException(message)

// a patient's appointments saved on the phone, and when they were saved (epoch millis)
data class SavedAppointments(
    val appointments: List<Appointment>,
    val savedAt: Long,
)
