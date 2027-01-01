package com.efm.filemanager

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test

/**
 * Walks every drawer destination from a cold start and saves a PNG of each through the test
 * runner's own output storage; AGP copies them to
 * `app/build/outputs/connected_android_test_additional_output/` and `ui-tests.yml` uploads that
 * as the `ui-screenshots` artifact. These are the real, non-fabricated screenshots this app's own
 * release process needs for layout/contrast/RTL review, and the only kind the OS APPs & Downs
 * store's own rules allow ("screenshots come from running the apps' own tests/code, never
 * hand-edited") -- mirrors the exact pattern already proven in `clock_weather_widget`'s own
 * `ScreenshotJourneyTest`. Iterates [com.efm.filemanager.ui.nav.EfmDestination.entries] rather than
 * naming each screen, the same "grows via enum iteration" convention this app already uses
 * elsewhere (e.g. `DashboardWidgetType.entries`), so a destination added later gets captured
 * automatically.
 *
 * Runs in whatever locale the emulator's system default is (typically en-US in CI) -- see
 * [ScreenshotJourneyHebrewTest] for the same walk forced into Hebrew/RTL.
 *
 * Before the journey, seeds a few real sample files (including one exact-duplicate pair) into
 * shared storage and drives the real system folder picker to grant access to them, so the
 * screenshots show a populated app rather than an empty first-launch state -- still entirely real
 * app code running over real files on disk, never a hand-edited image.
 *
 * [BeforeClass] marks onboarding as already seen (see [markOnboardingComplete]) so the cold-started
 * activity lands on the Dashboard directly, since this walk isn't testing the first-launch flow.
 */
class ScreenshotJourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @Test
    fun journey() {
        ScreenshotJourneySupport(rule, device).run(filePrefix = "")
    }

    companion object {
        @JvmStatic
        @BeforeClass
        fun skipOnboarding() {
            markOnboardingComplete()
        }
    }
}
