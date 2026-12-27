package com.efm.filemanager.ui.feature.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efm.filemanager.R
import com.efm.filemanager.domain.model.VaultEntry
import com.efm.filemanager.ui.feature.browse.DestinationPickerActions
import com.efm.filemanager.ui.feature.browse.DestinationPickerContent
import com.efm.filemanager.ui.feature.browse.DestinationPickerDialog
import kotlinx.coroutines.delay

private const val AUTO_LOCK_CHECK_INTERVAL_MS = 5_000L

@Composable
fun VaultScreen(
    onOpenDrawer: () -> Unit,
    viewModel: VaultViewModel = hiltViewModel(),
) {
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val hasEntries by viewModel.hasEntries.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedIds = remember { mutableStateListOf<Long>() }
    var showRemoveConfirm by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    VaultSnackbarEffect(viewModel = viewModel, snackbarHostState = snackbarHostState)
    VaultAutoLockEffect(viewModel = viewModel, isUnlocked = isUnlocked)

    VaultScaffold(
        inputs = VaultScaffoldInputs(isUnlocked, biometricEnabled, hasEntries, entries, selectedIds, onOpenDrawer, viewModel),
        search =
            VaultSearchUiState(
                isSearchActive = isSearchActive,
                searchQuery = searchQuery,
                onToggleSearch = {
                    isSearchActive = !isSearchActive
                    if (!isSearchActive) viewModel.setSearchQuery("")
                },
                onSearchQueryChange = viewModel::setSearchQuery,
                onShowAutoLockDialog = { showAutoLockDialog = true },
            ),
        snackbarHostState = snackbarHostState,
        onShowRemoveConfirm = { showRemoveConfirm = true },
    )

    if (showRemoveConfirm) {
        VaultRemoveConfirmDialog(
            count = selectedIds.size,
            onConfirm = {
                viewModel.removeEntries(selectedIds.toList())
                selectedIds.clear()
                showRemoveConfirm = false
            },
            onDismiss = { showRemoveConfirm = false },
        )
    }

    if (showAutoLockDialog) {
        val autoLockMinutes by viewModel.autoLockMinutes.collectAsStateWithLifecycle()
        VaultAutoLockDialog(
            selectedMinutes = autoLockMinutes,
            onSelect = {
                viewModel.setAutoLockMinutes(it)
                showAutoLockDialog = false
            },
            onDismiss = { showAutoLockDialog = false },
        )
    }

    VaultExportPickerDialog(viewModel.exportPicker)
}

/**
 * Vault's idle auto-lock: bumps [VaultViewModel.recordActivity] on every touch while unlocked,
 * then periodically -- and immediately on every foreground resume, since a backgrounded
 * [delay] loop can lag -- checks whether the configured idle window has elapsed.
 */
@Composable
private fun VaultAutoLockEffect(
    viewModel: VaultViewModel,
    isUnlocked: Boolean,
) {
    if (!isUnlocked) return

    LaunchedEffect(viewModel) {
        while (true) {
            delay(AUTO_LOCK_CHECK_INTERVAL_MS)
            viewModel.checkAutoLock()
        }
    }
    DisposableEffect(viewModel) {
        val observer =
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) = viewModel.checkAutoLock()
            }
        ProcessLifecycleOwner.get().lifecycle.addObserver(observer)
        onDispose { ProcessLifecycleOwner.get().lifecycle.removeObserver(observer) }
    }
}

private data class VaultScaffoldInputs(
    val isUnlocked: Boolean,
    val biometricEnabled: Boolean,
    val hasEntries: Boolean,
    val entries: List<VaultEntry>,
    val selectedIds: SnapshotStateList<Long>,
    val onOpenDrawer: () -> Unit,
    val viewModel: VaultViewModel,
)

private data class VaultSearchUiState(
    val isSearchActive: Boolean,
    val searchQuery: String,
    val onToggleSearch: () -> Unit,
    val onSearchQueryChange: (String) -> Unit,
    val onShowAutoLockDialog: () -> Unit,
)

@Composable
private fun VaultTopBarFor(
    inputs: VaultScaffoldInputs,
    search: VaultSearchUiState,
) {
    val selectedIds = inputs.selectedIds
    val viewModel = inputs.viewModel
    VaultTopBar(
        state =
            VaultTopBarState(
                isUnlocked = inputs.isUnlocked,
                biometricEnabled = inputs.biometricEnabled,
                hasEntries = inputs.hasEntries,
                isSearchActive = search.isSearchActive,
                searchQuery = search.searchQuery,
            ),
        actions =
            VaultTopBarActions(
                onOpenDrawer = inputs.onOpenDrawer,
                onLock = {
                    selectedIds.clear()
                    viewModel.lock()
                },
                onSetBiometricEnabled = viewModel::setBiometricEnabled,
                onShowAutoLockDialog = search.onShowAutoLockDialog,
                onToggleSearch = search.onToggleSearch,
                onSearchQueryChange = search.onSearchQueryChange,
            ),
    )
}

@Composable
private fun VaultScaffold(
    inputs: VaultScaffoldInputs,
    search: VaultSearchUiState,
    snackbarHostState: SnackbarHostState,
    onShowRemoveConfirm: () -> Unit,
) {
    val selectedIds = inputs.selectedIds
    val viewModel = inputs.viewModel
    Scaffold(
        modifier = Modifier.pointerInput(viewModel) { observeActivity { viewModel.recordActivity() } },
        topBar = { VaultTopBarFor(inputs = inputs, search = search) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            VaultSelectionFabs(
                visible = selectedIds.isNotEmpty(),
                onExport = {
                    viewModel.exportPicker.open(selectedIds.toList())
                    selectedIds.clear()
                },
                onRemove = onShowRemoveConfirm,
            )
        },
    ) { innerPadding ->
        if (inputs.isUnlocked) {
            VaultListBody(
                entries = inputs.entries,
                selectedIds = selectedIds,
                isFiltered = search.searchQuery.isNotBlank(),
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            VaultGateBody(
                state = VaultGateState(isPasswordSet = viewModel.isPasswordSet, biometricEnabled = inputs.biometricEnabled),
                actions =
                    VaultGateActions(
                        onSetPassword = viewModel::setPassword,
                        onUnlock = viewModel::unlockWithPassword,
                        onBiometricUnlock = viewModel::unlockWithBiometric,
                    ),
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun VaultSelectionFabs(
    visible: Boolean,
    onExport: () -> Unit,
    onRemove: () -> Unit,
) {
    if (!visible) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FloatingActionButton(onClick = onExport) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = stringResource(R.string.vault_export_action))
        }
        ExtendedFloatingActionButton(
            onClick = onRemove,
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            text = { Text(stringResource(R.string.vault_remove_confirm_button)) },
        )
    }
}

/** Observes every touch on the Vault screen without consuming it, so children still handle their own gestures. */
private suspend fun PointerInputScope.observeActivity(onActivity: () -> Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial)
            onActivity()
        }
    }
}

@Composable
private fun VaultExportPickerDialog(picker: VaultExportPickerController) {
    val pickerState by picker.pickerState.collectAsStateWithLifecycle()
    if (!pickerState.visible) return
    DestinationPickerDialog(
        title = stringResource(R.string.vault_export_action),
        content = DestinationPickerContent(pickerState.breadcrumbs, pickerState.folders, pickerState.isLoading),
        actions = DestinationPickerActions(picker::navigateInto, picker::navigateToBreadcrumb, picker::confirm, picker::dismiss),
    )
}
