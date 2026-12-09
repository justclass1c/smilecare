package com.class1c.smilecare.features.appointments.appointmentdetail.presentation

import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.ItemUsage
import com.class1c.smilecare.domain.model.Payment
import com.class1c.smilecare.domain.model.user.Patient

data class AppointmentDetailUIState(
    val appointment: Appointment? = null,
    val patient: Patient? = null, // only loaded for the dentist and nurse (allergies etc.)
    val payment: Payment? = null, // the invoice, once one is issued for a completed appointment
    val itemsUsed: List<ItemUsage> = emptyList(), // staff only: items used in a completed visit
    val offlineSince: String? = null, // patient with no internet: shown from the saved copy, null = online
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)
