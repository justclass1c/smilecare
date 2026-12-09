package com.class1c.smilecare.domain.repository

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.SavedAppointments

// a copy of the patient's appointments kept on the phone, so they can still see
// them without internet. one copy per user, deleted on logout
interface OfflineAppointmentStore {
    suspend fun save(userId: String, appointments: List<Appointment>)

    // null if nothing was saved for this user yet
    suspend fun load(userId: String): SavedAppointments?

    suspend fun clear()
}
