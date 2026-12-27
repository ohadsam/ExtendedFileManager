package com.efm.filemanager.data.prefs

import com.efm.filemanager.domain.model.AppearanceMode
import com.efm.filemanager.domain.model.ViewMode

/**
 * Settings' own backup/restore snapshot -- deliberately only the user-facing preferences Settings
 * itself exposes, never security state (App Lock's password/enabled flag stay in their own
 * encrypted store, never written to a plain-text file) and never ephemeral/internal bookkeeping
 * (recent searches, change-version counters, granted folder URIs -- a file can't restore SAF
 * access anyway, that always needs the system picker again).
 */
data class SettingsBackup(
    val appearanceMode: AppearanceMode,
    val dynamicColorEnabled: Boolean,
    val viewMode: ViewMode,
    val advisorMinSizeMb: Int,
    val advisorUnusedMonths: Int,
    val stagedReviewDays: Int,
    val runDailyInsights: Boolean,
    val notifyMeEnabled: Boolean,
    val lowStorageThresholdMb: Int,
    val autoDuplicateScanEnabled: Boolean,
    val vaultAutoLockMinutes: Int,
    val appLockDelayMinutes: Int,
)

/** A simple `key=value` text format, one setting per line -- self-describing, unlike Dashboard's positional export. */
internal fun SettingsBackup.serialize(): String =
    listOf(
        "appearanceMode=${appearanceMode.name}",
        "dynamicColorEnabled=$dynamicColorEnabled",
        "viewMode=${viewMode.name}",
        "advisorMinSizeMb=$advisorMinSizeMb",
        "advisorUnusedMonths=$advisorUnusedMonths",
        "stagedReviewDays=$stagedReviewDays",
        "runDailyInsights=$runDailyInsights",
        "notifyMeEnabled=$notifyMeEnabled",
        "lowStorageThresholdMb=$lowStorageThresholdMb",
        "autoDuplicateScanEnabled=$autoDuplicateScanEnabled",
        "vaultAutoLockMinutes=$vaultAutoLockMinutes",
        "appLockDelayMinutes=$appLockDelayMinutes",
    ).joinToString("\n")

/** Null only when the file has no recognizable `key=value` line -- a missing/malformed key otherwise just falls back to its default. */
internal fun parseSettingsBackup(text: String): SettingsBackup? {
    val values =
        text
            .lineSequence()
            .mapNotNull { line -> line.substringBefore('=', "").ifBlank { null }?.let { it to line.substringAfter('=', "") } }
            .toMap()
    if (values.isEmpty()) return null

    fun bool(
        key: String,
        default: Boolean,
    ) = values[key]?.toBooleanStrictOrNull() ?: default

    fun int(
        key: String,
        default: Int,
    ) = values[key]?.toIntOrNull() ?: default

    return SettingsBackup(
        appearanceMode = values["appearanceMode"]?.let { runCatching { AppearanceMode.valueOf(it) }.getOrNull() } ?: AppearanceMode.SYSTEM,
        dynamicColorEnabled = bool("dynamicColorEnabled", true),
        viewMode = values["viewMode"]?.let { runCatching { ViewMode.valueOf(it) }.getOrNull() } ?: ViewMode.LIST,
        advisorMinSizeMb = int("advisorMinSizeMb", 100),
        advisorUnusedMonths = int("advisorUnusedMonths", 6),
        stagedReviewDays = int("stagedReviewDays", 30),
        runDailyInsights = bool("runDailyInsights", true),
        notifyMeEnabled = bool("notifyMeEnabled", true),
        lowStorageThresholdMb = int("lowStorageThresholdMb", 1_000),
        autoDuplicateScanEnabled = bool("autoDuplicateScanEnabled", false),
        vaultAutoLockMinutes = int("vaultAutoLockMinutes", 5),
        appLockDelayMinutes = int("appLockDelayMinutes", 0),
    )
}
