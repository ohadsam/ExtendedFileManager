package com.efm.filemanager.ui.feature.statistics

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.efm.filemanager.R
import com.efm.filemanager.ui.components.query.labelRes
import com.efm.filemanager.ui.feature.browse.formatFileSize

@Composable
internal fun StatisticsExportDialog(
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.statistics_export_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.statistics_export_csv),
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onExportCsv).padding(vertical = 12.dp),
                )
                Text(
                    text = stringResource(R.string.statistics_export_pdf),
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onExportPdf).padding(vertical = 12.dp),
                )
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/**
 * Pre-built here rather than in the ViewModel, same split [com.efm.filemanager.ui.feature.audit.buildAuditExportText]
 * already established -- only this layer has the `Context`/string-resource access needed to
 * localize each label, and the ViewModel's own export methods take the finished rows as-is.
 */
internal fun buildStatisticsExportRows(
    context: Context,
    state: StatisticsUiState,
): List<Pair<String, String>> =
    buildList {
        add(context.getString(R.string.statistics_storage_used_title) to formatFileSize(state.storageStats.totalSize))
        add(context.getString(R.string.statistics_file_count, state.storageStats.totalFileCount) to "")
        state.storageStats.sizeByCategory.entries.sortedByDescending { it.value }.forEach { (category, size) ->
            add(context.getString(category.labelRes()) to formatFileSize(size))
        }
        state.storageStats.largestFiles.forEachIndexed { index, file ->
            add("${context.getString(R.string.statistics_largest_files_title)} #${index + 1}: ${file.name}" to formatFileSize(file.size))
        }
        add(context.getString(R.string.statistics_duplicate_groups) to state.duplicatesSummary.groupCount.toString())
        add(context.getString(R.string.statistics_reclaimable_space) to formatFileSize(state.duplicatesSummary.reclaimableBytes))
        add(context.getString(R.string.statistics_advisor_title) to state.advisorFlaggedCount.toString())
        add(context.getString(R.string.statistics_operations_title) to state.totalOperationsCount.toString())
    }
