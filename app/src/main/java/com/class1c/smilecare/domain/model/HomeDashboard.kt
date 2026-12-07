package com.class1c.smilecare.domain.model

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId

// counting rules for the home dashboard. plain kotlin so it can be unit tested.
// "today" and "now" are passed in (malaysia time), so the tests don't depend on the real date
object HomeDashboard {

    data class Collected(val total: Double, val count: Int)

    // today's visits that weren't cancelled
    fun todaysAppointments(appointments: List<Appointment>, today: LocalDate): List<Appointment> =
        appointments.filter { it.date == today.toString() && it.status != AppointmentStatus.CANCELLED }

    // still scheduled today and not started yet
    fun stillToCome(appointments: List<Appointment>, now: LocalDateTime): Int =
        todaysAppointments(appointments, now.toLocalDate()).count {
            it.status == AppointmentStatus.SCHEDULED && startOf(it).isAfter(now)
        }

    fun completedToday(appointments: List<Appointment>, today: LocalDate): Int =
        todaysAppointments(appointments, today).count { it.status == AppointmentStatus.COMPLETED }

    // earliest scheduled visit that hasn't ended yet. todayOnly = staff's "up next today"
    fun nextAppointment(appointments: List<Appointment>, now: LocalDateTime, todayOnly: Boolean): Appointment? =
        appointments
            .filter { it.status == AppointmentStatus.SCHEDULED }
            .filter { !todayOnly || it.date == now.toLocalDate().toString() }
            .filter { endOf(it).isAfter(now) }
            .minByOrNull { startOf(it) }

    // its hour has started but not ended yet
    fun isInProgress(appointment: Appointment, now: LocalDateTime): Boolean =
        !startOf(appointment).isAfter(now) && endOf(appointment).isAfter(now)

    // invoices paid on [today] in the clinic's time zone (the db stores the time in UTC)
    fun collectedOn(payments: List<Payment>, today: LocalDate, zone: ZoneId): Collected {
        val paidToday = payments.filter { it.status == PaymentStatus.PAID && paidDate(it, zone) == today }
        val total = paidToday.fold(BigDecimal.ZERO) { sum, payment -> sum + BigDecimal.valueOf(payment.totalAmount) }
        return Collected(total.toDouble(), paidToday.size)
    }

    private fun paidDate(payment: Payment, zone: ZoneId): LocalDate? =
        payment.paidAt?.let { runCatching { OffsetDateTime.parse(it).atZoneSameInstant(zone).toLocalDate() }.getOrNull() }

    private fun startOf(appointment: Appointment): LocalDateTime =
        LocalDateTime.of(LocalDate.parse(appointment.date), LocalTime.parse(appointment.startTime))

    // every appointment is a one hour slot
    private fun endOf(appointment: Appointment): LocalDateTime = startOf(appointment).plusHours(1)
}
