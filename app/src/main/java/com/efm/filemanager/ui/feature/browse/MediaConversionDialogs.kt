package com.efm.filemanager.ui.feature.browse

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efm.filemanager.domain.model.FileCategory
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.domain.model.category
import com.efm.filemanager.ui.components.MediaConversionProgressDialog

@Composable
internal fun MediaConversionProgressOverlay(mediaConversionViewModel: MediaConversionViewModel) {
    val state by mediaConversionViewModel.uiState.collectAsStateWithLifecycle()
    if (state.isRunning) {
        MediaConversionProgressDialog(progress = state.progress, onCancel = mediaConversionViewModel::cancel)
    }
}

internal fun buildMediaConversionBarActions(
    selectedEntries: List<FileEntry>,
    parentUri: Uri?,
    onConvert: (FileEntry, Uri) -> Unit,
    onExtractAudio: (FileEntry, Uri) -> Unit,
): MediaConversionBarActions {
    val entry = selectedEntries.singleOrNull()
    return MediaConversionBarActions(
        onConvert = { if (entry != null && parentUri != null) onConvert(entry, parentUri) },
        onExtractAudio = { if (entry != null && parentUri != null) onExtractAudio(entry, parentUri) },
    )
}

internal fun canConvert(selectedEntries: List<FileEntry>): Boolean {
    val category = selectedEntries.singleOrNull()?.category()
    return category == FileCategory.VIDEO || category == FileCategory.AUDIO
}

internal fun canExtractAudio(selectedEntries: List<FileEntry>): Boolean = selectedEntries.singleOrNull()?.category() == FileCategory.VIDEO
