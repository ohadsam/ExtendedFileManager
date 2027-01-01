package com.efm.filemanager

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.os.LocaleListCompat
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.AfterClass
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

/**
 * The same walk as [ScreenshotJourneyTest], forced into Hebrew/RTL -- real screenshots of every
 * screen in the app's other shipped locale, needed for the same layout/RTL review the English
 * pass covers. The per-app language is set via [AppCompatDelegate] in [BeforeClass], before the
 * `@Rule` below launches [MainActivity] for the first test in this class, so the activity starts
 * already in Hebrew rather than recreating mid-test.
 */
class ScreenshotJourneyHebrewTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @Test
    fun journey() {
        ScreenshotJourneySupport(rule, device).run(filePrefix = "he_")
    }

    companion object {
        @JvmStatic
        @BeforeClass
        fun setHebrewLocale() {
            markOnboardingComplete()
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("he"))
            }
        }

        @JvmStatic
        @AfterClass
        fun restoreSystemLocale() {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
            }
        }
    }
}
