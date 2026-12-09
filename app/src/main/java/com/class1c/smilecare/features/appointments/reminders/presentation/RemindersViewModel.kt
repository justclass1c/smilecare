package com.class1c.smilecare.features.appointments.reminders.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.HomeDashboard
import com.class1c.smilecare.domain.model.ReminderRules
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.domain.repository.AppointmentRepository
import com.class1c.smilecare.domain.repository.OfflineAppointmentStore
import com.class1c.smilecare.features.appointments.reminders.ReminderNotifications
import com.class1c.smilecare.features.appointments.reminders.ReminderScheduler
import com.class1c.smilecare.features.payments.components.CLINIC_ZONE
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/**
 * Reminder settings. The choices are saved by ReminderScheduler, which also books
 * a real notification before each upcoming visit (WorkManager).
 */
@HiltViewModel
class RemindersViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val appointmentRepository: AppointmentRepository,
    private val offlineStore: OfflineAppointmentStore,
    private val scheduler: ReminderScheduler,
    private val userSession: UserSession,
) : ViewModel() {

    // the patient's appointments. null until loaded, or if they couldn't be loaded at all
    private var appointments: List<Appointment>? = null

    private val _uiState = MutableStateFlow(
        RemindersUIState(
            remindersEnabled = scheduler.enabled,
            leadTime = scheduler.leadTime,
            notificationsAllowed = ReminderNotifications.canPost(context),
        )
    )

    val uiState: StateFlow<RemindersUIState> = _uiState.asStateFlow()

    init {
        loadAppointments()
    }

    fun onEvent(event: RemindersEvent) {
        when (event) {
            is RemindersEvent.ToggleReminders -> {
                scheduler.enabled = event.enabled
                _uiState.update { it.copy(remindersEnabled = event.enabled, testSent = false) }
                reschedule()
            }

            is RemindersEvent.SelectLeadTime -> {
                scheduler.leadTime = event.leadTime
                _uiState.update { it.copy(leadTime = event.leadTime, testSent = false) }
                reschedule()
            }

            RemindersEvent.SendTest -> {
                scheduler.sendTest(_uiState.value.previewMessage())
                _uiState.update { it.copy(testSent = true) }
            }

            RemindersEvent.CheckPermission -> {
                _uiState.update { it.copy(notificationsAllowed = ReminderNotifications.canPost(context)) }
            }
        }
    }

    private fun loadAppointments() {
        val patient = userSession.currentUser.value as? Patient ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            // no internet: use the copy saved on the phone
            val list = runCatching { appointmentRepository.listAppointmentsForPatient(patient.id) }
                .getOrElse { runCatching { offlineStore.load(patient.id)?.appointments }.getOrNull() }
            appointments = list
            if (list != null) scheduler.sync(list)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    nextAppointment = list?.let { all -> HomeDashboard.nextAppointment(all, LocalDateTime.now(CLINIC_ZONE), todayOnly = false) },
                    nextReminderAt = nextReminderText(list),
                )
            }
        }
    }

    // settings changed: book the reminders again with the new choice
    private fun reschedule() {
        val list = appointments
        if (list != null) scheduler.sync(list) else if (!scheduler.enabled) scheduler.cancelAll()
        _uiState.update { it.copy(nextReminderAt = nextReminderText(list)) }
    }

    private fun nextReminderText(list: List<Appointment>?): String? {
        if (list == null || !scheduler.enabled) return null
        val option = scheduler.leadTime
        val next = ReminderRules.upcoming(list, option, LocalDateTime.now(CLINIC_ZONE)).firstOrNull() ?: return null
        return ReminderRules.reminderTime(next, option)
            ?.format(DateTimeFormatter.ofPattern("EEE, d MMM 'at' h:mm a", Locale.ENGLISH))
    }
}
