package com.efm.filemanager.ui.feature.logs

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.efm.filemanager.R
import com.efm.filemanager.domain.model.DatePreset
import com.efm.filemanager.ui.components.query.QueryMenuSectionHeader
import com.efm.filemanager.ui.components.query.SelectableMenuItem
import com.efm.filemanager.ui.components.query.labelRes

/** Bundled so [LogsFilterMenu] stays under detekt's `LongParameterList` threshold. */
internal data class LogsFilterSelection(
    val priority: LogPriorityFilter,
    val dateRange: DatePreset,
)

@Composable
internal fun LogsFilterMenu(
    expanded: Boolean,
    selected: LogsFilterSelection,
    onSelect: (LogsFilterSelection) -> Unit,
    onDismiss: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        QueryMenuSectionHeader(stringResource(R.string.filter_section_priority))
        LogPriorityFilter.entries.forEach { priority ->
            SelectableMenuItem(priority.labelRes, priority == selected.priority, onDismiss) {
                onSelect(selected.copy(priority = priority))
            }
        }
        HorizontalDivider()
        QueryMenuSectionHeader(stringResource(R.string.filter_section_when))
        DatePreset.entries.forEach { dateRange ->
            SelectableMenuItem(dateRange.labelRes(), dateRange == selected.dateRange, onDismiss) {
                onSelect(selected.copy(dateRange = dateRange))
            }
        }
    }
}
