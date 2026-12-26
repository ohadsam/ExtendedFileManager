package com.efm.filemanager.ui.feature.browse

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efm.filemanager.R
import com.efm.filemanager.data.archive.ArchiveFormat
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.ui.components.ArchiveProgressDialog
import com.efm.filemanager.ui.components.ConflictPolicyDialog
import com.efm.filemanager.ui.components.SegmentedOption
import com.efm.filemanager.ui.components.SegmentedOptionRow

private const val DEFAULT_ARCHIVE_BASE_NAME = "Archive"

// A dedicated dialog rather than the shared TextInputDialog: this is the only caller that needs
// a format picker alongside the name field, and bolting that onto the shared component would
// push it past detekt's parameter-count limit for every other, simpler caller too.
@Composable
internal fun CompressDialog(
    onDismiss: () -> Unit,
    archiveViewModel: ArchiveViewModel,
    selectedEntries: List<FileEntry>,
    parentUri: Uri,
) {
    var name by remember { mutableStateOf(DEFAULT_ARCHIVE_BASE_NAME) }
    var format by remember { mutableStateOf(ArchiveFormat.ZIP) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.compress_title)) },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true)
                SegmentedOptionRow(
                    options = ArchiveFormat.compressible.map { option -> SegmentedOption(option, option.extension.uppercase()) },
                    selected = format,
                    onSelect = { format = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    archiveViewModel.compress(selectedEntries, parentUri, ensureExtension(name, format), format)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
            ) {
                Text(stringResource(R.string.compress_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
    )
}

@Composable
internal fun ExtractConflictDialog(
    request: ExtractRequest,
    parentUri: Uri,
    archiveViewModel: ArchiveViewModel,
    onDismiss: () -> Unit,
) {
    ConflictPolicyDialog(
        showReplaceWarning = request.replaceOriginal,
        onConfirm = { policy ->
            archiveViewModel.extract(request.archive, parentUri, policy, request.replaceOriginal)
            onDismiss()
        },
        onDismiss = onDismiss,
    )
}

@Composable
internal fun ArchiveProgressOverlay(archiveViewModel: ArchiveViewModel) {
    val state by archiveViewModel.uiState.collectAsStateWithLifecycle()
    if (state.isRunning) {
        ArchiveProgressDialog(
            isCompressing = state.isCompressing,
            processedCount = state.processedCount,
            onCancel = archiveViewModel::cancel,
        )
    }
}

@Composable
internal fun ArchiveDialogsSection(
    request: ArchiveDialogRequest?,
    parentUri: Uri?,
    archiveViewModel: ArchiveViewModel,
    selectedEntries: List<FileEntry>,
    onFinished: () -> Unit,
) {
    if (parentUri != null) {
        when (request) {
            ArchiveDialogRequest.Compress -> {
                CompressDialog(
                    onDismiss = onFinished,
                    archiveViewModel = archiveViewModel,
                    selectedEntries = selectedEntries,
                    parentUri = parentUri,
                )
            }

            is ArchiveDialogRequest.Extract -> {
                ExtractConflictDialog(
                    request = request.request,
                    parentUri = parentUri,
                    archiveViewModel = archiveViewModel,
                    onDismiss = onFinished,
                )
            }

            null -> {
                Unit
            }
        }
    }
    ArchiveProgressOverlay(archiveViewModel = archiveViewModel)
}

internal fun buildArchiveBarActions(
    selectedEntries: List<FileEntry>,
    onRequest: (ArchiveDialogRequest) -> Unit,
): ArchiveBarActions =
    buildArchiveActions(
        onCompressRequested = { onRequest(ArchiveDialogRequest.Compress) },
        onExtractRequested = { replace ->
            selectedEntries.firstOrNull()?.let { archive ->
                onRequest(ArchiveDialogRequest.Extract(ExtractRequest(archive, replace)))
            }
        },
    )

internal fun buildSelectionBarState(
    selectedUris: List<Uri>,
    selectedEntries: List<FileEntry>,
    selectionActions: SelectionBarActions,
    archiveActions: ArchiveBarActions,
    mediaActions: MediaConversionBarActions,
): SelectionBarState =
    SelectionBarState(
        selectedCount = selectedUris.size,
        canExtract = selectedEntries.singleOrNull()?.name?.let { ArchiveFormat.fromFileName(it) != null } == true,
        canConvert = canConvert(selectedEntries),
        canExtractAudio = canExtractAudio(selectedEntries),
        actions = selectionActions,
        archiveActions = archiveActions,
        mediaActions = mediaActions,
    )

internal fun ensureExtension(
    name: String,
    format: ArchiveFormat,
): String {
    val withoutKnownExtension = ArchiveFormat.fromFileName(name)?.let { name.substringBeforeLast('.') } ?: name
    return "$withoutKnownExtension.${format.extension}"
}
