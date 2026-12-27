package com.efm.filemanager.ui.feature.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efm.filemanager.data.documenttree.DocumentTreeAccessManager
import com.efm.filemanager.data.documenttree.DocumentTreeRepository
import com.efm.filemanager.data.prefs.PreferencesRepository
import com.efm.filemanager.data.vault.VaultAuthRepository
import com.efm.filemanager.data.vault.VaultRepository
import com.efm.filemanager.data.vault.VaultUnlockState
import com.efm.filemanager.domain.model.VaultEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L
private const val DEFAULT_AUTO_LOCK_MINUTES = 5

sealed interface VaultEvent {
    data object WrongPassword : VaultEvent

    data object PasswordsDoNotMatch : VaultEvent

    data object OperationFailed : VaultEvent
}

@HiltViewModel
class VaultViewModel
    @Inject
    constructor(
        private val vaultAuthRepository: VaultAuthRepository,
        private val vaultRepository: VaultRepository,
        private val vaultUnlockState: VaultUnlockState,
        private val preferencesRepository: PreferencesRepository,
        documentTreeAccessManager: DocumentTreeAccessManager,
        documentTreeRepository: DocumentTreeRepository,
    ) : ViewModel() {
        val isUnlocked: StateFlow<Boolean> = vaultUnlockState.isUnlocked

        private val allEntries =
            vaultRepository.observeEntries().stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

        val hasEntries: StateFlow<Boolean> =
            allEntries.map { it.isNotEmpty() }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

        private val _searchQuery = MutableStateFlow("")
        val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

        val entries: StateFlow<List<VaultEntry>> =
            combine(allEntries, _searchQuery) { all, query ->
                if (query.isBlank()) all else all.filter { it.name.contains(query, ignoreCase = true) }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

        val autoLockMinutes: StateFlow<Int> =
            preferencesRepository.vaultAutoLockMinutes.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                DEFAULT_AUTO_LOCK_MINUTES,
            )

        val isPasswordSet: Boolean get() = vaultAuthRepository.isPasswordSet()

        private val _biometricEnabled = MutableStateFlow(vaultAuthRepository.biometricEnabled)
        val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

        fun setBiometricEnabled(enabled: Boolean) {
            vaultAuthRepository.biometricEnabled = enabled
            _biometricEnabled.value = enabled
        }

        private val _events = MutableSharedFlow<VaultEvent>()
        val events: SharedFlow<VaultEvent> = _events.asSharedFlow()

        val exportPicker =
            VaultExportPickerController(
                scope = viewModelScope,
                documentTreeAccessManager = documentTreeAccessManager,
                documentTreeRepository = documentTreeRepository,
                vaultRepository = vaultRepository,
                onOperationFailed = { _events.emit(VaultEvent.OperationFailed) },
            )

        fun setPassword(
            password: CharArray,
            confirmPassword: CharArray,
        ) {
            if (!password.contentEquals(confirmPassword)) {
                viewModelScope.launch { _events.emit(VaultEvent.PasswordsDoNotMatch) }
                return
            }
            viewModelScope.launch {
                vaultAuthRepository.setPassword(password)
                vaultUnlockState.markUnlocked()
            }
        }

        fun unlockWithPassword(password: CharArray) {
            viewModelScope.launch {
                if (vaultAuthRepository.verifyPassword(password)) {
                    vaultUnlockState.markUnlocked()
                } else {
                    _events.emit(VaultEvent.WrongPassword)
                }
            }
        }

        /** The OS already authenticated the user via [androidx.biometric.BiometricPrompt] -- no password check needed here. */
        fun unlockWithBiometric() = vaultUnlockState.markUnlocked()

        fun lock() = vaultUnlockState.lock()

        fun removeEntries(ids: List<Long>) {
            viewModelScope.launch {
                val results = ids.map { id -> vaultRepository.removeFromVault(id) }
                if (results.any { it.isFailure }) _events.emit(VaultEvent.OperationFailed)
            }
        }

        fun setSearchQuery(query: String) {
            _searchQuery.value = query
        }

        fun setAutoLockMinutes(minutes: Int) {
            viewModelScope.launch { preferencesRepository.setVaultAutoLockMinutes(minutes) }
        }

        /** Bumps the idle timer's activity clock -- called on every touch while Vault is open. */
        fun recordActivity() = vaultUnlockState.recordActivity()

        /** Locks now if [autoLockMinutes] worth of inactivity has passed since the last [recordActivity]. */
        fun checkAutoLock() {
            if (vaultUnlockState.isAutoLockDue(autoLockMinutes.value)) vaultUnlockState.lock()
        }
    }
