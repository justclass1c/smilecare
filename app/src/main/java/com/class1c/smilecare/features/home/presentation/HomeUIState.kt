package com.class1c.smilecare.features.home.presentation

import com.class1c.smilecare.domain.model.user.User
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class HomeUIState(
    val user: User? = null,
    val date: String = "",

    // role-specific counters (filled by HomeViewModel.refresh() from the repositories)
    val todayAppointmentCount: Int = 0,
    val todayAppointmentHint: String = "",   // e.g. "2 still to come"
    val secondaryMetric: String = "",   // "Patients treated" (dentist) or "Collected today" (nurse)
    val secondaryMetricHint: String = "",    // e.g. "4 invoices paid today"

    val upcomingAppointment: AppointmentSummary? = null,
    val offlineSince: String? = null, // patient with no internet: the card comes from the saved copy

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
