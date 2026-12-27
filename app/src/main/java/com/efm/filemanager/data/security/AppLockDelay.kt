package com.efm.filemanager.data.security

private const val MINUTES_TO_MILLIS = 60_000L

/**
 * Whether the whole-app lock should re-engage now, given how long the process has been
 * backgrounded ([backgroundedAtMs], an elapsed-realtime timestamp) -- the inverse sense of
 * [com.efm.filemanager.data.vault.isVaultAutoLockDue]'s [timeoutMinutes]==0: here 0 means
 * "lock immediately" (the original, only behavior), not "never lock".
 */
internal fun isAppLockDelayElapsed(
    backgroundedAtMs: Long,
    nowMs: Long,
    delayMinutes: Int,
): Boolean {
    if (delayMinutes <= 0) return true
    return nowMs - backgroundedAtMs >= delayMinutes * MINUTES_TO_MILLIS
}
