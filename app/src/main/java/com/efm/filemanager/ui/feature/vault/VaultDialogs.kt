package com.efm.filemanager.ui.feature.vault

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.efm.filemanager.R
import com.efm.filemanager.ui.components.ConfirmDangerousActionDialog

private val VAULT_AUTO_LOCK_PRESETS_MINUTES = listOf(0, 1, 5, 15, 30)

@Composable
internal fun VaultRemoveConfirmDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDangerousActionDialog(
        title = stringResource(R.string.vault_remove_confirm_title),
        message = stringResource(R.string.vault_remove_confirm_message, count),
        confirmLabel = stringResource(R.string.vault_remove_confirm_button),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun VaultAutoLockDialog(
    selectedMinutes: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.vault_auto_lock_dialog_title)) },
        text = {
            Column {
                VAULT_AUTO_LOCK_PRESETS_MINUTES.forEach { minutes ->
                    val label =
                        if (minutes ==
                            0
                        ) {
                            stringResource(R.string.vault_auto_lock_never)
                        } else {
                            stringResource(R.string.vault_auto_lock_minutes, minutes)
                        }
                    VaultAutoLockRow(label = label, selected = selectedMinutes == minutes, onClick = { onSelect(minutes) })
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun VaultAutoLockRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label)
    }
}

@Composable
internal fun VaultSnackbarEffect(
    viewModel: VaultViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val wrongPasswordMessage = stringResource(R.string.vault_wrong_password)
    val passwordsDontMatchMessage = stringResource(R.string.vault_passwords_dont_match)
    val operationFailedMessage = stringResource(R.string.operation_failed)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                VaultEvent.WrongPassword -> snackbarHostState.showSnackbar(wrongPasswordMessage)
                VaultEvent.PasswordsDoNotMatch -> snackbarHostState.showSnackbar(passwordsDontMatchMessage)
                VaultEvent.OperationFailed -> snackbarHostState.showSnackbar(operationFailedMessage)
            }
        }
    }
}
