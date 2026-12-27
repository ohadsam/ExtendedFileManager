package com.efm.filemanager.data.audit

import java.util.concurrent.TimeUnit

/**
 * A pure, day-bucketed count of audit events over the trailing [days] days (oldest first),
 * ending on the day [nowMs] falls in -- the same epoch-day bucketing
 * [com.efm.filemanager.data.statistics.StatisticsRepository] already uses for its own daily
 * snapshots, so a day boundary here means the same thing it does there. A day with zero events
 * shows a true zero, not a gap, so the sparkline this feeds always gets exactly [days] points.
 */
internal fun List<AuditEventEntity>.operationsPerDay(
    days: Int,
    nowMs: Long,
): List<Long> {
    val dayMs = TimeUnit.DAYS.toMillis(1)
    val today = nowMs / dayMs
    val countsByDay = groupingBy { it.timestamp / dayMs }.eachCount()
    return ((today - days + 1)..today).map { day -> (countsByDay[day] ?: 0).toLong() }
}
