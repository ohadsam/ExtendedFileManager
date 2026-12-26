package com.efm.filemanager.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.efm.filemanager.R

/**
 * [Transformer][androidx.media3.transformer.Transformer] only reports progress once it has
 * finished analyzing the input, so 0% is shown as an indeterminate spinner rather than a
 * misleadingly-stuck determinate bar.
 */
@Composable
fun MediaConversionProgressDialog(
    progress: Int,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.convert_progress_title)) },
        text = {
            Column {
                if (progress > 0) {
                    val fraction = progress / PERCENT_SCALE
                    CircularProgressIndicator(progress = { fraction }, modifier = Modifier.padding(bottom = 12.dp))
                    Text(stringResource(R.string.convert_progress_percent, progress))
                } else {
                    CircularProgressIndicator(modifier = Modifier.padding(bottom = 12.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.convert_progress_cancel)) }
        },
    )
}

private const val PERCENT_SCALE = 100f
