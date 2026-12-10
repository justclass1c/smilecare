package com.class1c.smilecare.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.class1c.smilecare.MainActivity
import com.class1c.smilecare.R
import com.class1c.smilecare.domain.model.Equipment
import com.class1c.smilecare.domain.model.Item
import com.class1c.smilecare.domain.model.STATUS_OVERDUE

/**
 * Posts the clinic alert notifications shown when the app opens.
 *
 * Two alerts are supported:
 * - one when inventory items have run out of stock (`quantity <= 0`),
 * - one when equipment maintenance is overdue.
 *
 * The notification channel is created on demand so it also works after the app
 * data is cleared. Notifications are silently skipped when the user has not
 * granted the Android 13+ notification permission.
 */
object ClinicAlertsNotifier {

    private const val CHANNEL_ID = "clinic_alerts"
    private const val CHANNEL_NAME = "Clinic alerts"
    private const val CHANNEL_DESCRIPTION = "Out of stock items and overdue equipment"

    private const val OUT_OF_STOCK_ID = 1001
    private const val OVERDUE_EQUIPMENT_ID = 1002

    /**
     * Only the clinic nurse account receives the inventory and equipment alerts.
     * Every other account (and a signed-out app) must not see them.
     */
    private const val ALERTS_ACCOUNT_EMAIL = "nurse@smilecare.com"

    /** True when [email] belongs to the account that should receive clinic alerts. */
    fun isAlertsAccount(email: String?): Boolean =
        email?.trim()?.equals(ALERTS_ACCOUNT_EMAIL, ignoreCase = true) == true

    /** Removes both alerts, e.g. after logging out or logging in as another account. */
    fun clear(context: Context) {
        cancel(context, OUT_OF_STOCK_ID)
        cancel(context, OVERDUE_EQUIPMENT_ID)
    }

    /** Creates the notification channel. Safe to call repeatedly. */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = CHANNEL_DESCRIPTION
        }
        manager.createNotificationChannel(channel)
    }

    /** True when the app is allowed to post notifications. */
    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * Posts the alerts for the given data. Only categories that currently have
     * a problem produce a notification, so nothing is shown when everything is
     * fine.
     */
    fun notifyIfNeeded(
        context: Context,
        items: List<Item>,
        equipment: List<Equipment>,
    ) {
        if (!canPost(context)) return
        ensureChannel(context)

        val outOfStock = items.filter { it.quantity <= 0 }
        if (outOfStock.isNotEmpty()) {
            post(
                context = context,
                notificationId = OUT_OF_STOCK_ID,
                title = "Inventory out of stock",
                message = "Out of stock: " + outOfStock.joinToString { it.itemName } + ".",
            )
        } else {
            cancel(context, OUT_OF_STOCK_ID)
        }

        val overdue = equipment.filter { it.status == STATUS_OVERDUE }
        if (overdue.isNotEmpty()) {
            post(
                context = context,
                notificationId = OVERDUE_EQUIPMENT_ID,
                title = "Equipment maintenance overdue",
                message = "Overdue: " + overdue.joinToString { it.equipmentName } + ".",
            )
        } else {
            cancel(context, OVERDUE_EQUIPMENT_ID)
        }
    }

    private fun cancel(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    private fun post(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
    ) {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
