package com.soundbox.prefs

import android.content.Context
import android.content.SharedPreferences
import com.soundbox.utils.PaymentNotificationParser
import com.soundbox.utils.VoiceAnnouncerManager

object SettingsStore {
    private const val PREFS = "soundbox_prefs"

    private const val KEY_LANGUAGE = "language"
    private const val KEY_ANNOUNCE_MODE = "announce_mode"
    private const val KEY_VOLUME_BOOST = "volume_boost_enabled"
    private const val KEY_VOLUME_PERCENT = "volume_percent"
    private const val KEY_SPEECH_RATE = "speech_rate"
    private const val KEY_PITCH = "pitch"
    private const val KEY_PRE_ALERT_CHIME = "pre_alert_chime"
    private const val KEY_KEEP_AWAKE = "keep_awake"
    private const val KEY_SOUNDBOX_PAUSED = "soundbox_paused"
    private const val KEY_ENABLED_UPI_PACKAGES = "enabled_upi_packages"
    private const val KEY_THEME_DARK = "theme_dark"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    // ---------- Language ----------
    var language: String
        get() = prefs.getString(KEY_LANGUAGE, "en-IN")!!
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    var announceModeShort: Boolean
        get() = prefs.getString(KEY_ANNOUNCE_MODE, "SHORT") == "SHORT"
        set(value) = prefs.edit().putString(KEY_ANNOUNCE_MODE, if (value) "SHORT" else "DETAILED").apply()

    var volumeBoostEnabled: Boolean
        get() = prefs.getBoolean(KEY_VOLUME_BOOST, true)
        set(value) = prefs.edit().putBoolean(KEY_VOLUME_BOOST, value).apply()

    var volumePercent: Float
        get() = prefs.getFloat(KEY_VOLUME_PERCENT, 0.85f)
        set(value) = prefs.edit().putFloat(KEY_VOLUME_PERCENT, value).apply()

    var speechRate: Float
        get() = prefs.getFloat(KEY_SPEECH_RATE, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_SPEECH_RATE, value.coerceIn(0.75f, 1.5f)).apply()

    var pitch: Float
        get() = prefs.getFloat(KEY_PITCH, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_PITCH, value).apply()

    var preAlertChime: Boolean
        get() = prefs.getBoolean(KEY_PRE_ALERT_CHIME, true)
        set(value) = prefs.edit().putBoolean(KEY_PRE_ALERT_CHIME, value).apply()

    var keepScreenAwake: Boolean
        get() = prefs.getBoolean(KEY_KEEP_AWAKE, false)
        set(value) = prefs.edit().putBoolean(KEY_KEEP_AWAKE, value).apply()

    var soundboxPaused: Boolean
        get() = prefs.getBoolean(KEY_SOUNDBOX_PAUSED, false)
        set(value) = prefs.edit().putBoolean(KEY_SOUNDBOX_PAUSED, value).apply()

    var themeDark: Boolean
        get() = prefs.getBoolean(KEY_THEME_DARK, true)
        set(value) = prefs.edit().putBoolean(KEY_THEME_DARK, value).apply()

    var enabledUpiPackages: Set<String>
        get() = prefs.getStringSet(KEY_ENABLED_UPI_PACKAGES,
            PaymentNotificationParser.DEFAULT_WHITELIST.toMutableSet())?.toSet()
            ?: PaymentNotificationParser.DEFAULT_WHITELIST.toSet()
        set(value) = prefs.edit().putStringSet(KEY_ENABLED_UPI_PACKAGES, value.toMutableSet()).apply()

    fun isPackageEnabled(packageName: String): Boolean = enabledUpiPackages.contains(packageName)
}
