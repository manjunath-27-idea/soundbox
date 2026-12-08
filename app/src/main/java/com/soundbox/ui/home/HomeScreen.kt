package com.soundbox.ui.home

import androidx.lifecycle.collectAsStateWithLifecycle
import androidx.compose.animation.Animatable
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.infiniteRepeatable
import androidx.compose.animation.tween
import androidx.compose.animation.RepeatMode
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soundbox.R
import com.soundbox.data.local.PaymentEntity
import com.soundbox.di.ServiceLocator
import com.soundbox.prefs.SettingsStore
import com.soundbox.ui.Navigation.Screen
import com.soundbox.ui.theme.*
import com.soundbox.ui.viewmodel.HomeViewModel
import com.soundbox.utils.ParsedPayment
import com.soundbox.utils.VoiceAnnouncerManager
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(navController: androidx.navigation.NavHostController) {
    val viewModel: HomeViewModel = viewModel()
    val context = LocalContext.current
    val voice = ServiceLocator.voiceAnnouncer

    val isPaused by viewModel.soundboxPaused.collectAsStateWithLifecycle()
    val todayTotal by viewModel.todayTotal.collectAsStateWithLifecycle()
    val todayCount by viewModel.todayCount.collectAsStateWithLifecycle()
    val weekTotal by viewModel.weekTotal.collectAsStateWithLifecycle()
    val monthTotal by viewModel.monthTotal.collectAsStateWithLifecycle()
    val recentPayments by viewModel.recentPayments.collectAsStateWithLifecycle()

    // Animated pulse indicator for the soundbox status.
    val pulse by animateFloatAsState(
        targetValue = if (isPaused) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.REVERSE
        )
    )

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // ---------- Top bar ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { navController.navigate(Screen.Settings.route) }) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ---------- Master soundbox status card ----------
        SoundboxStatusCard(
            active = !isPaused,
            pulse = pulse,
            onToggle = { viewModel.toggleSoundbox() }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // ---------- Collection summary ----------
        Text(
            text = "Collection Summary",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        CollectionSummaryRow(
            todayAmount = todayTotal,
            todayCount = todayCount,
            weekAmount = weekTotal,
            monthAmount = monthTotal
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ---------- Quick actions ----------
        QuickActionBar(
            onTest = {
                voice.applySettingsFrom(SettingsStore)
                viewModel.simulateTestPayment()
            },
            onReplayLast = {
                voice.applySettingsFrom(SettingsStore)
                viewModel.replayLast()
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ---------- Recent payments feed ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.recent_payments),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Tap speaker to replay",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (recentPayments.isEmpty()) {
            EmptyPayments()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(recentPayments, key = { it.id }) { payment ->
                    PaymentRow(
                        payment = payment,
                        onReplay = {
                            voice.applySettingsFrom(SettingsStore)
                            val parsed = ParsedPayment(
                                amount = payment.amount,
                                senderName = payment.senderName,
                                rawText = payment.rawNotificationText,
                                appName = payment.appName
                            )
                            voice.speak(voice.buildPhrase(parsed))
                        }
                    )
                }
            }
        }
    }
}

/** Applies the current user settings to the TTS engine before speaking. */
private fun VoiceAnnouncerManager.applySettingsFrom(settings: SettingsStore) {
    this.language = Locale.forLanguageTag(settings.language)
    this.announceMode = if (settings.announceModeShort) AnnounceMode.SHORT else AnnounceMode.DETAILED
    this.speechRate = settings.speechRate
    this.pitch = settings.pitch
    this.volumeBoostEnabled = settings.volumeBoostEnabled
    this.soundboxVolumePercent = settings.volumePercent
    this.preAlertChime = settings.preAlertChime
}

@Composable
private fun SoundboxStatusCard(
    active: Boolean,
    pulse: Float,
    onToggle: () -> Unit
) {
    val statusText = if (active) stringResource(R.string.home_soundbox_active)
    else stringResource(R.string.home_soundbox_paused)
    val buttonText = if (active) stringResource(R.string.btn_pause_soundbox)
    else stringResource(R.string.btn_resume_soundbox)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Animated pulse dot.
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        .alpha(0.6f + 0.4f * pulse)
                        .then(Modifier.scale(1f + 0.15f * pulse))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (active) "Voice announcements are live"
                        else "Paused — no payments will be announced",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                FilledTonalButton(
                    onClick = onToggle,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (active) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(buttonText)
                }
            }
        }
    }
}

@Composable
private fun CollectionSummaryRow(
    todayAmount: Double,
    todayCount: Int,
    weekAmount: Double,
    monthAmount: Double
) {
    val moneyFormat = DecimalFormat("#,##0.00")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryCard(
            title = stringResource(R.string.today_collection),
            amount = "₹${moneyFormat.format(todayAmount)}",
            subtitle = "$todayCount ${stringResource(R.string.payments)}",
            color = MaterialTheme.colorScheme.primary
        ) {
            // hero card gets extra width via weight
        }
        SummaryCard(
            title = stringResource(R.string.this_week),
            amount = "₹${moneyFormat.format(weekAmount)}",
            subtitle = stringResource(R.string.payments),
            color = Color(0xFF6366F1)
        ) {}
        SummaryCard(
            title = stringResource(R.string.this_month),
            amount = "₹${moneyFormat.format(monthAmount)}",
            subtitle = stringResource(R.string.payments),
            color = MaterialTheme.colorScheme.secondary
        ) {}
    }
}

@Composable
private fun SummaryCard(
    title: String,
    amount: String,
    subtitle: String,
    color: Color
) {
    BoxWithConstraints(
        modifier = Modifier
            .weight(1f)
            .padding(4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = amount, style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold
            ), color = color)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickActionBar(
    onTest: () -> Unit,
    onReplayLast: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ExpandedButton(onClick = onTest) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Mic, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_test_voice_alert))
            }
        }
        OutlinedButton(onClick = onReplayLast) {
            Text(stringResource(R.string.btn_replay_last))
        }
    }
}

@Composable
private fun EmptyPayments() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = Icons.Default.ReceiptLong, contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.no_payments_yet),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PaymentRow(
    payment: PaymentEntity,
    onReplay: () -> Unit
) {
    val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(payment.timestamp))
    val moneyFormat = DecimalFormat("#,##0.00")
    val amountText = "₹${moneyFormat.format(payment.amount)}"
    val sender = payment.senderName ?: "Unknown sender"
    val appColor = upiColorFor(payment.packageName)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onReplay() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(appColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = payment.appName.take(1).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = appColor
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = sender,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = "${payment.appName} · $time",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Text(
            text = amountText,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(onClick = onReplay) {
            Icon(
                imageVector = Icons.Default.VolumeUp,
                contentDescription = "Replay payment",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
    Divider(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
}
