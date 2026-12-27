package com.efm.filemanager.ui.feature.trash

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efm.filemanager.R
import com.efm.filemanager.data.trash.TrashedFileEntity
import com.efm.filemanager.ui.components.ConfirmDangerousActionDialog
import com.efm.filemanager.ui.components.EmptyState

@Composable
fun TrashScreen(
    onOpenDrawer: () -> Unit,
    viewModel: TrashViewModel = hiltViewModel(),
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    var pendingPermanentDelete by remember { mutableStateOf<TrashedFileEntity?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is TrashEvent.OperationFailed) {
                snackbarHostState.showSnackbar(context.getString(R.string.operation_failed))
            }
        }
    }

    Scaffold(
        topBar = {
            TrashTopBar(
                hasEntries = entries.isNotEmpty(),
                onOpenDrawer = onOpenDrawer,
                onEmptyTrashRequested = { showEmptyTrashConfirm = true },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (entries.isEmpty()) {
            TrashEmptyState(modifier = Modifier.padding(innerPadding))
        } else {
            LazyColumn(modifier = Modifier.padding(innerPadding)) {
                items(entries, key = { it.id }) { entry ->
                    TrashRow(
                        entry = entry,
                        onRestore = { viewModel.restore(entry.id) },
                        onDeleteForever = { pendingPermanentDelete = entry },
                    )
                }
            }
        }
    }

    TrashConfirmDialogs(
        pendingPermanentDelete = pendingPermanentDelete,
        showEmptyTrashConfirm = showEmptyTrashConfirm,
        entryCount = entries.size,
        viewModel = viewModel,
        actions =
            TrashDialogActions(onPendingPermanentDeleteCleared = { pendingPermanentDelete = null }, onEmptyTrashConfirmDismissed = {
                showEmptyTrashConfirm =
                    false
            }),
    )
}

/** Bundles [TrashConfirmDialogs]'s two dismiss callbacks so its own param count stays under detekt's `LongParameterList` threshold. */
private data class TrashDialogActions(
    val onPendingPermanentDeleteCleared: () -> Unit,
    val onEmptyTrashConfirmDismissed: () -> Unit,
)

@Composable
private fun TrashConfirmDialogs(
    pendingPermanentDelete: TrashedFileEntity?,
    showEmptyTrashConfirm: Boolean,
    entryCount: Int,
    viewModel: TrashViewModel,
    actions: TrashDialogActions,
) {
    pendingPermanentDelete?.let { entry ->
        ConfirmDangerousActionDialog(
            title = stringResource(R.string.trash_delete_forever_confirm_title),
            message = stringResource(R.string.trash_delete_forever_confirm_message, entry.originalName),
            confirmLabel = stringResource(R.string.trash_delete_forever_action),
            onConfirm = {
                viewModel.permanentlyDelete(entry.id)
                actions.onPendingPermanentDeleteCleared()
            },
            onDismiss = actions.onPendingPermanentDeleteCleared,
        )
    }

    if (showEmptyTrashConfirm) {
        ConfirmDangerousActionDialog(
            title = stringResource(R.string.trash_empty_all_action),
            message = stringResource(R.string.trash_empty_all_confirm_message, entryCount),
            confirmLabel = stringResource(R.string.trash_delete_forever_action),
            onConfirm = {
                viewModel.emptyTrash()
                actions.onEmptyTrashConfirmDismissed()
            },
            onDismiss = actions.onEmptyTrashConfirmDismissed,
        )
    }
}

@Composable
private fun TrashTopBar(
    hasEntries: Boolean,
    onOpenDrawer: () -> Unit,
    onEmptyTrashRequested: () -> Unit,
) {
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onOpenDrawer) {
                Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.nav_drawer_open))
            }
        },
        title = { Text(stringResource(R.string.nav_trash)) },
        actions = {
            if (hasEntries) {
                IconButton(onClick = onEmptyTrashRequested) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = stringResource(R.string.trash_empty_all_action))
                }
            }
        },
    )
}

@Composable
private fun TrashEmptyState(modifier: Modifier = Modifier) {
    EmptyState(icon = Icons.Filled.RestoreFromTrash, title = stringResource(R.string.trash_empty_state), modifier = modifier)
}

@Composable
private fun TrashRow(
    entry: TrashedFileEntity,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(entry.originalName, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = formatTrashedAt(entry.trashedAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onRestore) {
            Icon(Icons.Filled.RestoreFromTrash, contentDescription = stringResource(R.string.trash_restore_action))
        }
        IconButton(onClick = onDeleteForever) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.trash_delete_forever_action))
        }
    }
}
