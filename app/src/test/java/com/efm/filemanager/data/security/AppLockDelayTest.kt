package com.efm.filemanager.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockDelayTest {
    @Test
    fun `zero delay always locks`() {
        assertTrue(isAppLockDelayElapsed(backgroundedAtMs = 1_000L, nowMs = 1_000L, delayMinutes = 0))
    }

    @Test
    fun `negative delay always locks`() {
        assertTrue(isAppLockDelayElapsed(backgroundedAtMs = 1_000L, nowMs = 1_000L, delayMinutes = -1))
    }

    @Test
    fun `stays unlocked just under the delay`() {
        val backgroundedAt = 0L
        val now = 5 * 60_000L - 1
        assertFalse(isAppLockDelayElapsed(backgroundedAt, now, delayMinutes = 5))
    }

    @Test
    fun `locks exactly at the delay`() {
        val backgroundedAt = 0L
        val now = 5 * 60_000L
        assertTrue(isAppLockDelayElapsed(backgroundedAt, now, delayMinutes = 5))
    }

    @Test
    fun `locks well past the delay`() {
        val backgroundedAt = 0L
        val now = 60 * 60_000L
        assertTrue(isAppLockDelayElapsed(backgroundedAt, now, delayMinutes = 5))
    }
}
