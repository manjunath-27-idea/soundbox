package com.soundbox.receiver

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.soundbox.di.ServiceLocator
import com.soundbox.prefs.SettingsStore
import com.soundbox.service.UpiNotificationListenerService

/**
 * Re-verify that the notification listener is still bound after a device reboot
 * (or package replacement), and re-establish the foreground announcement service.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        // Ensure DI and preferences are initialised for any in-process consumers.
        SettingsStore.init(context.applicationContext)
        ServiceLocator.init(context.applicationContext)

        // Re-verify service binding.
        val listenerBound = UpiNotificationListenerService.isListenerEnabled(context)

        if (listenerBound) {
            // Re-establish foreground presence so TTS announcements keep working.
            try {
                val pm = context.packageManager
                pm.setComponentEnabledSetting(
                    ComponentName(context, UpiNotificationListenerService::class.java),
                    android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    android.content.pm.PackageManager.DONT_KILL_APP
                )
            } catch (_: Exception) {
                // Ignore — listener state is what matters.
            }
        }
    }
}
