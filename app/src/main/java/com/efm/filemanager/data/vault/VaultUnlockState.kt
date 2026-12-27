package com.efm.filemanager.data.vault

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Whether the vault's password/biometric gate has been passed this app process -- a plain
 * in-memory flag, never persisted, so it resets to locked on process death same as any other
 * "unlocked for this session" app pattern. Leaving the Vault screen and coming back within the
 * same session doesn't re-prompt; a fresh app launch always does. Also tracks the idle-timer's
 * own activity clock ([recordActivity]/[isAutoLockDue]) -- a separate concern from the unlock
 * flag itself, but naturally owned by the same process-wide singleton.
 */
@Singleton
class VaultUnlockState
    @Inject
    constructor() {
        private val _isUnlocked = MutableStateFlow(false)
        val isUnlocked: StateFlow<Boolean> = _isUnlocked

        private var lastActivityAtMs: Long = SystemClock.elapsedRealtime()

        fun markUnlocked() {
            _isUnlocked.value = true
            recordActivity()
        }

        fun lock() {
            _isUnlocked.value = false
        }

        fun recordActivity() {
            lastActivityAtMs = SystemClock.elapsedRealtime()
        }

        fun isAutoLockDue(timeoutMinutes: Int): Boolean =
            isVaultAutoLockDue(lastActivityAtMs = lastActivityAtMs, nowMs = SystemClock.elapsedRealtime(), timeoutMinutes = timeoutMinutes)
    }
