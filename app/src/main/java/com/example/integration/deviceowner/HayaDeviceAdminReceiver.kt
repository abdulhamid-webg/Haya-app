package com.example.integration.deviceowner

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.example.HayaApplication
import com.example.data.local.RestrictionHistoryEntity
import com.example.domain.model.EnforcementEventCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Official Android Enterprise DeviceAdminReceiver for Haya.
 * Receives real Device Admin / Device Owner lifecycle events.
 * Does NOT simulate privileges or hide administration controls.
 */
class HayaDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        recordEvent(context, "Device Admin enabled", "Haya administrator component activated.")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        recordEvent(context, "Device Admin disabled", "Haya administrator component was deactivated.")
    }

    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        super.onProfileProvisioningComplete(context, intent)
        recordEvent(context, "Provisioning complete", "Android Enterprise provisioning completed.")
    }

    private fun recordEvent(context: Context, action: String, details: String) {
        val app = context.applicationContext as? HayaApplication ?: return
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                app.container.database.restrictionHistoryDao().insert(
                    RestrictionHistoryEntity(
                        category = EnforcementEventCategory.DEVICE_OWNER.name,
                        action = action,
                        succeeded = true,
                        details = details
                    )
                )
                app.container.deviceOwnerManager.refreshState()
            }
        }
    }
}
