package com.soundbox.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.soundbox.data.local.PaymentEntity
import com.soundbox.data.local.PaymentRepository
import com.soundbox.di.ServiceLocator
import com.soundbox.prefs.SettingsStore
import com.soundbox.utils.ParsedPayment
import com.soundbox.utils.VoiceAnnouncerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val repo: PaymentRepository = ServiceLocator.repository

    private val now = System.currentTimeMillis()
    private val todayStart = startOfDay(now)
    private val todayEnd = todayStart + DateUtils.DAY_MS - 1
    private val weekStart = now - TimeUnit.DAYS.toMillis(7)
    private val monthStart = now - TimeUnit.DAYS.toMillis(30)

    val todayTotal: StateFlow<Double> =
        repo.totalAmountInRange(todayStart, todayEnd)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val todayCount: StateFlow<Int> =
        repo.countInRange(todayStart, todayEnd)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val weekTotal: StateFlow<Double> =
        repo.totalAmountInRange(weekStart, Long.MAX_VALUE)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val monthTotal: StateFlow<Double> =
        repo.totalAmountInRange(monthStart, Long.MAX_VALUE)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val recentPayments: StateFlow<List<PaymentEntity>> =
        repo.paymentsInRange(0L, Long.MAX_VALUE)
            .map { list -> list.take(20) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _paused = MutableStateFlow(SettingsStore.soundboxPaused)
    val soundboxPaused: StateFlow<Boolean> = _paused

    fun toggleSoundbox() {
        val newValue = !SettingsStore.soundboxPaused
        SettingsStore.soundboxPaused = newValue
        _paused.value = newValue
    }

    fun simulateTestPayment() {
        val entity = PaymentEntity(
            amount = 100.0,
            appName = "PhonePe",
            packageName = "com.phonepe.app",
            senderName = "Test Customer",
            rawNotificationText = "You have received ₹100.00 from Test Customer via PhonePe",
            timestamp = System.currentTimeMillis(),
            isSimulated = true
        )
        viewModelScope.launch {
            repo.insert(entity)
        }
        val voice = ServiceLocator.voiceAnnouncer
        voice.language = Locale.forLanguageTag(SettingsStore.language)
        voice.announceMode = if (SettingsStore.announceModeShort) VoiceAnnouncerManager.AnnounceMode.SHORT
        else VoiceAnnouncerManager.AnnounceMode.DETAILED
        voice.speechRate = SettingsStore.speechRate
        voice.pitch = SettingsStore.pitch
        voice.volumeBoostEnabled = SettingsStore.volumeBoostEnabled
        voice.soundboxVolumePercent = SettingsStore.volumePercent
        voice.preAlertChime = SettingsStore.preAlertChime
        voice.speak("Test alert. Received Rupees 100 from Test Customer via PhonePe")
    }

    fun replayLast() {
        viewModelScope.launch {
            val list = repo.paymentsInRange(0L, Long.MAX_VALUE).first()
            val last = list.firstOrNull() ?: return@launch
            val voice = ServiceLocator.voiceAnnouncer
            voice.language = Locale.forLanguageTag(SettingsStore.language)
            voice.announceMode = if (SettingsStore.announceModeShort) VoiceAnnouncerManager.AnnounceMode.SHORT
            else VoiceAnnouncerManager.AnnounceMode.DETAILED
            val parsed = ParsedPayment(
                amount = last.amount,
                senderName = last.senderName,
                rawText = last.rawNotificationText,
                appName = last.appName
            )
            voice.speak(voice.buildPhrase(parsed))
        }
    }

    private object DateUtils {
        const val DAY_MS = 24L * 60 * 60 * 1000
    }

    private fun startOfDay(millis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
