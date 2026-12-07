package com.class1c.smilecare

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.HomeDashboard
import com.class1c.smilecare.domain.model.Payment
import com.class1c.smilecare.domain.model.PaymentMethod
import com.class1c.smilecare.domain.model.PaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Test cases for the numbers and the next appointment on the home dashboard. */
class HomeDashboardTest {

    // Monday 7 Dec 2026, 10:30 am in the clinic. used as "now" so the tests don't depend on the real date
    private val now = LocalDateTime.of(2026, 12, 7, 10, 30)
    private val today: LocalDate = now.toLocalDate()
    private val malaysia: ZoneId = ZoneId.of("Asia/Kuala_Lumpur")

    private fun appointment(
        id: String,
        date: String = "2026-12-07",
        time: String,
        status: AppointmentStatus = AppointmentStatus.SCHEDULED,
    ) = Appointment(
        appointmentID = id,
        patientID = "p1",
        dentistID = "d1",
        date = date,
        startTime = time,
        endTime = null,
        reason = "",
        status = status,
    )

    private fun payment(id: String, total: Double, paidAt: String?, status: PaymentStatus = PaymentStatus.PAID) = Payment(
        paymentID = id,
        appointmentID = "A$id",
        patientID = "p1",
        items = emptyList(),
        subtotal = total,
        insuranceDiscount = 0.0,
        prizeDiscount = 0.0,
        totalAmount = total,
        status = status,
        method = if (status == PaymentStatus.PAID) PaymentMethod.CASH else null,
        cardLast4 = null,
        issuedAt = "2026-12-07T01:00:00+00:00",
        paidAt = paidAt,
    )

    private val day = listOf(
        appointment("A1", time = "09:00", status = AppointmentStatus.COMPLETED),
        appointment("A2", time = "10:00"), // started 10:00, still going at 10:30
        appointment("A3", time = "11:00"),
        appointment("A4", time = "14:00", status = AppointmentStatus.CANCELLED),
        appointment("A5", date = "2026-12-08", time = "09:00"), // tomorrow
    )

    @Test
    fun todaysAppointments_leaveOutCancelledAndOtherDays() {
        assertEquals(listOf("A1", "A2", "A3"), HomeDashboard.todaysAppointments(day, today).map { it.appointmentID })
    }

    @Test
    fun stillToCome_onlyCountsScheduledOnesThatHaveNotStarted() {
        assertEquals(1, HomeDashboard.stillToCome(day, now)) // A3 at 11:00
    }

    @Test
    fun completedToday_countsTodaysCompletedVisits() {
        assertEquals(1, HomeDashboard.completedToday(day, today))
    }

    @Test
    fun nextAppointment_staffSeeTheOneInProgressFirst_andOnlyToday() {
        val next = HomeDashboard.nextAppointment(day, now, todayOnly = true)

        assertEquals("A2", next?.appointmentID)
        assertTrue(HomeDashboard.isInProgress(next!!, now))
    }

    @Test
    fun nextAppointment_anEndedOneIsNotNext() {
        val late = now.withHour(12) // A2 ended at 11:00, A3 (11:00) ends at 12:00
        assertNull(HomeDashboard.nextAppointment(day, late, todayOnly = true))
    }

    @Test
    fun nextAppointment_patientCanSeeAFutureDay() {
        val evening = now.withHour(18)
        assertEquals("A5", HomeDashboard.nextAppointment(day, evening, todayOnly = false)?.appointmentID)
        assertNull(HomeDashboard.nextAppointment(day, evening, todayOnly = true))
        assertFalse(HomeDashboard.isInProgress(day[4], evening))
    }

    @Test
    fun collectedToday_onlySumsInvoicesPaidToday() {
        val payments = listOf(
            payment("1", 60.0, "2026-12-07T02:00:00+00:00"), // 10:00 am malaysia, today
            payment("2", 45.5, "2026-12-07T05:30:00+00:00"), // today
            payment("3", 99.0, "2026-12-06T02:00:00+00:00"), // yesterday
            payment("4", 80.0, null, status = PaymentStatus.PENDING), // not paid
        )
        val collected = HomeDashboard.collectedOn(payments, today, malaysia)

        assertEquals(105.5, collected.total, 0.0)
        assertEquals(2, collected.count)
    }

    @Test
    fun collectedToday_usesMalaysiaTime_notUtc() {
        // 6 Dec 17:30 UTC = 7 Dec 01:30 in malaysia, so it counts for the 7th
        val lateNight = payment("1", 30.0, "2026-12-06T17:30:00+00:00")

        assertEquals(1, HomeDashboard.collectedOn(listOf(lateNight), today, malaysia).count)
        assertEquals(0, HomeDashboard.collectedOn(listOf(lateNight), today.minusDays(1), malaysia).count)
    }
}
