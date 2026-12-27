package com.efm.filemanager.data.prefs

import com.efm.filemanager.domain.model.AppearanceMode
import com.efm.filemanager.domain.model.ViewMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val SAMPLE =
    SettingsBackup(
        appearanceMode = AppearanceMode.DARK,
        dynamicColorEnabled = false,
        viewMode = ViewMode.GRID,
        advisorMinSizeMb = 250,
        advisorUnusedMonths = 12,
        stagedReviewDays = 60,
        runDailyInsights = false,
        notifyMeEnabled = false,
        lowStorageThresholdMb = 2_000,
        autoDuplicateScanEnabled = true,
        vaultAutoLockMinutes = 15,
        appLockDelayMinutes = 5,
    )

class SettingsBackupTest {
    @Test
    fun `round-trips every field through serialize and parse`() {
        assertEquals(SAMPLE, parseSettingsBackup(SAMPLE.serialize()))
    }

    @Test
    fun `blank text parses to null`() {
        assertNull(parseSettingsBackup(""))
    }

    @Test
    fun `garbage text with no key-value lines parses to null`() {
        assertNull(parseSettingsBackup("not a backup file\njust some text"))
    }

    @Test
    fun `missing keys fall back to defaults rather than failing`() {
        val partial = parseSettingsBackup("viewMode=GRID")
        assertEquals(ViewMode.GRID, partial?.viewMode)
        assertEquals(AppearanceMode.SYSTEM, partial?.appearanceMode)
        assertEquals(true, partial?.runDailyInsights)
    }

    @Test
    fun `an unrecognized enum value falls back to its default`() {
        val backup = parseSettingsBackup("appearanceMode=NOT_A_REAL_MODE")
        assertEquals(AppearanceMode.SYSTEM, backup?.appearanceMode)
    }
}
