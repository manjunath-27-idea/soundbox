package com.soundbox.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.soundbox.di.ServiceLocator
import com.soundbox.service.UpiNotificationListenerService

/**
 * Re-verify that the notification listener is still bound after a device reboot
 * (or package replacement), and re-establish the foreground announcement service.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action != "android.intent.action.BOOT_COMPLETED" &&
            action != "android.intent.action.MY_PACKAGE_REPLACED") {
            return
        }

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

        // Ensure DI is initialised for any in-process consumers.
        ServiceLocator.init(context.applicationContext)
    }
}
