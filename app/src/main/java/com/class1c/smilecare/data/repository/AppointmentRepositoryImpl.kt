package com.class1c.smilecare.data.repository

import com.class1c.smilecare.data.mapper.toDomain
import com.class1c.smilecare.data.remote.row.AppointmentRow
import com.class1c.smilecare.data.remote.row.AppointmentServiceRow
import com.class1c.smilecare.data.remote.row.ItemUsageRow
import com.class1c.smilecare.data.remote.row.JoinedAppointmentRow
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.ItemUsage
import com.class1c.smilecare.domain.repository.AppointmentRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Supabase implementation backed by the `appointments`, `appointment_services` and `item_usage` tables.
 */
@Singleton
class AppointmentRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient
) : AppointmentRepository {

    override suspend fun listAppointments(): List<Appointment> {
        return supabase.from(TABLE)
            .select(Columns.raw(JOINED_COLUMNS))
            .decodeList<JoinedAppointmentRow>()
            .map { it.toDomain() }
            .sortedWith(compareBy({ it.date }, { it.startTime }))
    }

    override suspend fun listAppointmentsForPatient(patientId: String): List<Appointment> {
        return supabase.from(TABLE).select(Columns.raw(JOINED_COLUMNS)) {
            filter { eq("patient_id", patientId) }
        }.decodeList<JoinedAppointmentRow>()
            .map { it.toDomain() }
            .sortedWith(compareBy({ it.date }, { it.startTime }))
    }

    override suspend fun listAppointmentsForDentist(dentistId: String): List<Appointment> {
        return supabase.from(TABLE).select(Columns.raw(JOINED_COLUMNS)) {
            filter { eq("dentist_id", dentistId) }
        }.decodeList<JoinedAppointmentRow>()
            .map { it.toDomain() }
            .sortedWith(compareBy({ it.date }, { it.startTime }))
    }

    override suspend fun getAppointmentById(appointmentId: String): Appointment? {
        return supabase.from(TABLE).select(Columns.raw(JOINED_COLUMNS)) {
            filter { eq("appointment_id", appointmentId) }
        }.decodeSingleOrNull<JoinedAppointmentRow>()?.toDomain()
    }

    override suspend fun listBookedSlots(fromDate: String, toDate: String): List<Appointment> {
        return supabase.from(TABLE).select {
            filter {
                gte("date", fromDate)
                lte("date", toDate)
                eq("status", "scheduled")
            }
        }.decodeList<AppointmentRow>()
            .map { it.toDomain() }
    }

    // the database trigger checks the slot again, so a
    // modified app still cannot book a past slot, a Sunday or more than 14 days ahead
    override suspend fun bookAppointment(appointment: Appointment, serviceIds: List<String>): String = withFriendlyErrors {
        val newId = generateAppointmentId()

        supabase.from(TABLE).insert(
            AppointmentRow(
                appointmentId = newId,
                patientId = appointment.patientID,
                dentistId = appointment.dentistID,
                date = appointment.date,
                startTime = appointment.startTime,
                reason = appointment.reason,
                status = "scheduled",
            )
        )
        // the services picked when booking (one row each, sent in one request).
        // they get replaced by what was actually done when the dentist completes the visit
        supabase.from(SERVICES_TABLE).insert(
            serviceIds.distinct().map { AppointmentServiceRow(appointmentId = newId, serviceId = it) }
        )
        newId
    }

    override suspend fun rescheduleAppointment(
        appointmentId: String,
        dentistId: String,
        date: String,
        startTime: String
    ) {
        withFriendlyErrors {
            supabase.from(TABLE).update(
                {
                    set("dentist_id", dentistId)
                    set("date", date)
                    set("start_time", startTime)
                }
            ) {
                filter { eq("appointment_id", appointmentId) }
            }
        }
    }

    override suspend fun cancelAppointment(appointmentId: String) {
        // no rows are deleted, the appointment is only marked as cancelled
        withFriendlyErrors {
            supabase.from(TABLE).update(
                {
                    set("status", "cancelled")
                }
            ) {
                filter { eq("appointment_id", appointmentId) }
            }
        }
    }

    override suspend fun completeAppointment(
        appointmentId: String,
        serviceIds: List<String>,
        clinicalNotes: String,
        items: List<ItemUsage>,
    ) {
        // complete_appointment() in the database replaces the services, saves the items,
        // deducts the stock and marks it completed in one step, so it can never be half done
        withFriendlyErrors {
            supabase.postgrest.rpc(
                "complete_appointment",
                buildJsonObject {
                    put("p_appointment_id", appointmentId)
                    putJsonArray("p_service_ids") { serviceIds.forEach { add(it) } }
                    put("p_clinical_notes", clinicalNotes)
                    putJsonArray("p_items") {
                        items.forEach { item ->
                            addJsonObject {
                                put("inventory_id", item.itemID)
                                put("quantity", item.quantity)
                            }
                        }
                    }
                },
            )
        }
    }

    override suspend fun listItemUsage(appointmentId: String): List<ItemUsage> = withFriendlyErrors {
        supabase.from(ITEM_USAGE_TABLE).select {
            filter { eq("appointment_id", appointmentId) }
            order("usage_id", Order.ASCENDING)
        }.decodeList<ItemUsageRow>().map { it.toDomain() }
    }

    // A00001, A00002, ... same idea as generateServiceId() in ServiceRepositoryImpl
    private suspend fun generateAppointmentId(): String {
        val lastId = supabase.from(TABLE).select {
            order("appointment_id", Order.DESCENDING)
            limit(1)
        }.decodeSingleOrNull<AppointmentRow>()?.appointmentId

        val next = lastId?.removePrefix("A")?.toIntOrNull()?.plus(1) ?: 1
        return "A%05d".format(next)
    }

    private companion object {
        const val TABLE = "appointments"
        const val SERVICES_TABLE = "appointment_services"
        const val ITEM_USAGE_TABLE = "item_usage"

        // patients(users(name)) goes appointments -> patients -> users to get the patient name
        const val JOINED_COLUMNS = "appointment_id, patient_id, dentist_id, date, start_time, end_time, " +
            "reason, clinical_notes, status, " +
            "patients(users(name)), dentists(users(name)), " +
            "appointment_services(service_id, services(*))"
    }
}
