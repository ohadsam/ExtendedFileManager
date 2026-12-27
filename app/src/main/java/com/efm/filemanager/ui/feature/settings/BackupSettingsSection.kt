package com.efm.filemanager.ui.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.efm.filemanager.R

private const val SETTINGS_BACKUP_FILE_NAME = "efm_settings_backup.txt"

/** Bundled so [SettingsScreen] can hand both launchers to [SettingsBodyActions] in one line. */
internal data class BackupLaunchers(
    val onExport: () -> Unit,
    val onImport: () -> Unit,
)

@Composable
internal fun rememberBackupLaunchers(viewModel: SettingsViewModel): BackupLaunchers {
    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            if (uri != null) viewModel.exportBackup(uri)
        }
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.importBackup(uri)
        }
    return BackupLaunchers(
        onExport = { exportLauncher.launch(SETTINGS_BACKUP_FILE_NAME) },
        onImport = { importLauncher.launch(arrayOf("text/plain")) },
    )
}

@Composable
internal fun SettingsSnackbarEffect(
    viewModel: SettingsViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val exportedMessage = stringResource(R.string.settings_backup_exported)
    val importedMessage = stringResource(R.string.settings_backup_imported)
    val importFailedMessage = stringResource(R.string.settings_backup_import_failed)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsEvent.BackupExported -> snackbarHostState.showSnackbar(exportedMessage)
                SettingsEvent.BackupImported -> snackbarHostState.showSnackbar(importedMessage)
                SettingsEvent.BackupImportFailed -> snackbarHostState.showSnackbar(importFailedMessage)
            }
        }
    }
}

@Composable
internal fun BackupSettingsSection(
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.backup_section))
        Text(
            text = stringResource(R.string.backup_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Row {
            TextButton(onClick = onExport) { Text(stringResource(R.string.backup_export_action)) }
            TextButton(onClick = onImport) { Text(stringResource(R.string.backup_import_action)) }
        }
    }
}
