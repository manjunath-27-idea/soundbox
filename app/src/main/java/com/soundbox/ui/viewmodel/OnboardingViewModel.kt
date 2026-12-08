package com.soundbox.ui.viewmodel

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import com.soundbox.service.UpiNotificationListenerService

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context = application.applicationContext

    val notificationAccessGranted: Boolean
        get() = UpiNotificationListenerService.isListenerEnabled(context)

    val postNotificationsGranted: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.areNotificationsEnabled()
        } else true

    val batteryExemptionGranted: Boolean
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else true

    fun openNotificationListenerSettings() =
        UpiNotificationListenerService.openNotificationListenerSettings(context)

    fun requestBatteryExemption(context: Context) {
        val intent = android.content.Intent(
            android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
        ).apply {
            data = android.net.Uri.parse("package:${context.packageName}")
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun requestPostNotifications(activity: androidx.activity.ComponentActivity,
                                 launcher: androidx.activity.result.contract.ActivityResultContracts.RequestPermissionLauncher) {
        launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
}
