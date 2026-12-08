package com.soundbox.ui.onboarding

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.soundbox.R
import com.soundbox.ui.Screen
import com.soundbox.ui.viewmodel.OnboardingViewModel

@Composable
fun OnboardingScreen(navController: NavHostController) {
    val viewModel: OnboardingViewModel = viewModel()
    val context = LocalContext.current

    var refreshTick by remember { mutableIntStateOf(0) }
    var showAutostartDialog by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshTick++
    }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshTick++
    }

    // Read tick so permission states re-evaluate on resume / permission result.
    val notificationGranted = remember(refreshTick) { viewModel.notificationAccessGranted }
    val batteryGranted = remember(refreshTick) { viewModel.batteryExemptionGranted }
    val postNotifGranted = remember(refreshTick) { viewModel.postNotificationsGranted }

    if (showAutostartDialog) {
        AlertDialog(
            onDismissRequest = { showAutostartDialog = false },
            title = { Text(stringResource(R.string.perm_autostart)) },
            text = {
                Text(
                    "Some brands (Vivo, iQOO, Xiaomi, Realme, Samsung) aggressively kill " +
                        "background apps. Go to Settings → Battery → App battery settings → " +
                        "Soundbox → set to 'Unrestricted' / 'No restrictions'. Also enable " +
                        "auto-start for Soundbox in the security/permission manager."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAutostartDialog = false }) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(R.string.onboarding_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(4.dp))

        val permissionItems = listOf(
            PermissionItem(
                title = stringResource(R.string.perm_notification_access),
                description = stringResource(R.string.perm_notification_access_desc),
                granted = notificationGranted,
                actionLabel = stringResource(R.string.btn_grant_notification_access),
                onAction = { viewModel.openNotificationListenerSettings() }
            ),
            PermissionItem(
                title = stringResource(R.string.perm_battery),
                description = stringResource(R.string.perm_battery_desc),
                granted = batteryGranted,
                actionLabel = stringResource(R.string.btn_request_battery_exemption),
                onAction = { viewModel.requestBatteryExemption(context) }
            ),
            PermissionItem(
                title = stringResource(R.string.perm_post_notifications),
                description = stringResource(R.string.perm_post_notifications_desc),
                granted = postNotifGranted,
                actionLabel = stringResource(R.string.btn_request_post_notifications),
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        requestPermissionLauncher.launch(
                            android.Manifest.permission.POST_NOTIFICATIONS
                        )
                    }
                }
            ),
            PermissionItem(
                title = stringResource(R.string.perm_autostart),
                description = stringResource(R.string.perm_autostart_desc),
                granted = true, // cannot be programmatically verified; shown as a guide
                actionLabel = stringResource(R.string.btn_show_autostart_guide),
                onAction = { showAutostartDialog = true }
            )
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(permissionItems) { item ->
                PermissionCard(item)
            }
        }

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = { navController.navigate(Screen.Home.route) },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text(stringResource(R.string.btn_continue_to_app))
        }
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
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Badge(
                    containerColor = if (granted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White
                ) {
                    Text(
                        text = if (granted) stringResource(R.string.status_granted)
                        else stringResource(R.string.status_action_needed),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
