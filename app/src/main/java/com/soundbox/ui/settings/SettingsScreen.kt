package com.soundbox.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.soundbox.R
import com.soundbox.di.ServiceLocator
import com.soundbox.ui.viewmodel.SettingsViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navController: NavHostController) {
    val viewModel: SettingsViewModel = viewModel()
    val voice = ServiceLocator.voiceAnnouncer

    // Local UI state bound to the settings store for slider/toggle editing.
    var languageName by remember {
        mutableStateOf(
            viewModel.supportedLanguages.firstOrNull { it.tag == viewModel.language }?.name
                ?: viewModel.supportedLanguages.first().name
        )
    }
    var announceShort by remember { mutableStateOf(viewModel.announceModeShort) }
    var volumeBoost by remember { mutableStateOf(viewModel.volumeBoostEnabled) }
    var volumePercent by remember { mutableFloatStateOf(viewModel.volumePercent) }
    var speechRate by remember { mutableFloatStateOf(viewModel.speechRate) }
    var pitch by remember { mutableFloatStateOf(viewModel.pitch) }
    var preAlertChime by remember { mutableStateOf(viewModel.preAlertChime) }
    var keepAwake by remember { mutableStateOf(viewModel.keepScreenAwake) }
    var themeDark by remember { mutableStateOf(viewModel.themeDark) }

    var languageMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ---------- Header ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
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
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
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
            Text(
                text = stringResource(R.string.pref_announce_mode_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = announceShort,
                    onClick = {
                        announceShort = true
                        viewModel.announceModeShort = true
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(stringResource(R.string.mode_short))
                }
                SegmentedButton(
                    selected = !announceShort,
                    onClick = {
                        announceShort = false
                        viewModel.announceModeShort = false
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(stringResource(R.string.mode_detailed))
                }
            }
        }

        // ---------- Volume ----------
        SettingSection(title = stringResource(R.string.pref_volume)) {
            Text(
                text = stringResource(R.string.pref_volume_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = volumeBoost,
                    onCheckedChange = { volumeBoost = it; viewModel.volumeBoostEnabled = it }
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${(volumePercent * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(12.dp))
                Slider(
                    value = volumePercent,
                    onValueChange = { volumePercent = it; viewModel.volumePercent = it },
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ---------- Speech rate ----------
        SettingSection(title = stringResource(R.string.pref_speech_rate)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${(speechRate * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(12.dp))
                Slider(
                    value = speechRate,
                    onValueChange = { speechRate = it; viewModel.speechRate = it },
                    valueRange = 0.75f..1.5f,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ---------- Pitch ----------
        SettingSection(title = stringResource(R.string.pref_pitch)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${(pitch * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(12.dp))
                Slider(
                    value = pitch,
                    onValueChange = { pitch = it; viewModel.pitch = it },
                    valueRange = 0.5f..2.0f,
                    modifier = Modifier.weight(1f)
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
            Spacer(modifier = Modifier.height(8.dp))
            ToggleRow(
                label = stringResource(R.string.pref_keep_awake),
                description = stringResource(R.string.pref_keep_awake_desc) + " (applies on next launch)",
                checked = keepAwake,
                onCheckedChange = { keepAwake = it; viewModel.keepScreenAwake = it }
            )
            Spacer(modifier = Modifier.height(8.dp))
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
                onClick = { viewModel.previewVoice(viewModel.language) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Text(stringResource(R.string.btn_voice_preview))
            }
        }

        // ---------- Supported UPI apps ----------
        SettingSection(title = stringResource(R.string.pref_upi_apps)) {
            Text(
                text = stringResource(R.string.pref_upi_apps_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            viewModel.upiApps.forEach { app ->
                var enabled by remember(app.packageName) { mutableStateOf(viewModel.isUpiEnabled(app.packageName)) }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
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
                            uncheckedTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                        )
                    )
                }
                HorizontalDivider(modifier = Modifier.fillMaxWidth())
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
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
            )
        )
    }
}
