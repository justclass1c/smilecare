package com.class1c.smilecare.features.appointments.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

// run by WorkManager at the reminder time, even if the app is closed or the phone restarted
class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val message = inputData.getString(KEY_MESSAGE) ?: return Result.success()
        val notificationId = inputData.getInt(KEY_NOTIFICATION_ID, 0)
        ReminderNotifications.show(applicationContext, notificationId, message)
        return Result.success()
    }

    companion object {
        const val KEY_MESSAGE = "message"
        const val KEY_NOTIFICATION_ID = "notification_id"
    }
}
