package com.soundbox.ui

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.soundbox.di.ServiceLocator
import com.soundbox.prefs.SettingsStore
import com.soundbox.ui.theme.SoundboxTheme
import com.soundbox.ui.theme.soundboxBackgroundColor

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SettingsStore.init(this)
        ServiceLocator.init(this)

        // Keep screen awake if Counter Mode is enabled.
        if (SettingsStore.keepScreenAwake) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        setContent {
            SoundboxTheme(darkTheme = SettingsStore.themeDark) {
                Surface(
                    color = soundboxBackgroundColor(),
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding()
                ) {
                    SoundboxNavHost()
                }
            }
        }
    }
}
