package com.class1c.smilecare.features.appointments.reminders.presentation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.class1c.smilecare.features.appointments.reminders.ReminderNotifications
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.OutlineButton
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.ReminderNotificationCard
import com.class1c.smilecare.ui.components.SectionTitle
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTabs
import com.class1c.smilecare.ui.components.StatusTone
import com.class1c.smilecare.ui.components.TextAction
import com.class1c.smilecare.ui.components.ToggleRow

/**
 * Reminder settings. Changing them books the real reminders again (ReminderScheduler),
 * the preview and the test reminder use the patient's next appointment.
 */
@Composable
fun RemindersScreen(
    state: RemindersUIState,
    onEvent: (RemindersEvent) -> Unit,
    onBackClick: () -> Unit = {},
    onPreviewClick: () -> Unit = {},
) {
    // the patient may have changed notifications in the phone settings, so check again on return
    LifecycleResumeEffect(Unit) {
        onEvent(RemindersEvent.CheckPermission)
        onPauseOrDispose { }
    }

    SmileScreen(
        title = "Reminders",
        onBackClick = onBackClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "A gentle nudge.",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "One less thing to remember.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        ToggleRow(
            label = "Appointment reminders",
            description = "Receive a notification before your visit.",
            checked = state.remindersEnabled,
            onCheckedChange = { onEvent(RemindersEvent.ToggleReminders(it)) },
        )

        if (state.remindersEnabled && !state.notificationsAllowed) {
            NotificationsOffCard(onEvent = onEvent)
        }

        SectionTitle(title = "Remind me")
        SmileTabs(
            options = LEAD_TIME_OPTIONS,
            selectedIndex = LEAD_TIME_OPTIONS.indexOf(state.leadTime).coerceAtLeast(0),
            onSelect = { index -> onEvent(RemindersEvent.SelectLeadTime(LEAD_TIME_OPTIONS[index])) },
        )
        Text(
            text = when {
                !state.remindersEnabled -> "Choose when you want to be reminded."
                state.isLoading -> "Checking your appointments..."
                state.nextReminderAt != null -> "Next reminder: ${state.nextReminderAt}"
                else -> "Nothing to remind you about yet."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionTitle(title = "Your notification preview")
        if (state.remindersEnabled) {
            ReminderNotificationCard(
                message = state.previewMessage(),
            )
            if (state.notificationsAllowed) {
                OutlineButton(
                    text = "Send a test reminder",
                    onClick = { onEvent(RemindersEvent.SendTest) },
                )
                if (state.testSent) {
                    Text(
                        text = "Sent. Check your notification bar.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            NoticeCard(
                text = "Reminders are paused. Turn them on and choose a lead time to preview your notification.",
            )
        }

        NoticeCard(
            text = "Only appointment details appear in reminders. You can change these settings anytime.",
        )
        TextAction(
            text = "Preview notification shade",
            onClick = onPreviewClick,
        )
    }
}

// shown when the phone would block the reminder.
// first tap asks for permission, after a "no" it opens the phone settings instead
@Composable
private fun NotificationsOffCard(onEvent: (RemindersEvent) -> Unit) {
    val context = LocalContext.current
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        askedOnce = true
        onEvent(RemindersEvent.CheckPermission)
    }

    val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedOnce
    NoticeCard(
        title = "Notifications are off",
        text = "Allow notifications so SmileCare can remind you before your visit.",
        tone = StatusTone.WARNING,
    )
    PrimaryButton(
        text = if (canAsk) "Allow notifications" else "Open notification settings",
        onClick = {
            if (canAsk) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                context.startActivity(ReminderNotifications.settingsIntent(context))
            }
        },
    )
}
