package com.class1c.smilecare.domain.model

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// when to send appointment reminders and what they say. plain kotlin so it can be unit tested.
// "now" is passed in (malaysia time) so the tests don't depend on the real clock
object ReminderRules {

    const val DAY_BEFORE = "1 day before"
    const val THREE_HOURS_BEFORE = "3 hours before"
    const val HOUR_BEFORE = "1 hour before"

    val OPTIONS: List<String> = listOf(DAY_BEFORE, THREE_HOURS_BEFORE, HOUR_BEFORE)

    fun leadTime(option: String): Duration = when (option) {
        THREE_HOURS_BEFORE -> Duration.ofHours(3)
        HOUR_BEFORE -> Duration.ofHours(1)
        else -> Duration.ofDays(1)
    }

    // null if the appointment has a broken date or time
    fun reminderTime(appointment: Appointment, option: String): LocalDateTime? =
        startOf(appointment)?.minus(leadTime(option))

    // scheduled visits whose reminder time is still ahead, earliest first.
    // a visit booked inside the lead time (e.g. 2 hours away with "1 day before") gets no reminder
    fun upcoming(appointments: List<Appointment>, option: String, now: LocalDateTime): List<Appointment> =
        appointments
            .filter { it.status == AppointmentStatus.SCHEDULED }
            .filter { reminderTime(it, option)?.isAfter(now) == true }
            .sortedBy { startOf(it) }

    // "Reminder: Scaling tomorrow at 2:00 PM with Dr Lim (10/12/2026)"
    fun message(appointment: Appointment?, option: String): String {
        if (appointment == null) return "Reminder: you have an appointment coming up at SmileCare."
        val time = runCatching { LocalTime.parse(appointment.startTime).format(TIME) }.getOrDefault(appointment.startTime)
        val date = runCatching { LocalDate.parse(appointment.date).format(DATE) }.getOrDefault(appointment.date)
        val services = appointment.services.joinToString(", ") { it.serviceName }.ifBlank { "Dental appointment" }
        val whenText = when (option) {
            THREE_HOURS_BEFORE -> "in 3 hours, at $time"
            HOUR_BEFORE -> "in 1 hour, at $time"
            else -> "tomorrow at $time"
        }
        return "Reminder: $services $whenText with ${appointment.dentistName} ($date)"
    }

    private fun startOf(appointment: Appointment): LocalDateTime? = runCatching {
        LocalDateTime.of(LocalDate.parse(appointment.date), LocalTime.parse(appointment.startTime))
    }.getOrNull()

    private val TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    private val DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")
}
