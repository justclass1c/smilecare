package com.class1c.smilecare.features.home.presentation

import com.class1c.smilecare.domain.model.user.User
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class HomeUIState(
    val user: User? = null,
    val date: String = "",

    // role-specific counters (filled by the ViewModel from repositories later)
    val todayAppointmentCount: Int = 0,
    val secondaryMetric: String = "",   // "Patients treated" (dentist) or "Collected today" (nurse)

    val upcomingAppointment: AppointmentSummary? = null,

    val isLoading: Boolean = false,
    val error: String? = null
)

data class AppointmentSummary(
    val id: String,
    val title: String,
    val subtitle: String?,
    val dentistName: String,
    val date: String,
    val time: String,
    val status: String
)
