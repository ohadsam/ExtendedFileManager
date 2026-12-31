package com.efm.filemanager.ui.feature.whatsnew

import com.efm.filemanager.R

/** One release's worth of "What's New" copy, keyed by the `versionCode` it first shipped in. */
data class WhatsNewEntry(
    val versionCode: Int,
    val titleRes: Int,
    val bodyRes: Int,
)

/**
 * Append-only: a new release that wants a "What's New" entry adds one here, keyed by its own
 * `versionCode` -- never edits or removes an existing entry, since [WhatsNewViewModel] decides
 * what to show by comparing a user's last-seen version code against this list.
 */
val whatsNewEntries =
    listOf(
        WhatsNewEntry(
            versionCode = 37,
            titleRes = R.string.whats_new_v37_title,
            bodyRes = R.string.whats_new_v37_body,
        ),
        WhatsNewEntry(
            versionCode = 71,
            titleRes = R.string.whats_new_v71_title,
            bodyRes = R.string.whats_new_v71_body,
        ),
        WhatsNewEntry(
            versionCode = 72,
            titleRes = R.string.whats_new_v72_title,
            bodyRes = R.string.whats_new_v72_body,
        ),
        WhatsNewEntry(
            versionCode = 74,
            titleRes = R.string.whats_new_v74_title,
            bodyRes = R.string.whats_new_v74_body,
        ),
        WhatsNewEntry(
            versionCode = 97,
            titleRes = R.string.whats_new_v97_title,
            bodyRes = R.string.whats_new_v97_body,
        ),
        WhatsNewEntry(
            versionCode = 99,
            titleRes = R.string.whats_new_v99_title,
            bodyRes = R.string.whats_new_v99_body,
        ),
        WhatsNewEntry(
            versionCode = 100,
            titleRes = R.string.whats_new_v100_title,
            bodyRes = R.string.whats_new_v100_body,
        ),
        WhatsNewEntry(
            versionCode = 101,
            titleRes = R.string.whats_new_v101_title,
            bodyRes = R.string.whats_new_v101_body,
        ),
        WhatsNewEntry(
            versionCode = 102,
            titleRes = R.string.whats_new_v102_title,
            bodyRes = R.string.whats_new_v102_body,
        ),
        WhatsNewEntry(
            versionCode = 103,
            titleRes = R.string.whats_new_v103_title,
            bodyRes = R.string.whats_new_v103_body,
        ),
        WhatsNewEntry(
            versionCode = 104,
            titleRes = R.string.whats_new_v104_title,
            bodyRes = R.string.whats_new_v104_body,
        ),
    )

/**
 * `lastSeen == null` means a fresh install -- nothing is "new" relative to a version the user
 * never saw before, so this returns an empty list rather than every entry up to [currentVersionCode].
 */
internal fun entriesToShowFor(
    lastSeen: Int?,
    currentVersionCode: Int,
    allEntries: List<WhatsNewEntry> = whatsNewEntries,
): List<WhatsNewEntry> =
    if (lastSeen == null) {
        emptyList()
    } else {
        allEntries.filter { it.versionCode in (lastSeen + 1)..currentVersionCode }
    }
