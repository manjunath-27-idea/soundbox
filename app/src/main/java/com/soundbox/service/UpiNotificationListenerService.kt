package com.soundbox.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.soundbox.R
import com.soundbox.di.ServiceLocator
import com.soundbox.data.local.PaymentEntity
import com.soundbox.prefs.SettingsStore
import com.soundbox.ui.MainActivity
import com.soundbox.utils.NotificationDedupCache
import com.soundbox.utils.PaymentNotificationParser
import com.soundbox.utils.VoiceAnnouncerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.util.concurrent.TimeUnit

/**
 * NotificationListenerService that passively reads incoming UPI push notifications,
 * parses incoming credits only, persists them to Room, and announces them via TTS.
 */
class UpiNotificationListenerService : NotificationListenerService() {

    private val scope: CoroutineScope = CoroutineScope(Job() + Dispatchers.Default)
    private val amountFormat = DecimalFormat("0.00")

    private lateinit var voice: VoiceAnnouncerManager
    private lateinit var settings: SettingsStore

    override fun onCreate() {
        super.onCreate()
        voice = ServiceLocator.voiceAnnouncer
        settings = SettingsStore
        applySettingsToVoice()
        startForegroundServiceIfNeeded()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopForeground(true)
    }

    override fun onBind(intent: Intent): IBinder? {
        return super.onBind(intent)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (settings.soundboxPaused) return

        val data = PaymentNotificationParser.fromSbn(sbn)
        val parsed = PaymentNotificationParser.parse(data, settings.enabledUpiPackages) ?: return

        // Dedup: never speak the same transaction twice within the TTL window.
        val key = "${data.packageName}|${amountFormat.format(parsed.amount)}|${parsed.senderName ?: ""}"
        if (!NotificationDedupCache.shouldProcess(key)) return

        val appName = parsed.appName ?: data.packageName
        val timestamp = System.currentTimeMillis()

        // Persist to the local ledger.
        scope.launch {
            val entity = PaymentEntity(
                amount = parsed.amount,
                appName = appName,
                packageName = data.packageName,
                senderName = parsed.senderName,
                rawNotificationText = parsed.rawText,
                timestamp = timestamp,
                isSimulated = false
            )
            ServiceLocator.repository.insert(entity)
        }

        // Announce via TTS (chime + focus + volume boost handled inside).
        val phrase = voice.buildPhrase(parsed)
        voice.language = Locale.forLanguageTag(settings.language)
        voice.announceMode = if (settings.announceModeShort) VoiceAnnouncerManager.AnnounceMode.SHORT
        else VoiceAnnouncerManager.AnnounceMode.DETAILED
        voice.speechRate = settings.speechRate
        voice.pitch = settings.pitch
        voice.volumeBoostEnabled = settings.volumeBoostEnabled
        voice.soundboxVolumePercent = settings.volumePercent
        voice.preAlertChime = settings.preAlertChime
        voice.speak(phrase)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        super.onNotificationRemoved(sbn)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        startForegroundServiceIfNeeded()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
    }

    override fun onBlockingStatusChanged(blocked: Boolean) {
        super.onBlockingStatusChanged(blocked)
    }

    private fun applySettingsToVoice() {
        voice.language = Locale.forLanguageTag(settings.language)
        voice.announceMode = if (settings.announceModeShort) VoiceAnnouncerManager.AnnounceMode.SHORT
        else VoiceAnnouncerManager.AnnounceMode.DETAILED
        voice.speechRate = settings.speechRate
        voice.pitch = settings.pitch
        voice.volumeBoostEnabled = settings.volumeBoostEnabled
        voice.soundboxVolumePercent = settings.volumePercent
        voice.preAlertChime = settings.preAlertChime
    }

    private fun startForegroundServiceIfNeeded() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "soundbox_foreground"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                getString(R.string.app_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps Soundbox voice announcements active in the background"
                enableLights = false
                enableVibration = false
            }
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        val notification = Notification.Builder(this, channelId)
            .setContentTitle(getString(R.string.home_soundbox_active))
            .setContentText("Tap to open Soundbox dashboard")
            .setSmallIcon(R.drawable.ic_soundbox_foreground)
            .setContentIntent(pending)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android 14+: specialUse foreground service type.
            startForeground(1, notification, Service.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notification)
        } else {
            startForeground(1, notification)
        }
    }

    companion object {
        /** Returns true if the notification listener is enabled for this package. */
        fun isListenerEnabled(context: Context): Boolean {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val enabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                manager.getEnabledListenerPackages()
            } else {
                // Fallback for pre-N: not reliably checkable; assume not enabled.
                emptySet<String>()
            }
            return enabled.contains(context.packageName)
        }

        fun openNotificationListenerSettings(context: Context) {
            val intent = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS").apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(intent)
        }
    }
}
