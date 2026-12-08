package com.soundbox.di

import android.content.Context
import com.soundbox.data.local.PaymentRepository
import com.soundbox.data.local.SoundboxDatabase
import com.soundbox.utils.VoiceAnnouncerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.newSingleThreadContext

/**
 * Lightweight service locator. Keeps the graph explicit without annotation processing,
 * so the project compiles with plain kotlin-kapt (Room) only.
 */
object ServiceLocator {
    private lateinit var application: Context

    fun init(context: Context) {
        application = context.applicationContext
    }

    val database: SoundboxDatabase
        get() = SoundboxDatabase.getDatabase(application)

    val repository: PaymentRepository
        get() = PaymentRepository(database.paymentDao())

    val voiceAnnouncer: VoiceAnnouncerManager
        get() = VoiceAnnouncerManager(application)

    val bgDispatcher = newSingleThreadContext("soundbox-db")
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun shutdown() {
        bgDispatcher.close()
    }
}
