package com.efm.filemanager.data.security

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Whether the app-wide lock has been passed this app process -- in-memory only, same
 * "unlocked for this session" pattern as [com.efm.filemanager.data.vault.VaultUnlockState].
 * Unlike Vault's own gate (only reset by process death, since it's fine to leave the Vault
 * screen and come back without re-prompting), the app-wide gate also re-locks whenever the
 * whole process has spent long enough in the background -- [recordBackgrounded]/[lockIfDelayElapsed]
 * -- immediately by default (Settings' own "Lock after backgrounding" delay, 0 minutes),
 * matching the original, only behavior before that setting existed.
 */
@Singleton
class AppLockState
    @Inject
    constructor() {
        private val _isUnlocked = MutableStateFlow(false)
        val isUnlocked: StateFlow<Boolean> = _isUnlocked

        private var backgroundedAtMs: Long? = null

        fun markUnlocked() {
            _isUnlocked.value = true
        }

        fun lock() {
            _isUnlocked.value = false
        }

        fun recordBackgrounded() {
            backgroundedAtMs = SystemClock.elapsedRealtime()
        }

        /** Called on every foreground resume -- locks (and clears the timestamp) only once [delayMinutes] has actually passed. */
        fun lockIfDelayElapsed(delayMinutes: Int) {
            val backgroundedAt = backgroundedAtMs ?: return
            if (isAppLockDelayElapsed(backgroundedAt, SystemClock.elapsedRealtime(), delayMinutes)) {
                lock()
                backgroundedAtMs = null
            }
        }
    }
