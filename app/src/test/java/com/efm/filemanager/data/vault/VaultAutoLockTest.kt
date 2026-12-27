package com.efm.filemanager.data.vault

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultAutoLockTest {
    @Test
    fun `a zero timeout never locks`() {
        assertFalse(isVaultAutoLockDue(lastActivityAtMs = 0L, nowMs = 1_000_000_000L, timeoutMinutes = 0))
    }

    @Test
    fun `a negative timeout never locks`() {
        assertFalse(isVaultAutoLockDue(lastActivityAtMs = 0L, nowMs = 1_000_000_000L, timeoutMinutes = -1))
    }

    @Test
    fun `stays unlocked before the timeout elapses`() {
        val lastActivity = 0L
        val justUnder = 4 * 60_000L - 1
        assertFalse(isVaultAutoLockDue(lastActivityAtMs = lastActivity, nowMs = lastActivity + justUnder, timeoutMinutes = 4))
    }

    @Test
    fun `locks once the timeout has fully elapsed`() {
        val lastActivity = 0L
        val exactly = 5 * 60_000L
        assertTrue(isVaultAutoLockDue(lastActivityAtMs = lastActivity, nowMs = lastActivity + exactly, timeoutMinutes = 5))
    }

    @Test
    fun `locks well past the timeout too`() {
        val lastActivity = 0L
        val wayPast = 30 * 60_000L
        assertTrue(isVaultAutoLockDue(lastActivityAtMs = lastActivity, nowMs = lastActivity + wayPast, timeoutMinutes = 5))
    }
}
