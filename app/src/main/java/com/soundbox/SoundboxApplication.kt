package com.soundbox

import android.app.Application
import com.soundbox.di.ServiceLocator
import com.soundbox.prefs.SettingsStore

class SoundboxApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SettingsStore.init(this)
        ServiceLocator.init(this)
    }
}
