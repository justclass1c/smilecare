package com.class1c.smilecare.features.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.HomeDashboard
import com.class1c.smilecare.domain.model.OfflineException
import com.class1c.smilecare.domain.model.user.Dentist
import com.class1c.smilecare.domain.model.user.Nurse
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.repository.AppointmentRepository
import com.class1c.smilecare.domain.repository.OfflineAppointmentStore
import com.class1c.smilecare.domain.repository.PaymentRepository
import com.class1c.smilecare.features.appointments.components.formatDate
import com.class1c.smilecare.features.appointments.components.formatSavedTime
import com.class1c.smilecare.features.appointments.components.formatTime
import com.class1c.smilecare.features.appointments.components.serviceNames
import com.class1c.smilecare.features.appointments.reminders.ReminderScheduler
import com.class1c.smilecare.features.payments.components.CLINIC_ZONE
import com.class1c.smilecare.features.payments.components.formatMoney
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val userSession: UserSession,
    private val appointmentRepository: AppointmentRepository,
    private val paymentRepository: PaymentRepository,
    private val offlineStore: OfflineAppointmentStore,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUIState())
    val uiState: StateFlow<HomeUIState> = _uiState.asStateFlow()

    init {
        _uiState.update { it.copy(date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM")).uppercase()) }
        viewModelScope.launch {
            userSession.currentUser.collect { user ->
                _uiState.update { it.copy(user = user) }
            }
        }
    }

    /** Loads the dashboard numbers and the next appointment. Called every time Home is shown. */
    fun refresh() {
        val user = userSession.currentUser.value ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            // clinic time (malaysia), the same as the payment screens
            val now = LocalDateTime.now(CLINIC_ZONE)
            val today = now.toLocalDate()

            runCatching {
                when (user) {
                    // patient: only the next booking, no number cards.
                    // with no internet it comes from the copy saved on the phone
                    is Patient -> {
                        var savedAt: Long? = null
                        val mine = try {
                            appointmentRepository.listAppointmentsForPatient(user.id).also {
                                runCatching { offlineStore.save(user.id, it) }
                                runCatching { reminderScheduler.sync(it) } // book the reminders again
                            }
                        } catch (e: OfflineException) {
                            val saved = offlineStore.load(user.id) ?: throw e
                            savedAt = saved.savedAt
                            saved.appointments
                        }
                        Dashboard(
                            next = HomeDashboard.nextAppointment(mine, now, todayOnly = false),
                            offlineSince = savedAt?.let { formatSavedTime(it) },
                        )
                    }

                    // dentist: own visits today + how many are done
                    is Dentist -> {
                        val mine = appointmentRepository.listAppointmentsForDentist(user.id)
                        Dashboard(
                            todayCount = HomeDashboard.todaysAppointments(mine, today).size,
                            stillToCome = HomeDashboard.stillToCome(mine, now),
                            secondary = HomeDashboard.completedToday(mine, today).toString(),
                            secondaryHint = "Completed today",
                            next = HomeDashboard.nextAppointment(mine, now, todayOnly = true),
                        )
                    }

                    // nurse: whole clinic today + money collected today
                    is Nurse -> {
                        val all = appointmentRepository.listAppointments()
                        val collected = HomeDashboard.collectedOn(paymentRepository.listPayments(), today, CLINIC_ZONE)
                        Dashboard(
                            todayCount = HomeDashboard.todaysAppointments(all, today).size,
                            stillToCome = HomeDashboard.stillToCome(all, now),
                            secondary = formatMoney(collected.total),
                            secondaryHint = if (collected.count == 1) "1 invoice paid today" else "${collected.count} invoices paid today",
                            next = HomeDashboard.nextAppointment(all, now, todayOnly = true),
                        )
                    }
                }
            }.onSuccess { dashboard ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        todayAppointmentCount = dashboard.todayCount,
                        todayAppointmentHint = todayHint(dashboard.todayCount, dashboard.stillToCome),
                        secondaryMetric = dashboard.secondary,
                        secondaryMetricHint = dashboard.secondaryHint,
                        upcomingAppointment = dashboard.next?.let { appt -> toSummary(appt, user is Patient, now) },
                        offlineSince = dashboard.offlineSince,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isLoading = false, error = error.message ?: "Could not load your dashboard.")
                }
            }
        }
    }

    // "2 still to come", "All done for today" or "No visits today"
    private fun todayHint(total: Int, stillToCome: Int): String = when {
        total == 0 -> "No visits today"
        stillToCome == 0 -> "All done for today"
        else -> "$stillToCome still to come"
    }

    // patient sees the service as the title, staff see the patient name with the service under it
    private fun toSummary(appointment: Appointment, forPatient: Boolean, now: LocalDateTime) = AppointmentSummary(
        id = appointment.appointmentID,
        title = if (forPatient) serviceNames(appointment) else appointment.patientName,
        subtitle = if (forPatient) null else serviceNames(appointment),
        dentistName = appointment.dentistName,
        date = formatDate(appointment.date),
        time = formatTime(appointment.startTime),
        status = if (HomeDashboard.isInProgress(appointment, now)) "In progress" else "Scheduled",
    )

    // what refresh() works out for each role
    private data class Dashboard(
        val todayCount: Int = 0,
        val stillToCome: Int = 0,
        val secondary: String = "",
        val secondaryHint: String = "",
        val next: Appointment? = null,
        val offlineSince: String? = null,
    )
}
