package com.soundbox.ui.history

import androidx.lifecycle.collectAsStateWithLifecycle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.soundbox.R
import com.soundbox.data.local.PaymentEntity
import com.soundbox.di.ServiceLocator
import com.soundbox.prefs.SettingsStore
import com.soundbox.ui.Navigation.Screen
import com.soundbox.ui.theme.*
import com.soundbox.ui.viewmodel.HistoryViewModel
import com.soundbox.utils.CsvExportHelper
import com.soundbox.utils.PaymentNotificationParser
import android.content.Intent
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(navController: androidx.navigation.NavHostController) {
    val viewModel: HistoryViewModel = viewModel()
    val context = LocalContext.current
    val voice = ServiceLocator.voiceAnnouncer

    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val filteredTotal by viewModel.filteredTotal.collectAsStateWithLifecycle()
    val dateFilter by viewModel.dateFilterState.collectAsStateWithLifecycle()
    val appFilter by viewModel.appFilterState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchState.collectAsStateWithLifecycle()

    var searchText by remember { mutableStateOf(searchQuery) }
    LaunchedEffect(searchQuery) { searchText = searchQuery }

    val moneyFormat = DecimalFormat("#,##0.00")
    val enabledApps = SettingsStore.enabledUpiPackages.toList()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // ---------- Header ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.history_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.weight(1f))
            ElevatedButton(
                onClick = {
                    val uri = CsvExportHelper.export(payments, context)
                    context.startActivity(CsvExportHelper.exportIntent(uri, context))
                }
            ) {
                Text(stringResource(R.string.btn_export_csv))
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // ---------- Totals ----------
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryChip("Total (filtered)", "₹${moneyFormat.format(filteredTotal)}",
                MaterialTheme.colorScheme.primary)
            SummaryChip("Records", payments.size.toString(),
                MaterialTheme.colorScheme.secondary)
        }
        Spacer(modifier = Modifier.height(16.dp))

        // ---------- Date filter chips ----------
        Text(
            text = "Date range",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HistoryViewModel.DateFilter.values().forEach { filter ->
                val selected = dateFilter == filter
                FilterChip(
                    selected = selected,
                    onCheckedChange = { viewModel.setDateFilter(filter) },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.colors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // ---------- App filter chips ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = appFilter == null,
                onCheckedChange = { viewModel.setAppFilter(null) },
                label = { Text("All apps") },
                colors = ChipDefaults.colors(
                    containerColor = if (appFilter == null) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                )
            )
            enabledApps.forEach { pkg ->
                val selected = appFilter == pkg
                FilterChip(
                    selected = selected,
                    onCheckedChange = { viewModel.setAppFilter(if (selected) null else pkg) },
                    label = { Text(PaymentNotificationParser.appNameFor(pkg)) },
                    colors = FilterChipDefaults.colors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // ---------- Search ----------
        OutlinedTextField(
            value = searchText,
            onValueChange = {
                searchText = it
                viewModel.setSearch(it)
            },
            label = { Text(stringResource(R.string.hint_search_sender_amount)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchText.isNotBlank()) {
                    IconButton(onClick = { searchText = ""; viewModel.setSearch("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
        )
        Spacer(modifier = Modifier.height(20.dp))

        // ---------- List ----------
        if (payments.isEmpty()) {
            EmptyHistory()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(payments, key = { it.id }) { payment ->
                    PaymentRow(
                        payment = payment,
                        totalSoFar = null,
                        onDelete = { viewModel.deletePayment(payment.id) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.disclaimer_footer),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
    }
}

private fun HistoryViewModel.DateFilter.label: String = when (this) {
    HistoryViewModel.DateFilter.Today -> "Today"
    HistoryViewModel.DateFilter.SevenDays -> "7 Days"
    HistoryViewModel.DateFilter.ThirtyDays -> "30 Days"
    HistoryViewModel.DateFilter.All -> "All"
}

@Composable
private fun SummaryChip(label: String, value: String, color: Color) {
    Box(
        modifier = Modifier.weight(1f)
            .padding(12.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold
            ), color = color)
        }
    }
}

@Composable
private fun PaymentRow(
    payment: PaymentEntity,
    totalSoFar: Double?,
    onDelete: () -> Unit
) {
    val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(payment.timestamp))
    val moneyFormat = DecimalFormat("#,##0.00")
    val amountText = "₹${moneyFormat.format(payment.amount)}"
    val sender = payment.senderName ?: "Unknown sender"
    val appColor = upiColorFor(payment.packageName)
    val simulated = if (payment.isSimulated) " • simulated" else ""

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(appColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = payment.appName.take(1).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = appColor
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = sender + simulated,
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
        IconButton(onClick = onDelete) {
            Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "Delete",
                tint = MaterialTheme.colorScheme.error)
        }
    }
    Divider(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
}

@Composable
private fun EmptyHistory() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = Icons.Default.History, contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "No payments found",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
