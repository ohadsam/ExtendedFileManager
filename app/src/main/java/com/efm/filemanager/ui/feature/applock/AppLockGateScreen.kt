package com.efm.filemanager.ui.feature.applock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.efm.filemanager.ui.feature.vault.biometricAvailable
import com.efm.filemanager.ui.feature.vault.showBiometricPrompt

/**
 * The password/biometric gate [com.efm.filemanager.ui.EfmRoot] shows in place of [com.efm.filemanager.ui.EfmApp]
 * while the app-wide lock is enabled and not yet unlocked this session. Always unlock-only here
 * (unlike [com.efm.filemanager.ui.feature.vault.VaultGateBody]'s gate, which doubles as its own
 * first-time setup form) -- setup only ever happens from Settings, since turning the lock on
 * must never itself be the thing a locked user is staring at.
 */
@Composable
fun AppLockGateScreen(viewModel: AppLockViewModel = hiltViewModel()) {
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    var wrongPassword by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event == AppLockEvent.WrongPassword) wrongPassword = true
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.padding(bottom = 16.dp))
            Text(stringResource(R.string.app_lock_unlock_title), style = MaterialTheme.typography.titleMedium)
            AppLockUnlockForm(
                biometricEnabled = biometricEnabled,
                wrongPassword = wrongPassword,
                onPasswordChanged = { wrongPassword = false },
                onUnlock = viewModel::unlockWithPassword,
                onBiometricUnlock = viewModel::unlockWithBiometric,
            )
        }
    }
}

@Composable
private fun AppLockUnlockForm(
    biometricEnabled: Boolean,
    wrongPassword: Boolean,
    onPasswordChanged: () -> Unit,
    onUnlock: (CharArray) -> Unit,
    onBiometricUnlock: () -> Unit,
) {
    var password by remember { mutableStateOf("") }
    val context = LocalContext.current
    val showBiometricOption = biometricEnabled && remember { biometricAvailable(context) }

    OutlinedTextField(
        value = password,
        onValueChange = {
            password = it
            onPasswordChanged()
        },
        label = { Text(stringResource(R.string.app_lock_password_label)) },
        singleLine = true,
        isError = wrongPassword,
        supportingText = { if (wrongPassword) Text(stringResource(R.string.app_lock_wrong_password)) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
    )
    Button(
        onClick = { onUnlock(password.toCharArray()) },
        enabled = password.isNotEmpty(),
        modifier = Modifier.padding(top = 16.dp),
    ) {
        Text(stringResource(R.string.app_lock_unlock_button))
    }
    if (showBiometricOption) {
        AppLockBiometricUnlockButton(onUnlocked = onBiometricUnlock)
    }
}

@Composable
private fun AppLockBiometricUnlockButton(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val promptTitle = stringResource(R.string.app_lock_unlock_title)
    val cancelLabel = stringResource(R.string.close)
    TextButton(
        onClick = {
            val activity = context as? FragmentActivity ?: return@TextButton
            showBiometricPrompt(activity, promptTitle, cancelLabel, onSuccess = onUnlocked, onError = {})
        },
        modifier = Modifier.padding(top = 8.dp),
    ) {
        Text(stringResource(R.string.app_lock_use_biometric))
    }
}
