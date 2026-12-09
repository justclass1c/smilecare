package com.class1c.smilecare

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.ReminderRules
import com.class1c.smilecare.domain.model.Service
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** Test cases for when appointment reminders are sent and what they say. */
class ReminderRulesTest {

    // Monday 7 Dec 2026, 10:30 am in the clinic
    private val now = LocalDateTime.of(2026, 12, 7, 10, 30)

    private fun appointment(
        id: String,
        date: String,
        time: String,
        status: AppointmentStatus = AppointmentStatus.SCHEDULED,
        services: List<String> = listOf("Scaling"),
    ) = Appointment(
        appointmentID = id,
        patientID = "p1",
        dentistID = "d1",
        date = date,
        startTime = time,
        endTime = null,
        reason = "",
        status = status,
        dentistName = "Dr Lim",
        services = services.map { Service(it, it, "", 50f, "", true, 30) },
    )

    @Test
    fun reminderTime_followsTheLeadTime() {
        val visit = appointment("A1", "2026-12-08", "14:00")
        assertEquals(LocalDateTime.of(2026, 12, 7, 14, 0), ReminderRules.reminderTime(visit, ReminderRules.DAY_BEFORE))
        assertEquals(LocalDateTime.of(2026, 12, 8, 11, 0), ReminderRules.reminderTime(visit, ReminderRules.THREE_HOURS_BEFORE))
        assertEquals(LocalDateTime.of(2026, 12, 8, 13, 0), ReminderRules.reminderTime(visit, ReminderRules.HOUR_BEFORE))
    }

    @Test
    fun reminderTime_brokenDateGivesNull() {
        assertNull(ReminderRules.reminderTime(appointment("A1", "", "14:00"), ReminderRules.DAY_BEFORE))
    }

    @Test
    fun upcoming_onlyScheduledVisitsWithTheReminderStillAhead() {
        val list = listOf(
            appointment("A3", "2026-12-10", "09:00"),
            appointment("A1", "2026-12-08", "14:00"), // reminder 7 Dec 2:00 pm, still ahead
            appointment("A2", "2026-12-08", "09:00"), // reminder 7 Dec 9:00 am, already passed
            appointment("A4", "2026-12-09", "09:00", status = AppointmentStatus.CANCELLED),
            appointment("A5", "2026-12-01", "09:00", status = AppointmentStatus.COMPLETED),
        )
        val ids = ReminderRules.upcoming(list, ReminderRules.DAY_BEFORE, now).map { it.appointmentID }
        assertEquals(listOf("A1", "A3"), ids)
    }

    @Test
    fun upcoming_shorterLeadTimeStillRemindsForSoonVisits() {
        // 9:00 am tomorrow is too close for "1 day before" but fine for "1 hour before"
        val list = listOf(appointment("A2", "2026-12-08", "09:00"))
        assertTrue(ReminderRules.upcoming(list, ReminderRules.DAY_BEFORE, now).isEmpty())
        assertEquals(1, ReminderRules.upcoming(list, ReminderRules.HOUR_BEFORE, now).size)
    }

    @Test
    fun message_listsEveryServiceAndTheTime() {
        val visit = appointment("A1", "2026-12-08", "14:00", services = listOf("Scaling", "Filling"))
        assertEquals(
            "Reminder: Scaling, Filling tomorrow at 2:00 PM with Dr Lim (08/12/2026)",
            ReminderRules.message(visit, ReminderRules.DAY_BEFORE),
        )
        assertEquals(
            "Reminder: Scaling, Filling in 3 hours, at 2:00 PM with Dr Lim (08/12/2026)",
            ReminderRules.message(visit, ReminderRules.THREE_HOURS_BEFORE),
        )
    }

    @Test
    fun message_withoutAppointmentOrServices() {
        assertEquals("Reminder: you have an appointment coming up at SmileCare.", ReminderRules.message(null, ReminderRules.DAY_BEFORE))
        val noServices = appointment("A1", "2026-12-08", "14:00", services = emptyList())
        assertTrue(ReminderRules.message(noServices, ReminderRules.HOUR_BEFORE).startsWith("Reminder: Dental appointment in 1 hour"))
    }
}
