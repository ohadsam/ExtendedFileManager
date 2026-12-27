package com.efm.filemanager.ui.feature.logs

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efm.filemanager.R
import com.efm.filemanager.data.local.LogEntryEntity
import com.efm.filemanager.domain.model.DatePreset
import com.efm.filemanager.ui.components.EmptyState

private const val LOGS_EXPORT_FILE_NAME = "efm_logs.txt"

@Composable
fun LogsScreen(
    onOpenDrawer: () -> Unit,
    viewModel: LogsViewModel = hiltViewModel(),
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val hasEntries by viewModel.hasEntries.collectAsStateWithLifecycle()
    val filterSelection by viewModel.filterSelection.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    var isSearchActive by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            if (uri != null) viewModel.exportTo(uri)
        }

    Scaffold(
        topBar = {
            LogsTopBar(
                state =
                    LogsTopBarState(
                        hasEntries = hasEntries,
                        filterSelection = filterSelection,
                        isSearchActive = isSearchActive,
                        searchQuery = searchQuery,
                    ),
                actions =
                    LogsTopBarActions(
                        onOpenDrawer = onOpenDrawer,
                        onSelectFilter = viewModel::setFilterSelection,
                        onToggleSearch = {
                            isSearchActive = !isSearchActive
                            if (!isSearchActive) viewModel.setSearchQuery("")
                        },
                        onSearchQueryChange = viewModel::setSearchQuery,
                        onClearRequested = { showClearConfirm = true },
                        onExportRequested = { exportLauncher.launch(LOGS_EXPORT_FILE_NAME) },
                    ),
            )
        },
    ) { innerPadding ->
        if (entries.isEmpty()) {
            val isFiltered =
                filterSelection.priority != LogPriorityFilter.ALL ||
                    filterSelection.dateRange != DatePreset.ANY ||
                    searchQuery.isNotBlank()
            LogsEmptyState(isFiltered = isFiltered, modifier = Modifier.padding(innerPadding))
        } else {
            LazyColumn(modifier = Modifier.padding(innerPadding)) {
                items(entries, key = { it.id }) { entry -> LogEntryRow(entry) }
            }
        }
    }

    if (showClearConfirm) {
        LogsClearConfirmDialog(
            onConfirm = {
                viewModel.clearAll()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false },
        )
    }
}

@Composable
private fun LogsEmptyState(
    isFiltered: Boolean,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        icon = Icons.Filled.ReceiptLong,
        title = stringResource(if (isFiltered) R.string.logs_empty_filtered else R.string.logs_empty),
        modifier = modifier,
    )
}

@Composable
private fun LogEntryRow(entry: LogEntryEntity) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = logPriorityLabel(entry.priority) + (entry.tag?.let { " · $it" } ?: ""),
            style = MaterialTheme.typography.labelMedium,
            color = logPriorityColor(entry.priority),
        )
        Text(entry.message, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = formatLogTimestamp(entry.timestamp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun logPriorityColor(priority: Int): Color =
    when (priority) {
        Log.ERROR, Log.ASSERT -> MaterialTheme.colorScheme.error
        Log.WARN -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
