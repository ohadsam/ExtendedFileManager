package com.efm.filemanager.ui.feature.applock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efm.filemanager.data.prefs.PreferencesRepository
import com.efm.filemanager.data.security.AppLockRepository
import com.efm.filemanager.data.security.AppLockState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

sealed interface AppLockEvent {
    data object WrongPassword : AppLockEvent

    data object PasswordsDoNotMatch : AppLockEvent
}

/**
 * Backs both the full-screen gate ([AppLockGateScreen], one Activity-scoped instance held by
 * [com.efm.filemanager.ui.EfmRoot] for the whole process) and
 * Settings' own management section (a second, screen-scoped instance) -- both talk to the same
 * [AppLockRepository]/[AppLockState] singletons, so either one setting a new password or
 * disabling the lock is immediately visible to the other, same split [com.efm.filemanager.ui.feature.vault.VaultViewModel]
 * already uses for the Vault's gate vs. its own biometric-toggle menu.
 */
@HiltViewModel
class AppLockViewModel
    @Inject
    constructor(
        private val appLockRepository: AppLockRepository,
        private val appLockState: AppLockState,
        private val preferencesRepository: PreferencesRepository,
    ) : ViewModel() {
        val isEnabled: StateFlow<Boolean> = appLockRepository.isEnabledFlow
        val isUnlocked: StateFlow<Boolean> = appLockState.isUnlocked

        private val _biometricEnabled = MutableStateFlow(appLockRepository.biometricEnabled)
        val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

        val delayMinutes: StateFlow<Int> =
            preferencesRepository.appLockDelayMinutes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

        private val _events = MutableSharedFlow<AppLockEvent>()
        val events: SharedFlow<AppLockEvent> = _events.asSharedFlow()

        fun setBiometricEnabled(enabled: Boolean) {
            appLockRepository.biometricEnabled = enabled
            _biometricEnabled.value = enabled
        }

        fun setPassword(
            password: CharArray,
            confirmPassword: CharArray,
        ) {
            if (!password.contentEquals(confirmPassword)) {
                viewModelScope.launch { _events.emit(AppLockEvent.PasswordsDoNotMatch) }
                return
            }
            viewModelScope.launch {
                appLockRepository.setPassword(password)
                appLockState.markUnlocked()
            }
        }

        fun changePassword(
            currentPassword: CharArray,
            newPassword: CharArray,
            confirmNewPassword: CharArray,
        ) {
            if (!newPassword.contentEquals(confirmNewPassword)) {
                viewModelScope.launch { _events.emit(AppLockEvent.PasswordsDoNotMatch) }
                return
            }
            viewModelScope.launch {
                if (appLockRepository.verifyPassword(currentPassword)) {
                    appLockRepository.setPassword(newPassword)
                } else {
                    _events.emit(AppLockEvent.WrongPassword)
                }
            }
        }

        fun disableWithPassword(currentPassword: CharArray) {
            viewModelScope.launch {
                if (appLockRepository.verifyPassword(currentPassword)) {
                    appLockRepository.disable()
                    _biometricEnabled.value = false
                } else {
                    _events.emit(AppLockEvent.WrongPassword)
                }
            }
        }

        fun unlockWithPassword(password: CharArray) {
            viewModelScope.launch {
                if (appLockRepository.verifyPassword(password)) {
                    appLockState.markUnlocked()
                } else {
                    _events.emit(AppLockEvent.WrongPassword)
                }
            }
        }

        /** The OS already authenticated the user via [androidx.biometric.BiometricPrompt] -- no password check needed here. */
        fun unlockWithBiometric() = appLockState.markUnlocked()

        fun setDelayMinutes(minutes: Int) {
            viewModelScope.launch { preferencesRepository.setAppLockDelayMinutes(minutes) }
        }

        /** Call on every backgrounding ([androidx.lifecycle.DefaultLifecycleObserver.onStop]). */
        fun onBackgrounded() {
            appLockState.recordBackgrounded()
            if (delayMinutes.value <= 0) appLockState.lock()
        }

        /** Call on every foreground resume ([androidx.lifecycle.DefaultLifecycleObserver.onStart]). */
        fun checkLockAfterDelay() = appLockState.lockIfDelayElapsed(delayMinutes.value)
    }
