package com.efm.filemanager.data.audit

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

private val DAY_MS = TimeUnit.DAYS.toMillis(1)

private fun entityAt(day: Long): AuditEventEntity =
    AuditEventEntity(
        timestamp = day * DAY_MS + 500L,
        action = "CREATE",
        targetName = "file.txt",
        targetUri = "content://x",
        detail = null,
        success = true,
        previousHash = null,
        hash = "h",
    )

class AuditTrendTest {
    @Test
    fun `no events yields all zeros for the requested window`() {
        val now = 10 * DAY_MS + 12_345L
        assertEquals(listOf(0L, 0L, 0L), emptyList<AuditEventEntity>().operationsPerDay(days = 3, nowMs = now))
    }

    @Test
    fun `a single event on today lands in the last bucket`() {
        val now = 10 * DAY_MS + 12_345L
        val events = listOf(entityAt(10))
        assertEquals(listOf(0L, 0L, 1L), events.operationsPerDay(days = 3, nowMs = now))
    }

    @Test
    fun `events spread across the window count per day`() {
        val now = 10 * DAY_MS + 12_345L
        val events = listOf(entityAt(8), entityAt(8), entityAt(9), entityAt(10), entityAt(10), entityAt(10))
        assertEquals(listOf(2L, 1L, 3L), events.operationsPerDay(days = 3, nowMs = now))
    }

    @Test
    fun `events outside the window are excluded`() {
        val now = 10 * DAY_MS + 12_345L
        val events = listOf(entityAt(5))
        assertEquals(listOf(0L, 0L, 0L), events.operationsPerDay(days = 3, nowMs = now))
    }
}
