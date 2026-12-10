package com.class1c.smilecare

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.class1c.smilecare.di.UserSession
import com.class1c.smilecare.domain.model.user.UserRole
import com.class1c.smilecare.domain.repository.EquipmentRepository
import com.class1c.smilecare.domain.repository.ItemRepository
import com.class1c.smilecare.notifications.ClinicAlertsNotifier
import com.class1c.smilecare.ui.SmileCareApp
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Required so Hilt can inject into this Activity and any `hiltViewModel()` it hosts. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var userSession: UserSession
    @Inject lateinit var itemRepository: ItemRepository
    @Inject lateinit var equipmentRepository: EquipmentRepository

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            checkClinicAlerts()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ClinicAlertsNotifier.ensureChannel(this)
        setContent {
            val currentUser by userSession.currentUser.collectAsStateWithLifecycle()
            SmileCareApp(role = currentUser?.role ?: UserRole.PATIENT) // login as patient by default

            // Inventory/equipment alerts belong to the nurse account only. Running
            // this on every session change means another login (or a logout) also
            // removes the alerts left by a previous nurse session.
            LaunchedEffect(currentUser?.email) {
                if (ClinicAlertsNotifier.isAlertsAccount(currentUser?.email)) {
                    requestNotificationPermissionIfNeeded()
                    checkClinicAlerts()
                } else {
                    ClinicAlertsNotifier.clear(this@MainActivity)
                }
            }
        }
    }

    /**
     * Asks for the Android 13+ notification permission. The check runs again
     * from the result callback so the alerts show as soon as it is granted.
     */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** Checks the inventory and equipment for the nurse account and posts alerts. */
    private fun checkClinicAlerts() {
        if (!ClinicAlertsNotifier.canPost(this)) return

        lifecycleScope.launch {
            runCatching {
                val items = itemRepository.listItems()
                val equipment = equipmentRepository.listEquipment()
                ClinicAlertsNotifier.notifyIfNeeded(
                    context = this@MainActivity,
                    items = items,
                    equipment = equipment,
                )
            }
        }
    }
}
