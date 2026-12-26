package com.efm.filemanager.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efm.filemanager.domain.model.AppearanceMode
import com.efm.filemanager.ui.feature.applock.AppLockGateScreen
import com.efm.filemanager.ui.feature.applock.AppLockViewModel
import com.efm.filemanager.ui.theme.ExtendedFileManagerTheme

@Composable
fun EfmRoot(
    initialDestinationRoute: String? = null,
    viewModel: AppThemeViewModel = hiltViewModel(),
    appLockViewModel: AppLockViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val darkTheme =
        when (uiState.appearanceMode) {
            AppearanceMode.LIGHT -> false
            AppearanceMode.DARK -> true
            AppearanceMode.SYSTEM -> isSystemInDarkTheme()
        }
    val appLockEnabled by appLockViewModel.isEnabled.collectAsStateWithLifecycle()
    val appLockUnlocked by appLockViewModel.isUnlocked.collectAsStateWithLifecycle()

    // Backgrounding the whole process re-locks (unlike Vault's own gate, which only resets on
    // process death) -- a PIN/biometric gate that stays open across an app-switch isn't one.
    DisposableEffect(appLockViewModel) {
        val observer =
            object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) = appLockViewModel.lockNow()
            }
        ProcessLifecycleOwner.get().lifecycle.addObserver(observer)
        onDispose { ProcessLifecycleOwner.get().lifecycle.removeObserver(observer) }
    }

    ExtendedFileManagerTheme(darkTheme = darkTheme, dynamicColor = uiState.dynamicColorEnabled) {
        if (appLockEnabled && !appLockUnlocked) {
            AppLockGateScreen(viewModel = appLockViewModel)
        } else {
            EfmApp(initialDestinationRoute = initialDestinationRoute)
        }
    }
}
