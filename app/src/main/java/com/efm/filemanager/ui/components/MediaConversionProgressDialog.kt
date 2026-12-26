package com.efm.filemanager.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.efm.filemanager.R

/** A single file's conversion has no per-entry count to show, unlike [ArchiveProgressDialog]. */
@Composable
fun MediaConversionProgressDialog(onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.convert_progress_title)) },
        text = { CircularProgressIndicator() },
        confirmButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.convert_progress_cancel)) }
        },
    )
}
