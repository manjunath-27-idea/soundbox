package com.soundbox.di

import android.content.Context
import com.soundbox.data.local.PaymentRepository
import com.soundbox.data.local.SoundboxDatabase
import com.soundbox.utils.VoiceAnnouncerManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Lightweight service locator. Keeps the graph explicit without annotation processing,
 * so the project compiles with plain kotlin-kapt (Room) only.
 */
object ServiceLocator {
    private lateinit var application: Context
    @Volatile private var _repository: PaymentRepository? = null
    @Volatile private var _voiceAnnouncer: VoiceAnnouncerManager? = null

    fun init(context: Context) {
        application = context.applicationContext
    }

    val database: SoundboxDatabase
        get() = SoundboxDatabase.getDatabase(application)

    val repository: PaymentRepository
        get() = _repository ?: synchronized(this) {
            _repository ?: PaymentRepository(database.paymentDao()).also { _repository = it }
        }

    val voiceAnnouncer: VoiceAnnouncerManager
        get() = _voiceAnnouncer ?: synchronized(this) {
            _voiceAnnouncer ?: VoiceAnnouncerManager(application).also { _voiceAnnouncer = it }
        }

    val bgDispatcher: CoroutineDispatcher = Dispatchers.IO
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun shutdown() {
        _voiceAnnouncer?.shutdown()
        _voiceAnnouncer = null
    }
}
