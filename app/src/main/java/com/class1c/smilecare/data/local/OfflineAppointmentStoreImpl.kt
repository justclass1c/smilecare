package com.class1c.smilecare.data.local

import android.content.Context
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.AppointmentStatus
import com.class1c.smilecare.domain.model.SavedAppointments
import com.class1c.smilecare.domain.model.Service
import com.class1c.smilecare.domain.repository.OfflineAppointmentStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Saves the patient's appointments as a small JSON file in the app's private
 * "no backup" folder: other apps can't read it and it isn't copied to cloud backups.
 * Clinical notes are left out. Everything is deleted when the user logs out.
 */
@Singleton
class OfflineAppointmentStoreImpl @Inject constructor(
    @ApplicationContext context: Context,
    userSession: UserSession,
) : OfflineAppointmentStore {

    private val folder = File(context.noBackupFilesDir, "offline")
    private val json = Json { ignoreUnknownKeys = true }

    init {
        // logout = the session becomes null, so delete the saved copies
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var wasLoggedIn = false
            userSession.currentUser.collect { user ->
                if (user == null && wasLoggedIn) clear()
                wasLoggedIn = user != null
            }
        }
    }

    override suspend fun save(userId: String, appointments: List<Appointment>) = withContext(Dispatchers.IO) {
        folder.mkdirs()
        val saved = SavedFile(System.currentTimeMillis(), appointments.map { it.toSaved() })
        fileFor(userId).writeText(json.encodeToString(SavedFile.serializer(), saved))
    }

    override suspend fun load(userId: String): SavedAppointments? = withContext(Dispatchers.IO) {
        val file = fileFor(userId)
        if (!file.exists()) return@withContext null
        runCatching {
            val saved = json.decodeFromString(SavedFile.serializer(), file.readText())
            SavedAppointments(saved.appointments.map { it.toDomain() }, saved.savedAt)
        }.getOrNull()
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) { folder.deleteRecursively() }
    }

    // one file per user, the id is cleaned so it's always a safe file name
    private fun fileFor(userId: String) = File(folder, "appointments_${userId.replace(Regex("[^A-Za-z0-9-]"), "_")}.json")

    // what is written to the file (no clinical notes)
    @Serializable
    private data class SavedFile(val savedAt: Long, val appointments: List<SavedAppointment>)

    @Serializable
    private data class SavedAppointment(
        val id: String,
        val patientId: String,
        val dentistId: String,
        val date: String,
        val startTime: String,
        val endTime: String? = null,
        val reason: String = "",
        val status: String,
        val patientName: String = "",
        val dentistName: String = "",
        val services: List<SavedService> = emptyList(),
    )

    @Serializable
    private data class SavedService(val id: String, val name: String, val price: Float, val duration: Int)

    private fun Appointment.toSaved() = SavedAppointment(
        id = appointmentID,
        patientId = patientID,
        dentistId = dentistID,
        date = date,
        startTime = startTime,
        endTime = endTime,
        reason = reason,
        status = status.name,
        patientName = patientName,
        dentistName = dentistName,
        services = services.map { SavedService(it.serviceID, it.serviceName, it.price, it.duration) },
    )

    private fun SavedAppointment.toDomain() = Appointment(
        appointmentID = id,
        patientID = patientId,
        dentistID = dentistId,
        date = date,
        startTime = startTime,
        endTime = endTime,
        reason = reason,
        status = AppointmentStatus.entries.firstOrNull { it.name == status } ?: AppointmentStatus.SCHEDULED,
        patientName = patientName,
        dentistName = dentistName,
        services = services.map {
            Service(
                serviceID = it.id,
                serviceName = it.name,
                description = "",
                price = it.price,
                modifiedDate = "",
                isActive = true,
                duration = it.duration,
            )
        },
    )
}
