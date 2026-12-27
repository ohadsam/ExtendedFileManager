package com.efm.filemanager.data.vault

private const val MINUTES_TO_MILLIS = 60_000L

/**
 * Whether Vault's idle timer should lock now, given how long it's been since [lastActivityAtMs]
 * (an elapsed-realtime timestamp, bumped on every touch while Vault is open) -- 0 or negative
 * [timeoutMinutes] means the idle timer is off, matching the preset list's own "Never" option.
 */
internal fun isVaultAutoLockDue(
    lastActivityAtMs: Long,
    nowMs: Long,
    timeoutMinutes: Int,
): Boolean {
    if (timeoutMinutes <= 0) return false
    return nowMs - lastActivityAtMs >= timeoutMinutes * MINUTES_TO_MILLIS
}
