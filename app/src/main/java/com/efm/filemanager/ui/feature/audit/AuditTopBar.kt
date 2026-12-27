package com.efm.filemanager.ui.feature.audit

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.efm.filemanager.R

internal data class AuditTopBarState(
    val hasEntries: Boolean,
    val filterSelection: AuditFilterSelection,
    val isSearchActive: Boolean,
    val searchQuery: String,
)

internal data class AuditTopBarActions(
    val onOpenDrawer: () -> Unit,
    val onSelectFilter: (AuditFilterSelection) -> Unit,
    val onToggleSearch: () -> Unit,
    val onSearchQueryChange: (String) -> Unit,
    val onExportRequested: () -> Unit,
)

@Composable
internal fun AuditTopBar(
    state: AuditTopBarState,
    actions: AuditTopBarActions,
) {
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = actions.onOpenDrawer) {
                Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.nav_drawer_open))
            }
        },
        title = {
            if (state.isSearchActive) {
                TextField(
                    value = state.searchQuery,
                    onValueChange = actions.onSearchQueryChange,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    singleLine = true,
                )
            } else {
                Text(stringResource(R.string.nav_audit))
            }
        },
        actions = { if (state.hasEntries) AuditTopBarEntryActions(state, actions) },
    )
}

@Composable
private fun AuditTopBarEntryActions(
    state: AuditTopBarState,
    actions: AuditTopBarActions,
) {
    var filterMenuExpanded by remember { mutableStateOf(false) }
    IconButton(onClick = actions.onToggleSearch) {
        Icon(
            Icons.Filled.Search,
            contentDescription = stringResource(if (state.isSearchActive) R.string.close else R.string.search_icon),
        )
    }
    Box {
        IconButton(onClick = { filterMenuExpanded = true }) {
            Icon(Icons.Filled.FilterList, contentDescription = stringResource(R.string.audit_filter_menu))
        }
        AuditFilterMenu(
            expanded = filterMenuExpanded,
            selected = state.filterSelection,
            onSelect = actions.onSelectFilter,
            onDismiss = { filterMenuExpanded = false },
        )
    }
    IconButton(onClick = actions.onExportRequested) {
        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = stringResource(R.string.audit_export_action))
    }
}
