package com.efm.filemanager.ui.feature.logs

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efm.filemanager.data.local.LogEntryEntity
import com.efm.filemanager.data.logs.LogRepository
import com.efm.filemanager.domain.model.DatePreset
import com.efm.filemanager.domain.model.matches
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

@HiltViewModel
class LogsViewModel
    @Inject
    constructor(
        private val logRepository: LogRepository,
    ) : ViewModel() {
        private val priorityFilter = MutableStateFlow(LogPriorityFilter.ALL)
        private val dateRangeFilter = MutableStateFlow(DatePreset.ANY)
        private val _searchQuery = MutableStateFlow("")
        val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

        private val allEntries = logRepository.observeAll()

        internal val filterSelection: StateFlow<LogsFilterSelection> =
            combine(priorityFilter, dateRangeFilter) { priority, dateRange -> LogsFilterSelection(priority, dateRange) }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    LogsFilterSelection(LogPriorityFilter.ALL, DatePreset.ANY),
                )

        val entries: StateFlow<List<LogEntryEntity>> =
            combine(allEntries, priorityFilter, dateRangeFilter, _searchQuery) { all, priority, dateRange, query ->
                all
                    .filter { it.priority >= priority.minPriority }
                    .filter { dateRange.matches(it.timestamp) }
                    .filter { it.matchesQuery(query) }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

        // Independent of the current filter, so the filter/clear actions don't disappear just
        // because the active filter happens to match nothing right now.
        val hasEntries: StateFlow<Boolean> =
            allEntries.map { it.isNotEmpty() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

        internal fun setFilterSelection(selection: LogsFilterSelection) {
            priorityFilter.value = selection.priority
            dateRangeFilter.value = selection.dateRange
        }

        fun setSearchQuery(query: String) {
            _searchQuery.value = query
        }

        fun clearAll() {
            viewModelScope.launch { logRepository.clearAll() }
        }

        fun exportTo(uri: Uri) {
            val text = buildExportText(entries.value)
            viewModelScope.launch { logRepository.exportText(uri, text) }
        }
    }

private fun LogEntryEntity.matchesQuery(query: String): Boolean =
    query.isBlank() || message.contains(query, ignoreCase = true) || tag?.contains(query, ignoreCase = true) == true

private fun buildExportText(entries: List<LogEntryEntity>): String =
    entries.joinToString(separator = "\n") { entry ->
        val header =
            "${formatLogTimestamp(entry.timestamp)} ${logPriorityLabel(entry.priority)}" +
                (entry.tag?.let { " $it" } ?: "")
        val stackTrace = entry.stackTrace?.let { "\n$it" } ?: ""
        "$header: ${entry.message}$stackTrace"
    }
