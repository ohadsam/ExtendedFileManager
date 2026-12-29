package com.efm.filemanager.ui.feature.duplicates

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efm.filemanager.R
import com.efm.filemanager.data.duplicates.ScanPhase
import com.efm.filemanager.data.duplicates.ScanProgress
import com.efm.filemanager.domain.model.DuplicateGroup
import com.efm.filemanager.domain.model.FavoriteCollection
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.domain.model.FileTag
import com.efm.filemanager.ui.components.ConfirmDangerousActionDialog
import com.efm.filemanager.ui.components.EmptyState
import com.efm.filemanager.ui.components.EmptyStateIllustration
import com.efm.filemanager.ui.components.FavoriteCollectionPickerDialog
import com.efm.filemanager.ui.components.MetadataMenuItems
import com.efm.filemanager.ui.components.MetadataQuickActions
import com.efm.filemanager.ui.components.ShareLauncher
import com.efm.filemanager.ui.components.TagPickerDialog
import com.efm.filemanager.ui.feature.filedetails.FileDetailsSheet
import kotlinx.coroutines.launch

/** [DuplicatesScreen]'s own transient UI state -- kept off its composable's stack to keep the function short. */
private class DuplicatesUiFlags {
    var showDeleteConfirm by mutableStateOf(false)
    var showAddToVaultConfirm by mutableStateOf(false)
    var tagPickerVisible by mutableStateOf(false)
    var detailsVisible by mutableStateOf(false)
    var collectionPickerVisible by mutableStateOf(false)
    var shareEntries by mutableStateOf<List<FileEntry>?>(null)
}

@Composable
fun DuplicatesScreen(
    onOpenDrawer: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenManageTags: () -> Unit,
    viewModel: DuplicatesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedUris = remember { mutableStateListOf<Uri>() }
    val flags = remember { DuplicatesUiFlags() }
    val selectedEntries = uiState.groups.flatMap { it.files }.filter { selectedUris.contains(it.uri) }
    val snackbarHostState = remember { SnackbarHostState() }

    DuplicatesSnackbarEffect(viewModel = viewModel, snackbarHostState = snackbarHostState)

    Scaffold(
        topBar = {
            DuplicatesTopBar(
                onOpenDrawer = onOpenDrawer,
                runState = uiState.runState,
                scanRoots = viewModel.scanRoots(),
                onScan = viewModel::startScan,
                onCancel = viewModel::cancelScan,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            DuplicatesFab(selectedEntries = selectedEntries, viewModel = viewModel, flags = flags)
        },
    ) { innerPadding ->
        DuplicatesBody(
            modifier = Modifier.padding(innerPadding),
            uiState = uiState,
            selectedUris = selectedUris,
            onPreview = { group, entry ->
                viewModel.openPreview(group.files, entry)
                onOpenPreview()
            },
        )
    }

    DuplicatesDialogsSection(
        flags = flags,
        selectedEntries = selectedEntries,
        selectedUris = selectedUris,
        viewModel = viewModel,
        onOpenManageTags = onOpenManageTags,
    )
}

@Composable
private fun DuplicatesSnackbarEffect(
    viewModel: DuplicatesViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val operationFailedMessage = stringResource(R.string.operation_failed)
    val unlockLabel = stringResource(R.string.file_details_lock)
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is DuplicatesEvent.AddToVaultBlockedByLock -> {
                    val message = context.getString(R.string.add_to_vault_blocked_by_lock, event.lockedEntries.size)
                    val result = snackbarHostState.showSnackbar(message = message, actionLabel = unlockLabel)
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.metadataActions.unlock(event.lockedEntries.map { it.uri })
                    }
                }

                DuplicatesEvent.OperationFailed -> {
                    snackbarHostState.showSnackbar(operationFailedMessage)
                }
            }
        }
    }
}

@Composable
private fun DuplicatesDialogsSection(
    flags: DuplicatesUiFlags,
    selectedEntries: List<FileEntry>,
    selectedUris: SnapshotStateList<Uri>,
    viewModel: DuplicatesViewModel,
    onOpenManageTags: () -> Unit,
) {
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val favoriteCollections by viewModel.favoriteCollections.collectAsStateWithLifecycle()

    if (flags.showDeleteConfirm) {
        DuplicateDeleteConfirmDialog(
            entries = selectedEntries,
            onConfirm = {
                viewModel.deleteEntries(selectedEntries)
                selectedUris.removeAll(selectedEntries.map { it.uri })
                flags.showDeleteConfirm = false
            },
            onDismiss = { flags.showDeleteConfirm = false },
        )
    }

    if (flags.showAddToVaultConfirm) {
        DuplicatesAddToVaultConfirmDialog(
            entries = selectedEntries,
            onConfirm = {
                viewModel.addToVault(selectedEntries)
                selectedUris.removeAll(selectedEntries.map { it.uri })
                flags.showAddToVaultConfirm = false
            },
            onDismiss = { flags.showAddToVaultConfirm = false },
        )
    }

    DuplicatesShareCase(flags = flags, selectedUris = selectedUris)

    if (flags.tagPickerVisible) {
        DuplicatesTagPickerSheet(
            tags = tags,
            selectedEntries = selectedEntries,
            viewModel = viewModel,
            onOpenManageTags = onOpenManageTags,
            onDismiss = { flags.tagPickerVisible = false },
        )
    }

    if (flags.detailsVisible) {
        val target = selectedEntries.singleOrNull()
        if (target == null) {
            flags.detailsVisible = false
        } else {
            FileDetailsSheet(entry = target, onDismiss = { flags.detailsVisible = false }, onOpenManageTags = onOpenManageTags)
        }
    }

    if (flags.collectionPickerVisible) {
        DuplicatesCollectionPicker(
            favoriteCollections = favoriteCollections,
            selectedEntries = selectedEntries,
            viewModel = viewModel,
            onDismiss = { flags.collectionPickerVisible = false },
        )
    }
}

/** Extracted from [DuplicatesDialogsSection] to stay under detekt's `LongMethod` threshold. */
@Composable
private fun DuplicatesShareCase(
    flags: DuplicatesUiFlags,
    selectedUris: SnapshotStateList<Uri>,
) {
    val entries = flags.shareEntries ?: return
    ShareLauncher(
        entries = entries,
        onFinished = {
            selectedUris.removeAll(entries.map { it.uri })
            flags.shareEntries = null
        },
    )
}

@Composable
private fun DuplicatesCollectionPicker(
    favoriteCollections: List<FavoriteCollection>,
    selectedEntries: List<FileEntry>,
    viewModel: DuplicatesViewModel,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    FavoriteCollectionPickerDialog(
        collections = favoriteCollections,
        onSelect = { collectionId ->
            scope.launch { viewModel.metadataActions.favoriteInto(selectedEntries, collectionId) }
            onDismiss()
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun DuplicatesFab(
    selectedEntries: List<FileEntry>,
    viewModel: DuplicatesViewModel,
    flags: DuplicatesUiFlags,
) {
    if (selectedEntries.isEmpty()) return
    val scope = rememberCoroutineScope()
    DuplicatesSelectionFabs(
        onDeleteClick = { flags.showDeleteConfirm = true },
        onAddToVaultClick = { flags.showAddToVaultConfirm = true },
        onShareClick = { flags.shareEntries = selectedEntries },
        quickActions =
            MetadataQuickActions(
                onAddTag = { flags.tagPickerVisible = true },
                onToggleFavorite = {
                    if (viewModel.metadataActions.willFavorite(selectedEntries)) {
                        flags.collectionPickerVisible = true
                    } else {
                        scope.launch { viewModel.metadataActions.toggleFavorite(selectedEntries) }
                    }
                },
                onToggleLock = { scope.launch { viewModel.metadataActions.toggleLock(selectedEntries) } },
                onShowDetails = if (selectedEntries.size == 1) ({ flags.detailsVisible = true }) else null,
            ),
    )
}

@Composable
private fun DuplicatesTagPickerSheet(
    tags: List<FileTag>,
    selectedEntries: List<FileEntry>,
    viewModel: DuplicatesViewModel,
    onOpenManageTags: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    TagPickerDialog(
        tags = tags,
        onApply = { tagIds ->
            val uris = selectedEntries.map { it.uri }
            scope.launch { tagIds.forEach { tagId -> viewModel.metadataActions.applyTag(uris, tagId) } }
            onDismiss()
        },
        onManageTags = {
            onDismiss()
            onOpenManageTags()
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun DuplicatesSelectionFabs(
    onDeleteClick: () -> Unit,
    onAddToVaultClick: () -> Unit,
    onShareClick: () -> Unit,
    quickActions: MetadataQuickActions,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box {
            FloatingActionButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.selection_more_actions))
            }
            DuplicatesOverflowMenu(
                expanded = menuExpanded,
                onDismiss = { menuExpanded = false },
                quickActions = quickActions,
                onAddToVault = onAddToVaultClick,
                onShare = onShareClick,
            )
        }
        ExtendedFloatingActionButton(
            onClick = onDeleteClick,
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            text = { Text(stringResource(R.string.action_delete)) },
        )
    }
}

@Composable
private fun DuplicatesOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    quickActions: MetadataQuickActions,
    onAddToVault: () -> Unit,
    onShare: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        val onShowDetails = quickActions.onShowDetails
        if (onShowDetails != null) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.file_details_title)) },
                leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onShowDetails()
                },
            )
        }
        MetadataMenuItems(
            onAddTag = {
                onDismiss()
                quickActions.onAddTag()
            },
            onToggleFavorite = {
                onDismiss()
                quickActions.onToggleFavorite()
            },
            onToggleLock = {
                onDismiss()
                quickActions.onToggleLock()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_add_to_vault)) },
            onClick = {
                onDismiss()
                onAddToVault()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_share)) },
            onClick = {
                onDismiss()
                onShare()
            },
        )
    }
}

@Composable
private fun DuplicateDeleteConfirmDialog(
    entries: List<FileEntry>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDangerousActionDialog(
        title = stringResource(R.string.delete_confirm_title),
        message = stringResource(R.string.delete_confirm_message, entries.size),
        confirmLabel = stringResource(R.string.delete_confirm_button),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun DuplicatesAddToVaultConfirmDialog(
    entries: List<FileEntry>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDangerousActionDialog(
        title = stringResource(R.string.add_to_vault_confirm_title),
        message = stringResource(R.string.add_to_vault_confirm_message, entries.size),
        confirmLabel = stringResource(R.string.add_to_vault_confirm_button),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun DuplicatesBody(
    modifier: Modifier = Modifier,
    uiState: DuplicatesUiState,
    selectedUris: SnapshotStateList<Uri>,
    onPreview: (DuplicateGroup, FileEntry) -> Unit,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (uiState.runState == ScanRunState.RUNNING) {
            ScanProgressBar(uiState.progress)
        }
        if (uiState.groups.isEmpty()) {
            if (uiState.runState != ScanRunState.RUNNING) DuplicatesEmptyState()
        } else {
            LazyColumn {
                items(uiState.groups, key = { it.hash }) { group ->
                    DuplicateGroupCard(
                        group = group,
                        selectedUris = selectedUris,
                        onPreview = { entry -> onPreview(group, entry) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ScanProgressBar(progress: ScanProgress?) {
    Column(modifier = Modifier.padding(16.dp)) {
        val labelRes = if (progress?.phase == ScanPhase.VERIFYING) R.string.duplicates_verifying else R.string.duplicates_comparing
        Text(stringResource(labelRes), style = MaterialTheme.typography.bodySmall)
        if (progress != null && progress.total > 0) {
            val fraction = progress.current.toFloat() / progress.total.toFloat()
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        } else {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        }
    }
}

@Composable
private fun DuplicatesEmptyState() {
    EmptyState(
        icon = Icons.Filled.FileCopy,
        title = stringResource(R.string.duplicates_empty),
        illustration =
            EmptyStateIllustration(
                light = R.drawable.filos_illustration_empty_duplicates,
                dark = R.drawable.filos_illustration_empty_duplicates_dark,
            ),
    )
}
