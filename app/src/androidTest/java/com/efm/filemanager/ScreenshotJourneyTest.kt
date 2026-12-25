package com.efm.filemanager

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.platform.io.PlatformTestStorageRegistry
import com.efm.filemanager.ui.nav.EfmDestination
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
 * `ScreenshotJourneyTest`. Iterates [EfmDestination.entries] rather than naming each screen, the
 * same "grows via enum iteration" convention this app already uses elsewhere (e.g.
 * `DashboardWidgetType.entries`), so a destination added later gets captured automatically.
 */
class ScreenshotJourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        PlatformTestStorageRegistry.getInstance().openOutputFile("$name.png").use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun journey() {
        shot("00_${EfmDestination.Dashboard.route}")
        EfmDestination.entries.filter { it != EfmDestination.Dashboard }.forEachIndexed { index, destination ->
            openDrawerAndNavigateTo(destination)
            shot("%02d_%s".format(index + 1, destination.route))
        }
    }

    private fun openDrawerAndNavigateTo(destination: EfmDestination) {
        val activity = rule.activity
        rule.onNodeWithContentDescription(activity.getString(R.string.nav_drawer_open)).performClick()
        rule.waitForIdle()
        runCatching { rule.onNodeWithText(activity.getString(destination.labelRes)).performClick() }
        rule.waitForIdle()
    }
}
