package com.soundbox.utils

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Multilingual TTS voice announcer with sequential queuing, pre-alert chime,
 * audio-focus, auto volume boost and partial wake-lock.
 *
 * Announcements are queued sequentially so rapid back-to-back
 * customer payments never overlap or cut each other off.
 */
class VoiceAnnouncerManager(context: Context) {

    enum class AnnounceMode { SHORT, DETAILED }

    private data class QueuedUtterance(val text: String, val locale: Locale?)

    /** Current user-configurable speech settings. */
    var language: Locale = Locale.forLanguageTag("en-IN")
    var announceMode: AnnounceMode = AnnounceMode.SHORT
    var volumeBoostEnabled: Boolean = true
    var soundboxVolumePercent: Float = 0.85f // 0.0 – 1.0
    var speechRate: Float = 1.0f // 0.75 – 1.5
    var pitch: Float = 1.0f
    var preAlertChime: Boolean = true
    var keepScreenAwake: Boolean = false

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager

    @Volatile private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false

    private val announcementChannel = LinkedBlockingQueue<QueuedUtterance>()
    private val queueLock = Any()
    private var processingQueue = false

    private var wakeLock: PowerManager.WakeLock? = null
    private var originalMusicVolume = -1
    private var boostInProgress = false
    @Volatile private var currentUtteranceId: String? = null

    private val ttsInitLatch = CountDownLatch(1)

    init {
        val ttsInstance = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            ttsInitLatch.countDown()
        }
        tts = ttsInstance
        ttsInstance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                onUtteranceFinished(utteranceId)
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onUtteranceFinished(utteranceId)
            }
        })
    }

    /** Queue an announcement to be spoken sequentially. */
    fun speak(text: String, overrideLocale: Locale? = null) {
        synchronized(queueLock) {
            announcementChannel.offer(QueuedUtterance(text, overrideLocale))
            if (!processingQueue) {
                processingQueue = true
                thread(isDaemon = true, name = "soundbox-tts-queue") {
                    processQueue()
                }
            }
        }
    }

    private fun processQueue() {
        try {
            ttsInitLatch.await(2, TimeUnit.SECONDS)
            if (!ttsReady) {
                announcementChannel.clear()
                return
            }
            while (true) {
                val item = announcementChannel.poll(2, TimeUnit.SECONDS) ?: break
                speakNow(item.text, item.locale ?: language)
            }
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            synchronized(queueLock) {
                processingQueue = false
            }
        }
    }

    private fun speakNow(text: String, locale: Locale) {
        // 1. Pre-alert chime
        if (preAlertChime) playChime()

        // 2. Audio focus
        requestAudioFocus()

        // 3. Auto volume boost
        if (volumeBoostEnabled) boostVolume()

        // 4. Wake lock so locked screens don't throttle TTS
        acquireWakeLock()

        // 5. Speak
        val utteranceId = UUID.randomUUID().toString()
        currentUtteranceId = utteranceId
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        applySpeechSettings(locale)
        tts?.speak(text, TextToSpeech.QUEUE_ADD, params, utteranceId)
        // UtteranceProgressListener.onDone/onError restores volume/wake-lock/focus.
    }

    private fun onUtteranceFinished(utteranceId: String?) {
        synchronized(queueLock) {
            if (currentUtteranceId != null && currentUtteranceId == utteranceId) {
                currentUtteranceId = null
                restoreState()
            }
        }
    }

    private fun playChime() {
        var tone: ToneGenerator? = null
        try {
            // Crisp synthesized notification bell via ToneGenerator.
            tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            tone.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 180)
            Thread.sleep(190)
        } catch (_: Exception) {
            // Chime is non-critical; continue to TTS.
        } finally {
            try {
                tone?.release()
            } catch (_: Exception) {
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun requestAudioFocus() {
        val changeListener = AudioManager.OnAudioFocusChangeListener { _ ->
            // Ducking handled by the system; no UI reaction needed.
        }
        audioManager.requestAudioFocus(
            changeListener,
            AudioManager.STREAM_MUSIC,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
        )
    }

    @Suppress("DEPRECATION")
    private fun abandonAudioFocus() {
        audioManager.abandonAudioFocus(null)
    }

    private fun boostVolume() {
        try {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat()
            val target = (max * soundboxVolumePercent).coerceIn(0f, max).toInt()
            originalMusicVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            boostInProgress = true
        } catch (_: SecurityException) {
            // Do Not Disturb or OEM policy prevented volume change; continue speaking.
        }
    }

    private fun restoreVolume() {
        if (originalMusicVolume >= 0) {
            try {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, originalMusicVolume, 0)
            } catch (_: SecurityException) {
            }
            originalMusicVolume = -1
        }
        boostInProgress = false
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
            wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Soundbox:TTS")
            wakeLock?.acquire(5000L) // auto-release after 5s as a safety net
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    private fun restoreState() {
        releaseWakeLock()
        restoreVolume()
        abandonAudioFocus()
    }

    private fun applySpeechSettings(locale: Locale) {
        tts?.let {
            it.setLanguage(locale)
            it.setSpeechRate(speechRate.coerceIn(0.75f, 1.5f))
            it.setPitch(pitch)
        }
    }

    /**
     * Build a localized announcement phrase for a parsed payment.
     */
    fun buildPhrase(parsed: ParsedPayment): String {
        val amountText = formatAmount(parsed.amount)
        val sender = parsed.senderName ?: ""
        val app = parsed.appName ?: ""

        return when (language.toLanguageTag()) {
            "hi-IN" -> when (announceMode) {
                AnnounceMode.SHORT -> "$amountText रुपये प्राप्त हुए"
                AnnounceMode.DETAILED -> if (sender.isNotBlank() && app.isNotBlank()) {
                    "$amountText रुपये $sender से $app के जरिए प्राप्त हुए"
                } else if (sender.isNotBlank()) {
                    "$amountText रुपये $sender से प्राप्त हुए"
                } else {
                    "$amountText रुपये प्राप्त हुए"
                }
            }
            "te-IN" -> when (announceMode) {
                AnnounceMode.SHORT -> "$amountText రూపాయలు వచ్చాయి"
                AnnounceMode.DETAILED -> if (sender.isNotBlank() && app.isNotBlank()) {
                    "$amountText రూపాయలు $sender నుండి $app ద్వారా వచ్చాయి"
                } else if (sender.isNotBlank()) {
                    "$amountText రూపాయలు $sender నుండి వచ్చాయి"
                } else {
                    "$amountText రూపాయలు వచ్చాయి"
                }
            }
            "ta-IN" -> when (announceMode) {
                AnnounceMode.SHORT -> "$amountText ரூபாய் வந்தது"
                AnnounceMode.DETAILED -> if (sender.isNotBlank() && app.isNotBlank()) {
                    "$amountText ரூபாய் $sender இடமிருந்து $app மூலம் வந்தது"
                } else if (sender.isNotBlank()) {
                    "$amountText ரூபாய் $sender இடமிருந்து வந்தது"
                } else {
                    "$amountText ரூபாய் வந்தது"
                }
            }
            "kn-IN" -> when (announceMode) {
                AnnounceMode.SHORT -> "$amountText ರೂಪಾಯಿ ಬಂದಿತು"
                AnnounceMode.DETAILED -> if (sender.isNotBlank() && app.isNotBlank()) {
                    "$amountText ರೂಪಾಯಿ $sender ನಿಂದ $app ಮೂಲಕ ಬಂದಿತು"
                } else if (sender.isNotBlank()) {
                    "$amountText ರೂಪಾಯಿ $sender ನಿಂದ ಬಂದಿತು"
                } else {
                    "$amountText ರೂಪಾಯಿ ಬಂದಿತು"
                }
            }
            "mr-IN" -> when (announceMode) {
                AnnounceMode.SHORT -> "$amountText रुपये मिळाले"
                AnnounceMode.DETAILED -> if (sender.isNotBlank() && app.isNotBlank()) {
                    "$amountText रुपये $sender कडून $app मधून मिळाले"
                } else if (sender.isNotBlank()) {
                    "$amountText रुपये $sender कडून मिळाले"
                } else {
                    "$amountText रुपये मिळाले"
                }
            }
            "bn-IN" -> when (announceMode) {
                AnnounceMode.SHORT -> "$amountText টাকা পেয়েছি"
                AnnounceMode.DETAILED -> if (sender.isNotBlank() && app.isNotBlank()) {
                    "$amountText টাকা $sender থেকে $app এর মাধ্যমে পেয়েছি"
                } else if (sender.isNotBlank()) {
                    "$amountText টাকা $sender থেকে পেয়েছি"
                } else {
                    "$amountText টাকা পেয়েছি"
                }
            }
            "gu-IN" -> when (announceMode) {
                AnnounceMode.SHORT -> "$amountText રૂપિયા મળ્યા"
                AnnounceMode.DETAILED -> if (sender.isNotBlank() && app.isNotBlank()) {
                    "$amountText રૂપિયા $sender દ્વારા $app દ્વારા મળ્યા"
                } else if (sender.isNotBlank()) {
                    "$amountText રૂપિયા $sender થી મળ્યા"
                } else {
                    "$amountText રૂપિયા મળ્યા"
                }
            }
            "pa-IN" -> when (announceMode) {
                AnnounceMode.SHORT -> "$amountText ਰੁਪਏ ਪ੍ਰਾਪਤ ਹੋਏ"
                AnnounceMode.DETAILED -> if (sender.isNotBlank() && app.isNotBlank()) {
                    "$amountText ਰੁਪਏ $sender ਤੋਂ $app ਰਾਹੀਂ ਪ੍ਰਾਪਤ ਹੋਏ"
                } else if (sender.isNotBlank()) {
                    "$amountText ਰੁਪਏ $sender ਤੋਂ ਪ੍ਰਾਪਤ ਹੋਏ"
                } else {
                    "$amountText ਰੁਪਏ ਪ੍ਰਾਪਤ ਹੋਏ"
                }
            }
            else -> when (announceMode) {
                // English / Hinglish fallback
                AnnounceMode.SHORT -> "Received Rupees $amountText"
                AnnounceMode.DETAILED -> if (sender.isNotBlank() && app.isNotBlank()) {
                    "Received Rupees $amountText from $sender via $app"
                } else if (sender.isNotBlank()) {
                    "Received Rupees $amountText from $sender"
                } else {
                    "Received Rupees $amountText"
                }
            }
        }
    }

    private fun formatAmount(amount: Double): String {
        val formatted = "%.2f".format(Locale.US, amount)
        // Strip trailing ".00" for whole numbers in short mode to sound natural
        return if (announceMode == AnnounceMode.SHORT && formatted.endsWith(".00")) {
            formatted.removeSuffix(".00")
        } else {
            formatted
        }
    }

    /** Speak a preview phrase (used by settings for instant voice preview). */
    fun preview(locale: Locale) {
        val phrase = when (locale.toLanguageTag()) {
            "hi-IN" -> "यह एक आवाज पूर्वावलोकन है। साउंडबॉक्स सही ढंग से काम कर रहा है।"
            "ta-IN" -> "இது ஒரு குரல் முன்னோட்டம். சவுண்ட்பாக்ஸ் சரியாக வேலை செய்கிறது."
            "te-IN" -> "ఇది ఒక వాయిస్ ప్రివ్యూ. సౌండ్‌బాక్స్ సరిగ్గా పనిచేస్తోంది."
            else -> "This is a voice preview. Soundbox is working correctly."
        }
        speak(phrase, overrideLocale = locale)
    }

    fun isReady(): Boolean = ttsReady

    fun shutdown() {
        announcementChannel.clear()
        tts?.stop()
        tts?.shutdown()
        tts = null
        ttsReady = false
        restoreState()
    }
}
