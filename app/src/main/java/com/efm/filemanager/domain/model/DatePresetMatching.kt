package com.efm.filemanager.domain.model

import java.util.concurrent.TimeUnit

/**
 * The same date-range buckets [com.efm.filemanager.domain.query.FileQueryEngine] already applies
 * to a file's `lastModified`, reused here against any raw timestamp (an audit or log entry's own)
 * instead of a [FileEntry].
 */
internal fun DatePreset.matches(
    timestampMs: Long,
    nowMs: Long = System.currentTimeMillis(),
): Boolean {
    val ageMillis = nowMs - timestampMs
    val day = TimeUnit.DAYS.toMillis(1)
    return when (this) {
        DatePreset.ANY -> true
        DatePreset.TODAY -> ageMillis < day
        DatePreset.LAST_7_DAYS -> ageMillis < day * 7
        DatePreset.LAST_30_DAYS -> ageMillis < day * 30
        DatePreset.OLDER_THAN_30_DAYS -> ageMillis >= day * 30
    }
}
