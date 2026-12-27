package com.efm.filemanager.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

private const val NOW_MS = 1_000_000_000_000L
private val DAY_MS = TimeUnit.DAYS.toMillis(1)

class DatePresetMatchingTest {
    @Test
    fun `ANY matches anything regardless of age`() {
        assertTrue(DatePreset.ANY.matches(timestampMs = 0L, nowMs = NOW_MS))
        assertTrue(DatePreset.ANY.matches(timestampMs = NOW_MS, nowMs = NOW_MS))
    }

    @Test
    fun `TODAY matches within the last day and not before it`() {
        assertTrue(DatePreset.TODAY.matches(timestampMs = NOW_MS - DAY_MS / 2, nowMs = NOW_MS))
        assertFalse(DatePreset.TODAY.matches(timestampMs = NOW_MS - DAY_MS - 1, nowMs = NOW_MS))
    }

    @Test
    fun `LAST_7_DAYS matches within 7 days and not beyond`() {
        assertTrue(DatePreset.LAST_7_DAYS.matches(timestampMs = NOW_MS - DAY_MS * 6, nowMs = NOW_MS))
        assertFalse(DatePreset.LAST_7_DAYS.matches(timestampMs = NOW_MS - DAY_MS * 7 - 1, nowMs = NOW_MS))
    }

    @Test
    fun `LAST_30_DAYS matches within 30 days and not beyond`() {
        assertTrue(DatePreset.LAST_30_DAYS.matches(timestampMs = NOW_MS - DAY_MS * 29, nowMs = NOW_MS))
        assertFalse(DatePreset.LAST_30_DAYS.matches(timestampMs = NOW_MS - DAY_MS * 30 - 1, nowMs = NOW_MS))
    }

    @Test
    fun `OLDER_THAN_30_DAYS matches only past 30 days`() {
        assertFalse(DatePreset.OLDER_THAN_30_DAYS.matches(timestampMs = NOW_MS - DAY_MS * 29, nowMs = NOW_MS))
        assertTrue(DatePreset.OLDER_THAN_30_DAYS.matches(timestampMs = NOW_MS - DAY_MS * 31, nowMs = NOW_MS))
    }
}
