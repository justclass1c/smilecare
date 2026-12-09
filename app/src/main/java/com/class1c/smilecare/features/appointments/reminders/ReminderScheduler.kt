package com.class1c.smilecare.features.appointments.reminders

import android.content.Context
import androidx.core.content.edit
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.Appointment
import com.class1c.smilecare.domain.model.ReminderRules
import com.class1c.smilecare.domain.model.user.Patient
import com.class1c.smilecare.features.payments.components.CLINIC_ZONE
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the patient's reminder settings and books one WorkManager job per upcoming visit.
 * WorkManager runs the job at the right time even if the app is closed.
 * Called whenever the patient's appointments are loaded or the settings change.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    userSession: UserSession,
) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val workManager get() = WorkManager.getInstance(context)

    init {
        // logout, or a staff account on this phone: remove the patient's reminders
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            var wasLoggedIn = false
            userSession.currentUser.collect { user ->
                if ((user == null && wasLoggedIn) || (user != null && user !is Patient)) cancelAll()
                wasLoggedIn = user != null
            }
        }
    }

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit { putBoolean(KEY_ENABLED, value) }

    var leadTime: String
        get() = prefs.getString(KEY_LEAD_TIME, null)?.takeIf { it in ReminderRules.OPTIONS } ?: ReminderRules.DAY_BEFORE
        set(value) = prefs.edit { putString(KEY_LEAD_TIME, value) }

    // throws away the old jobs and books new ones from the patient's full appointment list,
    // so rescheduled or cancelled visits are handled too
    fun sync(appointments: List<Appointment>) {
        cancelAll()
        if (!enabled) return
        val now = LocalDateTime.now(CLINIC_ZONE) // appointment times are malaysia time
        val option = leadTime
        ReminderRules.upcoming(appointments, option, now).forEach { appointment ->
            val remindAt = ReminderRules.reminderTime(appointment, option) ?: return@forEach
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(Duration.between(now, remindAt))
                .setInputData(
                    workDataOf(
                        ReminderWorker.KEY_MESSAGE to ReminderRules.message(appointment, option),
                        ReminderWorker.KEY_NOTIFICATION_ID to appointment.appointmentID.hashCode(),
                    )
                )
                .addTag(TAG)
                .build()
            workManager.enqueueUniqueWork("reminder-${appointment.appointmentID}", ExistingWorkPolicy.REPLACE, request)
        }
    }

    fun cancelAll() {
        workManager.cancelAllWorkByTag(TAG)
    }

    // goes through the same worker as a real reminder, just with no waiting
    fun sendTest(message: String) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(
                workDataOf(
                    ReminderWorker.KEY_MESSAGE to message,
                    ReminderWorker.KEY_NOTIFICATION_ID to TEST_NOTIFICATION_ID,
                )
            )
            .build()
        workManager.enqueue(request)
    }

    private companion object {
        const val PREFS_NAME = "reminder_settings" // same file and keys as before, so saved choices are kept
        const val KEY_ENABLED = "reminders_enabled"
        const val KEY_LEAD_TIME = "lead_time"
        const val TAG = "appointment_reminder"
        const val TEST_NOTIFICATION_ID = 1
    }
}
