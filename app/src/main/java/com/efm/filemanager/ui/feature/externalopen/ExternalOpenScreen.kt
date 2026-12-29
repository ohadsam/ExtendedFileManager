package com.efm.filemanager.ui.feature.externalopen

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efm.filemanager.R
import com.efm.filemanager.ui.components.EmptyState
import com.efm.filemanager.ui.feature.browse.ArchiveEvent
import com.efm.filemanager.ui.feature.browse.ArchiveProgressOverlay
import com.efm.filemanager.ui.feature.browse.ArchiveViewModel
import com.efm.filemanager.ui.feature.browse.DestinationPickerActions
import com.efm.filemanager.ui.feature.browse.DestinationPickerContent
import com.efm.filemanager.ui.feature.browse.DestinationPickerDialog
import com.efm.filemanager.ui.feature.browse.ExtractConflictDialog
import com.efm.filemanager.ui.feature.browse.ExtractRequest
import com.efm.filemanager.ui.feature.browse.formatFileSize

/**
 * Shown when the system hands EFM an `ACTION_VIEW` intent -- the user picked EFM from another
 * app's "Open with" chooser, per the manifest's intent-filter on `MainActivity`. A deliberately
 * simple landing screen, not the full Browse/Preview experience: there is no file list to page
 * through and no folder context for the one file the system handed over, just "extract it" for a
 * recognized archive or "save a copy" for anything else, both into the app's own granted storage
 * via the same [DestinationPickerDialog] Vault's own export flow already uses.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExternalOpenScreen(
    uri: Uri,
    onClose: () -> Unit,
    viewModel: ExternalOpenViewModel = hiltViewModel(),
    archiveViewModel: ArchiveViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pickerState by viewModel.destinationPicker.pickerState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val treePickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
            if (treeUri != null) viewModel.onTreeGranted(treeUri)
        }

    LaunchedEffect(uri) { viewModel.load(uri) }
    ExternalOpenSnackbarEffect(viewModel, snackbarHostState)
    ArchiveFailureSnackbarEffect(archiveViewModel, snackbarHostState)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.external_open_title)) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        ExternalOpenContent(
            uiState = uiState,
            modifier = Modifier.padding(padding),
            onSaveCopy = { launchDestinationPicker(viewModel::startSaveCopy, viewModel, treePickerLauncher) },
            onExtract = { launchDestinationPicker(viewModel::startExtract, viewModel, treePickerLauncher) },
        )
    }

    if (pickerState.visible) {
        DestinationPickerDialog(
            title = stringResource(if (uiState.isArchive) R.string.action_extract else R.string.external_open_save_copy),
            content = DestinationPickerContent(pickerState.breadcrumbs, pickerState.folders, pickerState.isLoading),
            actions =
                DestinationPickerActions(
                    onNavigateInto = viewModel.destinationPicker::navigateInto,
                    onNavigateToBreadcrumb = viewModel.destinationPicker::navigateToBreadcrumb,
                    onConfirm = viewModel.destinationPicker::confirm,
                    onDismiss = viewModel.destinationPicker::dismiss,
                ),
        )
    }

    val extractDestination = uiState.extractDestination
    val archive = uiState.fileEntry
    if (extractDestination != null && archive != null) {
        ExtractConflictDialog(
            request = ExtractRequest(archive, replaceOriginal = false),
            parentUri = extractDestination,
            archiveViewModel = archiveViewModel,
            onDismiss = viewModel::dismissExtractDialog,
        )
    }
    ArchiveProgressOverlay(archiveViewModel = archiveViewModel)
}

// A plain Uri has no system picker of its own to fall back on, unlike every other granted-tree
// flow in this app (Browse, Vault's export) which is reached only once at least one folder is
// already granted -- this is the one entry point that can be a user's very first interaction
// with EFM, so it launches the system folder picker itself when nothing has been granted yet.
private fun launchDestinationPicker(
    start: () -> Unit,
    viewModel: ExternalOpenViewModel,
    treePickerLauncher: ActivityResultLauncher<Uri?>,
) {
    start()
    if (!viewModel.hasGrantedTree()) treePickerLauncher.launch(null)
}

@Composable
private fun ExternalOpenSnackbarEffect(
    viewModel: ExternalOpenViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val savedMessage = stringResource(R.string.external_open_saved)
    val failedMessage = stringResource(R.string.operation_failed)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                ExternalOpenEvent.SavedCopy -> snackbarHostState.showSnackbar(savedMessage)
                ExternalOpenEvent.OperationFailed -> snackbarHostState.showSnackbar(failedMessage)
            }
        }
    }
}

// ArchiveViewModel is a plain, generic archive extractor with no idea it's being driven from
// this screen rather than Browse's own selection toolbar -- BrowseScreen has this exact same
// "Failed" event gap today, so this is the one place in this PR that closes it rather than
// carrying it forward into a brand new screen.
@Composable
private fun ArchiveFailureSnackbarEffect(
    archiveViewModel: ArchiveViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val failedMessage = stringResource(R.string.operation_failed)
    LaunchedEffect(Unit) {
        archiveViewModel.events.collect { event ->
            if (event == ArchiveEvent.Failed) snackbarHostState.showSnackbar(failedMessage)
        }
    }
}

@Composable
private fun ExternalOpenContent(
    uiState: ExternalOpenUiState,
    onSaveCopy: () -> Unit,
    onExtract: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.loadFailed) {
        EmptyState(
            icon = Icons.Filled.ErrorOutline,
            title = stringResource(R.string.external_open_load_failed),
            modifier = modifier,
        )
        return
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxSize().padding(32.dp),
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator()
            return@Column
        }
        val entry = uiState.fileEntry ?: return@Column
        if (uiState.isArchive) {
            Icon(painter = painterResource(R.drawable.ic_glyph_archive), contentDescription = null, modifier = Modifier.size(96.dp))
        } else {
            Icon(imageVector = Icons.Filled.InsertDriveFile, contentDescription = null, modifier = Modifier.size(96.dp))
        }
        Text(entry.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 24.dp))
        Text(formatFileSize(entry.size), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        if (uiState.isArchive) {
            Button(onClick = onExtract, modifier = Modifier.fillMaxWidth().padding(top = 32.dp)) {
                Text(stringResource(R.string.action_extract))
            }
            OutlinedButton(onClick = onSaveCopy, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Text(stringResource(R.string.external_open_save_copy))
            }
        } else {
            Button(onClick = onSaveCopy, modifier = Modifier.fillMaxWidth().padding(top = 32.dp)) {
                Text(stringResource(R.string.external_open_save_copy))
            }
        }
    }
}
