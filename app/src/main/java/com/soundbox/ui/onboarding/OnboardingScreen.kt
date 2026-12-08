package com.soundbox.ui.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import com.soundbox.prefs.SettingsStore
import com.soundbox.R
import com.soundbox.di.ServiceLocator
import com.soundbox.ui.Navigation.Screen
import com.soundbox.ui.theme.*
import com.soundbox.ui.viewmodel.OnboardingViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun OnboardingScreen(navController: androidx.navigation.NavHostController) {
    val viewModel: OnboardingViewModel = viewModel()
    val context = LocalContext.current
    val scope: CoroutineScope = rememberCoroutineScope()

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        // Re-evaluate on next composition via the live getters in the view model.
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.h2,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(R.string.onboarding_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn {
            items(
                listOf(
                    PermissionItem(
                        title = stringResource(R.string.perm_notification_access),
                        description = stringResource(R.string.perm_notification_access_desc),
                        granted = viewModel.notificationAccessGranted,
                        actionLabel = stringResource(R.string.btn_grant_notification_access),
                        onAction = {
                            viewModel.openNotificationListenerSettings()
                        }
                    ),
                    PermissionItem(
                        title = stringResource(R.string.perm_battery),
                        description = stringResource(R.string.perm_battery_desc),
                        granted = viewModel.batteryExemptionGranted,
                        actionLabel = stringResource(R.string.btn_request_battery_exemption),
                        onAction = { viewModel.requestBatteryExemption(context) }
                    ),
                    PermissionItem(
                        title = stringResource(R.string.perm_post_notifications),
                        description = stringResource(R.string.perm_post_notifications_desc),
                        granted = viewModel.postNotificationsGranted,
                        actionLabel = stringResource(R.string.btn_request_post_notifications),
                        onAction = {
                            requestPermissionLauncher.launch(
                                android.Manifest.permission.POST_NOTIFICATIONS
                            )
                        }
                    ),
                    PermissionItem(
                        title = stringResource(R.string.perm_autostart),
                        description = stringResource(R.string.perm_autostart_desc),
                        granted = true, // cannot be programmatically verified; shown as a guide
                        actionLabel = stringResource(R.string.btn_show_autostart_guide),
                        onAction = { showAutostartDialog(scope) }
                    )
                )
            ) { item ->
                PermissionCard(item)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        FilledButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { navController.navigate(Screen.Home.route) },
            colors = ButtonDefaults.filledButtonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text(stringResource(R.string.btn_continue_to_app))
        }
    }
}

private fun showAutostartDialog(scope: androidx.compose.runtime.CoroutineScope) {
    scope.launch {
        val result = confirmDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.perm_autostart)) },
            text = {
                Text(
                    "Some brands (Vivo, iQOO, Xiaomi, Realme, Samsung) aggressively kill " +
                        "background apps. Go to Settings → Battery → App battery settings → " +
                        "Soundbox → set to 'Unrestricted' / 'No restrictions'. Also enable " +
                        "auto-start for Soundbox in the security/permission manager."
                )
            },
            confirmButton = { Text(stringResource(R.string.ok)) },
            dismissButton = { Text(stringResource(R.string.cancel)) }
        )
    }
}

@Composable
private fun PermissionCard(item: PermissionItem) {
    val granted = item.granted
    val cardColor = if (granted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Badge(
                badgeContent = { Text(if (granted) "Granted" else "Action Needed") },
                colors = BadgeDefaults.badgeColors(
                    containerColor = if (granted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White
                )
            )
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = item.onAction,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (granted) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(item.actionLabel)
            }
        }
    }
}

private data class PermissionItem(
    val title: String,
    val description: String,
    val granted: Boolean,
    val actionLabel: String,
    val onAction: () -> Unit
)
