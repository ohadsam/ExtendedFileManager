package com.efm.filemanager.ui.feature.audit

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efm.filemanager.data.audit.AuditAction
import com.efm.filemanager.data.audit.AuditEventEntity
import com.efm.filemanager.data.audit.AuditHashChain
import com.efm.filemanager.data.audit.AuditRepository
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
class AuditViewModel
    @Inject
    constructor(
        private val auditRepository: AuditRepository,
    ) : ViewModel() {
        private val allEntries = auditRepository.observeAll()
        private val statusFilter = MutableStateFlow(AuditFilter.ALL)
        private val dateRangeFilter = MutableStateFlow(DatePreset.ANY)
        private val actionFilter = MutableStateFlow<AuditAction?>(null)
        private val _searchQuery = MutableStateFlow("")
        val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

        internal val filterSelection: StateFlow<AuditFilterSelection> =
            combine(
                statusFilter,
                dateRangeFilter,
                actionFilter,
            ) { status, dateRange, action -> AuditFilterSelection(status, dateRange, action) }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    AuditFilterSelection(AuditFilter.ALL, DatePreset.ANY, null),
                )

        val entries: StateFlow<List<AuditEventEntity>> =
            combine(allEntries, statusFilter, dateRangeFilter, actionFilter, _searchQuery) { all, status, dateRange, action, query ->
                all
                    .filter { status != AuditFilter.FAILED_ONLY || !it.success }
                    .filter { dateRange.matches(it.timestamp) }
                    .filter { action == null || it.action == action.name }
                    .filter { query.isBlank() || it.targetName.contains(query, ignoreCase = true) }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

        /** Independent of [filterSelection], so the filter menu doesn't disappear just because it happens to match nothing right now. */
        val hasEntries: StateFlow<Boolean> =
            allEntries.map { it.isNotEmpty() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

        /** Non-null once the hash chain (see [AuditHashChain]) finds a tampered or missing entry -- surfaced as a warning banner. */
        val tamperedEntry: StateFlow<AuditEventEntity?> =
            allEntries
                .map { AuditHashChain.findFirstBrokenLink(it) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

        internal fun setFilterSelection(selection: AuditFilterSelection) {
            statusFilter.value = selection.status
            dateRangeFilter.value = selection.dateRange
            actionFilter.value = selection.action
        }

        fun setSearchQuery(query: String) {
            _searchQuery.value = query
        }

        /** [text] is pre-built by the caller, which has the `Context`/`stringResource` access needed to localize action labels. */
        fun exportTo(
            uri: Uri,
            text: String,
        ) {
            viewModelScope.launch { auditRepository.exportText(uri, text) }
        }
    }
