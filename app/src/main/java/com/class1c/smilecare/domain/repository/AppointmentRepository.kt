package com.class1c.smilecare.domain.repository

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.ItemUsage

/**
 * The domain owns this contract. The data layer implements it, features depend on it.
 * Depending on the interface (not the implementation) is what keeps a single source of truth.
 */
interface AppointmentRepository {
    // nurse sees every appointment
    suspend fun listAppointments(): List<Appointment>

    suspend fun listAppointmentsForPatient(patientId: String): List<Appointment>

    suspend fun listAppointmentsForDentist(dentistId: String): List<Appointment>

    suspend fun getAppointmentById(appointmentId: String): Appointment?

    // only scheduled appointments between the two dates (yyyy-MM-dd), used for the double booking check
    suspend fun listBookedSlots(fromDate: String, toDate: String): List<Appointment>

    // one or more services. returns the new appointmentID
    suspend fun bookAppointment(appointment: Appointment, serviceIds: List<String>): String

    suspend fun rescheduleAppointment(appointmentId: String, dentistId: String, date: String, startTime: String)

    suspend fun cancelAppointment(appointmentId: String)

    // one all-or-nothing step in the database (complete_appointment). saves the items used
    // and deducts them from the inventory. the end time is set by the server, and it
    // refuses if the appointment has not started yet or there isn't enough stock
    suspend fun completeAppointment(
        appointmentId: String,
        serviceIds: List<String>,
        clinicalNotes: String,
        items: List<ItemUsage>,
    )

    // the items used in a completed appointment (from the item_usage table)
    suspend fun listItemUsage(appointmentId: String): List<ItemUsage>
}
