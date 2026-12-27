package com.efm.filemanager.ui.feature.audit

import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.efm.filemanager.R
import com.efm.filemanager.data.audit.AuditAction
import com.efm.filemanager.domain.model.DatePreset
import com.efm.filemanager.ui.components.query.QueryMenuSectionHeader
import com.efm.filemanager.ui.components.query.SelectableMenuItem
import com.efm.filemanager.ui.components.query.labelRes

/** Bundled so [AuditFilterMenu] stays under detekt's `LongParameterList` threshold. */
internal data class AuditFilterSelection(
    val status: AuditFilter,
    val dateRange: DatePreset,
    val action: AuditAction?,
)

@Composable
internal fun AuditFilterMenu(
    expanded: Boolean,
    selected: AuditFilterSelection,
    onSelect: (AuditFilterSelection) -> Unit,
    onDismiss: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        QueryMenuSectionHeader(stringResource(R.string.filter_section_status))
        AuditFilter.entries.forEach { status ->
            SelectableMenuItem(status.labelRes, status == selected.status, onDismiss) {
                onSelect(selected.copy(status = status))
            }
        }
        HorizontalDivider()
        QueryMenuSectionHeader(stringResource(R.string.filter_section_when))
        DatePreset.entries.forEach { dateRange ->
            SelectableMenuItem(dateRange.labelRes(), dateRange == selected.dateRange, onDismiss) {
                onSelect(selected.copy(dateRange = dateRange))
            }
        }
        HorizontalDivider()
        QueryMenuSectionHeader(stringResource(R.string.audit_filter_section_action))
        SelectableMenuItem(R.string.audit_action_all, selected.action == null, onDismiss) {
            onSelect(selected.copy(action = null))
        }
        AuditAction.entries.forEach { action ->
            SelectableMenuItem(action.labelRes(), action == selected.action, onDismiss) {
                onSelect(selected.copy(action = action))
            }
        }
    }
}
