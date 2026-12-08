package com.soundbox.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.soundbox.di.ServiceLocator
import com.soundbox.prefs.SettingsStore
import com.soundbox.utils.PaymentNotificationParser
import com.soundbox.utils.VoiceAnnouncerManager
import java.util.Locale

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    val supportedLanguages: List<LanguageOption> = listOf(
        LanguageOption("English (India)", "en-IN"),
        LanguageOption("हिंदी (Hindi)", "hi-IN"),
        LanguageOption("Hinglish", "en-IN"), // shares EN TTS with localized phrases
        LanguageOption("తెలుగు (Telugu)", "te-IN"),
        LanguageOption("தமிழ் (Tamil)", "ta-IN"),
        LanguageOption("ಕನ್ನಡ (Kannada)", "kn-IN"),
        LanguageOption("मराठी (Marathi)", "mr-IN"),
        LanguageOption("বাংলা (Bengali)", "bn-IN"),
        LanguageOption("ગુજરાતી (Gujarati)", "gu-IN"),
        LanguageOption("ਪੰਜਾਬੀ (Punjabi)", "pa-IN")
    )

    val upiApps: List<UpiAppOption> = PaymentNotificationParser.DEFAULT_WHITELIST.map {
        UpiAppOption(it, PaymentNotificationParser.appNameFor(it), enabled = true)
    }

    var language: String
        get() = SettingsStore.language
        set(value) = SettingsStore.language = value

    var announceModeShort: Boolean
        get() = SettingsStore.announceModeShort
        set(value) = SettingsStore.announceModeShort = value

    var volumeBoostEnabled: Boolean
        get() = SettingsStore.volumeBoostEnabled
        set(value) = SettingsStore.volumeBoostEnabled = value

    var volumePercent: Float
        get() = SettingsStore.volumePercent
        set(value) = SettingsStore.volumePercent = value

    var speechRate: Float
        get() = SettingsStore.speechRate
        set(value) = SettingsStore.speechRate = value

    var pitch: Float
        get() = SettingsStore.pitch
        set(value) = SettingsStore.pitch = value

    var preAlertChime: Boolean
        get() = SettingsStore.preAlertChime
        set(value) = SettingsStore.preAlertChime = value

    var keepScreenAwake: Boolean
        get() = SettingsStore.keepScreenAwake
        set(value) = SettingsStore.keepScreenAwake = value

    var themeDark: Boolean
        get() = SettingsStore.themeDark
        set(value) = SettingsStore.themeDark = value

    fun isUpiEnabled(packageName: String): Boolean = SettingsStore.isPackageEnabled(packageName)

    fun setUpiEnabled(packageName: String, enabled: Boolean) {
        val current = SettingsStore.enabledUpiPackages.toMutableSet()
        if (enabled) current.add(packageName) else current.remove(packageName)
        SettingsStore.enabledUpiPackages = current
    }

    fun previewVoice(localeTag: String) {
        val voice = ServiceLocator.voiceAnnouncer
        val saved = voice.language
        voice.language = Locale.forLanguageTag(localeTag)
        val phrase = when (localeTag) {
            "hi-IN" -> "यह एक आवाज पूर्वावलोकन है। साउंडबॉक्स सही ढंग से काम कर रहा है।"
            "te-IN" -> "ਇਹ ਇੱਕ ਅਵਾਜ਼ ਪਰਖ ਹੈ। ਸਾਉਂਡਬਾਕਸ ਸਹੀ ਤਰ੍ਹਾਂ ਕੰਮ ਕਰ ਰਿਹਾ ਹੈ।"
            "ta-IN" -> "இது ஒரு ஒலி மு� wcześniej." // fallback; TTS will attempt
            else -> "This is a voice preview. Soundbox is working correctly."
        }
        voice.speak(phrase)
        voice.language = saved
    }

    data class LanguageOption(val name: String, val tag: String)
    data class UpiAppOption(val packageName: String, val name: String, var enabled: Boolean)
}
