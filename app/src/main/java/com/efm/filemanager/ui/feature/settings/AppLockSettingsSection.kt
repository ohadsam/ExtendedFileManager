package com.efm.filemanager.ui.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efm.filemanager.R
import com.efm.filemanager.ui.feature.applock.AppLockEvent
import com.efm.filemanager.ui.feature.applock.AppLockViewModel
import com.efm.filemanager.ui.feature.vault.biometricAvailable
import com.efm.filemanager.ui.feature.vault.showBiometricPrompt

private val APP_LOCK_DELAY_PRESETS_MINUTES = listOf(0, 1, 5, 15, 30)

private enum class AppLockDialog {
    SETUP,
    CHANGE_PASSWORD,
    CONFIRM_DISABLE,
    DELAY,
}

/** Settings' management UI for the whole-app PIN/biometric lock -- see [AppLockViewModel]. */
@Composable
internal fun AppLockSettingsSection(
    snackbarHostState: SnackbarHostState,
    viewModel: AppLockViewModel = hiltViewModel(),
) {
    val isEnabled by viewModel.isEnabled.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val delayMinutes by viewModel.delayMinutes.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var dialog by remember { mutableStateOf<AppLockDialog?>(null) }

    AppLockSnackbarEffect(viewModel, snackbarHostState)

    Column {
        SectionHeader(title = stringResource(R.string.app_lock_section))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Text(stringResource(R.string.app_lock_enable), modifier = Modifier.weight(1f))
            Switch(
                checked = isEnabled,
                onCheckedChange = { wantEnabled -> dialog = if (wantEnabled) AppLockDialog.SETUP else AppLockDialog.CONFIRM_DISABLE },
            )
        }
        if (isEnabled) {
            TextButton(onClick = { dialog = AppLockDialog.CHANGE_PASSWORD }) {
                Text(stringResource(R.string.app_lock_change_password))
            }
            if (biometricAvailable(context)) {
                AppLockBiometricRow(biometricEnabled = biometricEnabled, onSetBiometricEnabled = viewModel::setBiometricEnabled)
            }
            TextButton(onClick = { dialog = AppLockDialog.DELAY }) {
                Text(stringResource(R.string.app_lock_delay_action))
            }
        }
    }

    when (dialog) {
        AppLockDialog.SETUP -> {
            AppLockSetupDialog(onConfirm = viewModel::setPassword, onDismiss = { dialog = null })
        }

        AppLockDialog.CHANGE_PASSWORD -> {
            AppLockChangePasswordDialog(onConfirm = viewModel::changePassword, onDismiss = { dialog = null })
        }

        AppLockDialog.CONFIRM_DISABLE -> {
            AppLockDisableDialog(onConfirm = viewModel::disableWithPassword, onDismiss = { dialog = null })
        }

        AppLockDialog.DELAY -> {
            AppLockDelayDialog(
                selectedMinutes = delayMinutes,
                onSelect = { minutes ->
                    viewModel.setDelayMinutes(minutes)
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
        }

        null -> {
            Unit
        }
    }
}

@Composable
private fun AppLockDelayDialog(
    selectedMinutes: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_lock_delay_dialog_title)) },
        text = {
            Column {
                APP_LOCK_DELAY_PRESETS_MINUTES.forEach { minutes ->
                    val label =
                        if (minutes == 0) {
                            stringResource(R.string.app_lock_delay_immediately)
                        } else {
                            stringResource(R.string.app_lock_delay_minutes, minutes)
                        }
                    AppLockDelayRow(label = label, selected = selectedMinutes == minutes, onClick = { onSelect(minutes) })
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun AppLockDelayRow(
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
private fun AppLockBiometricRow(
    biometricEnabled: Boolean,
    onSetBiometricEnabled: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val promptTitle = stringResource(R.string.app_lock_enable_biometric)
    val cancelLabel = stringResource(R.string.close)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Text(stringResource(R.string.app_lock_use_biometric), modifier = Modifier.weight(1f))
        Switch(
            checked = biometricEnabled,
            onCheckedChange = { wantEnabled ->
                // Disabling never needs a fresh check; enabling does, to confirm it's really you.
                if (!wantEnabled) {
                    onSetBiometricEnabled(false)
                } else {
                    val activity = context as? FragmentActivity ?: return@Switch
                    showBiometricPrompt(activity, promptTitle, cancelLabel, onSuccess = { onSetBiometricEnabled(true) }, onError = {})
                }
            },
        )
    }
}

@Composable
private fun AppLockSetupDialog(
    onConfirm: (CharArray, CharArray) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_lock_setup_title)) },
        text = {
            Column {
                Text(stringResource(R.string.app_lock_setup_body))
                AppLockPasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.app_lock_password_label),
                    modifier = Modifier.padding(top = 12.dp),
                )
                AppLockPasswordField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = stringResource(R.string.app_lock_confirm_password_label),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(password.toCharArray(), confirmPassword.toCharArray())
                    onDismiss()
                },
                enabled = password.isNotEmpty() && confirmPassword.isNotEmpty(),
            ) {
                Text(stringResource(R.string.app_lock_setup_button))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun AppLockChangePasswordDialog(
    onConfirm: (CharArray, CharArray, CharArray) -> Unit,
    onDismiss: () -> Unit,
) {
    var current by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmNew by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_lock_change_password)) },
        text = {
            Column {
                AppLockPasswordField(
                    value = current,
                    onValueChange = { current = it },
                    label = stringResource(R.string.app_lock_current_password_label),
                )
                AppLockPasswordField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = stringResource(R.string.app_lock_new_password_label),
                    modifier = Modifier.padding(top = 8.dp),
                )
                AppLockPasswordField(
                    value = confirmNew,
                    onValueChange = { confirmNew = it },
                    label = stringResource(R.string.app_lock_confirm_password_label),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(current.toCharArray(), newPassword.toCharArray(), confirmNew.toCharArray())
                    onDismiss()
                },
                enabled = current.isNotEmpty() && newPassword.isNotEmpty() && confirmNew.isNotEmpty(),
            ) {
                Text(stringResource(R.string.app_lock_change_password_button))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun AppLockDisableDialog(
    onConfirm: (CharArray) -> Unit,
    onDismiss: () -> Unit,
) {
    var current by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_lock_disable_title)) },
        text = {
            Column {
                Text(stringResource(R.string.app_lock_disable_body))
                AppLockPasswordField(
                    value = current,
                    onValueChange = { current = it },
                    label = stringResource(R.string.app_lock_current_password_label),
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(current.toCharArray())
                    onDismiss()
                },
                enabled = current.isNotEmpty(),
            ) {
                Text(stringResource(R.string.app_lock_disable_button))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun AppLockPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun AppLockSnackbarEffect(
    viewModel: AppLockViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val wrongPasswordMessage = stringResource(R.string.app_lock_wrong_password)
    val passwordsDontMatchMessage = stringResource(R.string.app_lock_passwords_dont_match)
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                AppLockEvent.WrongPassword -> snackbarHostState.showSnackbar(wrongPasswordMessage)
                AppLockEvent.PasswordsDoNotMatch -> snackbarHostState.showSnackbar(passwordsDontMatchMessage)
            }
        }
    }
}
