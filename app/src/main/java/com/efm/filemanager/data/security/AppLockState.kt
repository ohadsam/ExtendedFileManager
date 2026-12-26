package com.efm.filemanager.data.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Whether the app-wide lock has been passed this app process -- in-memory only, same
 * "unlocked for this session" pattern as [com.efm.filemanager.data.vault.VaultUnlockState].
 * Unlike Vault's own gate (only reset by process death, since it's fine to leave the Vault
 * screen and come back without re-prompting), the app-wide gate also calls [lock] whenever
 * the whole process goes to the background, so switching away and back always re-prompts.
 */
@Singleton
class AppLockState
    @Inject
    constructor() {
        private val _isUnlocked = MutableStateFlow(false)
        val isUnlocked: StateFlow<Boolean> = _isUnlocked

        fun markUnlocked() {
            _isUnlocked.value = true
        }

        fun lock() {
            _isUnlocked.value = false
        }
    }
