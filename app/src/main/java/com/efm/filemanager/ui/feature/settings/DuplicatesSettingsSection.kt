package com.efm.filemanager.ui.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.efm.filemanager.R

@Composable
internal fun DuplicatesSettingsSection(
    settings: DuplicatesSettingsState,
    onAutoScanEnabledChange: (Boolean) -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.duplicates_settings_section))
        SwitchRow(
            label = stringResource(R.string.duplicates_settings_auto_scan),
            checked = settings.autoScanEnabled,
            onCheckedChange = onAutoScanEnabledChange,
        )
    }
}
