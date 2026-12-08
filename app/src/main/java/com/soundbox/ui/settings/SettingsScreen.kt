package com.soundbox.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soundbox.R
import com.soundbox.di.ServiceLocator
import com.soundbox.prefs.SettingsStore
import com.soundbox.ui.Navigation.Screen
import com.soundbox.ui.theme.*
import com.soundbox.ui.viewmodel.SettingsViewModel
import com.soundbox.utils.VoiceAnnouncerManager
import java.util.Locale

@Composable
fun SettingsScreen(navController: androidx.navigation.NavHostController) {
    val viewModel: SettingsViewModel = viewModel()
    val voice = ServiceLocator.voiceAnnouncer

    // Local UI state bound to the settings store for slider/toggle editing.
    var languageName by remember { mutableStateOf(viewModel.supportedLanguages.first { it.tag == viewModel.language }.name) }
    var announceShort by remember { mutableStateOf(viewModel.announceModeShort) }
    var volumeBoost by remember { mutableStateOf(viewModel.volumeBoostEnabled) }
    var volumePercent by remember { mutableStateOf(viewModel.volumePercent) }
    var speechRate by remember { mutableStateOf(viewModel.speechRate) }
    var pitch by remember { mutableStateOf(viewModel.pitch) }
    var preAlertChime by remember { mutableStateOf(viewModel.preAlertChime) }
    var keepAwake by remember { mutableStateOf(viewModel.keepScreenAwake) }
    var themeDark by remember { mutableStateOf(viewModel.themeDark) }

    var languageMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ---------- Header ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.weight(1f))
        }

        // ---------- Language ----------
        SettingSection(title = stringResource(R.string.pref_language)) {
            ExposedDropdownMenuBox(
                expanded = languageMenuOpen,
                onExpandedChange = { languageMenuOpen = it }
            ) {
                TextField(
                    value = languageName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.pref_language)) },
                    trailingIcon = {
                        IconButton(onClick = { languageMenuOpen = true }) {
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = languageMenuOpen,
                    onDismissRequest = { languageMenuOpen = false }
                ) {
                    viewModel.supportedLanguages.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.name) },
                            onClick = {
                                languageName = option.name
                                viewModel.language = option.tag
                                languageMenuOpen = false
                                // Apply voice language immediately for preview.
                                voice.language = Locale.forLanguageTag(option.tag)
                            }
                        )
                    }
                }
            }
        }

        // ---------- Announcement mode ----------
        SettingSection(title = stringResource(R.string.pref_announce_mode)) {
            Text(stringResource(R.string.pref_announce_mode_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            SegmentedButton(
                selectedIndex = if (announceShort) 0 else 1,
                onValueChange = { announceShort = it; viewModel.announceModeShort = it == 0 }
            ) {
                SegmentedButtonItem(value = 0) {
                    Text(stringResource(R.string.mode_short))
                }
                SegmentedButtonItem(value = 1) {
                    Text(stringResource(R.string.mode_detailed))
                }
            }
        }

        // ---------- Volume ----------
        SettingSection(title = stringResource(R.string.pref_volume)) {
            Text(stringResource(R.string.pref_volume_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = volumeBoost,
                    onCheckedChange = { volumeBoost = it; viewModel.volumeBoostEnabled = it }
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("${(viewModel.volumePercent * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.weight(1f))
                Slider(
                    value = volumePercent,
                    onValueChange = { volumePercent = it; viewModel.volumePercent = it },
                    valueRange = 0f..1f
                )
            }
        }

        // ---------- Speech rate ----------
        SettingSection(title = stringResource(R.string.pref_speech_rate)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${(viewModel.speechRate * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.weight(1f))
                Slider(
                    value = speechRate,
                    onValueChange = { speechRate = it; viewModel.speechRate = it },
                    valueRange = 0.75f..1.5f
                )
            }
        }

        // ---------- Pitch ----------
        SettingSection(title = stringResource(R.string.pref_pitch)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${(viewModel.pitch * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.weight(1f))
                Slider(
                    value = pitch,
                    onValueChange = { pitch = it; viewModel.pitch = it },
                    valueRange = 0.5f..2.0f
                )
            }
        }

        // ---------- Toggles ----------
        SettingSection(title = "Audio & behaviour") {
            ToggleRow(
                label = stringResource(R.string.pref_chime),
                description = stringResource(R.string.pref_chime_desc),
                checked = preAlertChime,
                onCheckedChange = { preAlertChime = it; viewModel.preAlertChime = it }
            )
            ToggleRow(
                label = stringResource(R.string.pref_keep_awake),
                description = stringResource(R.string.pref_keep_awake_desc) + " (applies on next launch)",
                checked = keepAwake,
                onCheckedChange = { keepAwake = it; viewModel.keepScreenAwake = it }
            )
            ToggleRow(
                label = if (themeDark) stringResource(R.string.theme_dark) else stringResource(R.string.theme_light),
                description = "Applies on next launch",
                checked = themeDark,
                onCheckedChange = { themeDark = it; viewModel.themeDark = it }
            )
        }

        // ---------- Voice preview ----------
        SectionRow {
            Button(
                onClick = { voice.preview(Locale.forLanguageTag(viewModel.language)) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(stringResource(R.string.btn_voice_preview))
            }
        }

        // ---------- Supported UPI apps ----------
        SettingSection(title = stringResource(R.string.pref_upi_apps)) {
            Text(stringResource(R.string.pref_upi_apps_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            viewModel.upiApps.forEach { app ->
                var enabled by remember(app.packageName) { mutableStateOf(viewModel.isUpiEnabled(app.packageName)) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Switch(
                        checked = enabled,
                        onCheckedChange = {
                            enabled = it
                            viewModel.setUpiEnabled(app.packageName, it)
                        },
                        colors = SwitchDefaults.colors(
                            uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                        )
                    )
                }
                Divider(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun SettingSection(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun SectionRow(content: @Composable () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        content()
    }
}

@Composable
private fun ToggleRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface)
            Text(text = description, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            )
        )
    }
}
