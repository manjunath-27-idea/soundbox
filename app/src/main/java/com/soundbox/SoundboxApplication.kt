package com.soundbox

import android.app.Application
import com.soundbox.di.ServiceLocator

class SoundboxApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
    }
}
