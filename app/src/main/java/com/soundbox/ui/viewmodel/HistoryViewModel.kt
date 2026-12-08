package com.soundbox.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.soundbox.data.local.PaymentEntity
import com.soundbox.data.local.PaymentRepository
import com.soundbox.di.ServiceLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repo: PaymentRepository = ServiceLocator.repository

    private val dayMs = TimeUnit.DAYS.toMillis(1)

    val dateFilterState = MutableStateFlow(DateFilter.Today)
    val appFilterState = MutableStateFlow<String?>(null)
    val searchState = MutableStateFlow("")

    val payments: StateFlow<List<PaymentEntity>> = combine(
        dateFilterState,
        appFilterState,
        searchState,
        repo.allPaymentsFiltered(null, null)
    ) { filter, app, search, all ->
        val range = filter.range(System.currentTimeMillis(), dayMs)
        val s = search.lowercase()
        all.filter { p ->
            p.timestamp in range &&
                (app == null || p.packageName == app) &&
                (s.isEmpty() ||
                    (p.senderName ?: "").lowercase().contains(s) ||
                    p.appName.lowercase().contains(s) ||
                    p.amount.toString().contains(s))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Accurate total reflecting the active filter, computed from the payments flow.
    val filteredTotal: StateFlow<Double> = payments.map { list -> list.sumOf { it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    fun setDateFilter(filter: DateFilter) {
        dateFilterState.value = filter
    }

    fun setAppFilter(app: String?) {
        appFilterState.value = app
    }

    fun setSearch(query: String) {
        searchState.value = query
    }

    fun deletePayment(id: Long) = viewModelScope.launch { repo.delete(id) }

    fun clearSimulated() = viewModelScope.launch { repo.clearSimulated() }

    enum class DateFilter { Today, SevenDays, ThirtyDays, All }

    fun DateFilter.range(now: Long, dayMs: Long): LongRange {
        val start = when (this) {
            DateFilter.Today -> {
                val cal = Calendar.getInstance()
                cal.timeInMillis = now
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            DateFilter.SevenDays -> now - 7 * dayMs
            DateFilter.ThirtyDays -> now - 30 * dayMs
            DateFilter.All -> 0L
        }
        val end = when (this) {
            DateFilter.Today -> start + dayMs - 1
            else -> Long.MAX_VALUE
        }
        return start..end
    }
}
