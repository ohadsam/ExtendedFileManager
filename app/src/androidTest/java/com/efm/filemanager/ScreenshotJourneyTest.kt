package com.efm.filemanager

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.platform.io.PlatformTestStorageRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.efm.filemanager.ui.nav.EfmDestination
import org.junit.Rule
import org.junit.Test

private const val SEED_DIR = "/sdcard/Download/EFM_Demo"

// A minimal valid 1x1 PNG, reused for both halves of the seeded duplicate pair.
private const val TINY_PNG_BASE64 =
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="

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
 *
 * Before the journey, seeds a few real sample files (including one exact-duplicate pair) into
 * shared storage and drives the real system folder picker to grant access to them, so the
 * screenshots show a populated app rather than an empty first-launch state -- still entirely real
 * app code running over real files on disk, never a hand-edited image.
 */
class ScreenshotJourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private fun shot(name: String) {
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        PlatformTestStorageRegistry.getInstance().openOutputFile("$name.png").use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun journey() {
        seedSampleFiles()
        grantFolderAccessToSeedDir()
        runDuplicateAndAdvisorScans()

        shot("00_${EfmDestination.Dashboard.route}")
        EfmDestination.entries.filter { it != EfmDestination.Dashboard }.forEachIndexed { index, destination ->
            openDrawerAndNavigateTo(destination)
            shot("%02d_%s".format(index + 1, destination.route))
        }
    }

    private fun seedSampleFiles() {
        device.executeShellCommand("mkdir -p $SEED_DIR")
        device.executeShellCommand("sh -c \"echo $TINY_PNG_BASE64 | base64 -d > $SEED_DIR/vacation.jpg\"")
        device.executeShellCommand("sh -c \"echo $TINY_PNG_BASE64 | base64 -d > $SEED_DIR/vacation_copy.jpg\"")
        device.executeShellCommand("sh -c \"echo 'Pick up dry cleaning, renew passport, call the bank.' > $SEED_DIR/todo.txt\"")
        device.executeShellCommand("sh -c \"echo 'Q4 budget draft: rent 1200, groceries 400, savings 300.' > $SEED_DIR/budget_2026.txt\"")
        device.executeShellCommand("sh -c \"echo 'Notes from the Tuesday planning meeting.' > $SEED_DIR/meeting_notes.txt\"")
    }

    /**
     * Taps the app's own "Choose folder" button, then drives the real system folder picker
     * (DocumentsUI) to grant access to the Downloads folder (which holds [SEED_DIR]) -- a real SAF
     * permission grant, not a fabricated one. DocumentsUI's exact layout varies by Android version,
     * so every step is a best-effort match with a bounded wait: if a step doesn't find what it
     * expects, the journey still proceeds and simply falls back to the same empty-state screens
     * this test already produced before seeding existed.
     */
    private fun grantFolderAccessToSeedDir() {
        runCatching { rule.onNodeWithText(rule.activity.getString(R.string.grant_access_button)).performClick() }
        device.wait(Until.hasObject(By.pkg("com.android.documentsui")), 10_000)

        // DocumentsUI may show the roots list directly, or need its drawer opened first.
        if (device.findObject(By.textContains("Download")) == null) {
            runCatching { device.findObject(By.desc("Show roots"))?.click() }
            device.wait(Until.hasObject(By.textContains("Download")), 3_000)
        }
        val downloadsRoot = device.findObject(By.textContains("Download"))
        if (downloadsRoot != null) {
            downloadsRoot.click()
        } else {
            // Fall back to the raw filesystem root, then navigate into its "Download" folder.
            runCatching { device.findObject(By.textContains("Internal storage"))?.click() }
            device.wait(Until.hasObject(By.text("Download")), 5_000)
            runCatching { device.findObject(By.text("Download"))?.click() }
        }
        device.waitForIdle()

        val confirmTexts = listOf("USE THIS FOLDER", "SELECT", "OK")
        confirmTexts.firstNotNullOfOrNull { text -> device.wait(Until.findObject(By.textContains(text)), 4_000) }?.click()
        device.wait(Until.findObject(By.textContains("ALLOW")), 4_000)?.click()
        rule.waitForIdle()
    }

    private fun runDuplicateAndAdvisorScans() {
        openDrawerAndNavigateTo(EfmDestination.Duplicates)
        runCatching { rule.onNodeWithContentDescription(rule.activity.getString(R.string.duplicates_scan)).performClick() }
        rule.waitForIdle()
        Thread.sleep(10_000)
        rule.waitForIdle()

        openDrawerAndNavigateTo(EfmDestination.Insights)
        runCatching { rule.onNodeWithContentDescription(rule.activity.getString(R.string.storage_advisor_scan)).performClick() }
        rule.waitForIdle()
        Thread.sleep(10_000)
        rule.waitForIdle()
    }

    private fun openDrawerAndNavigateTo(destination: EfmDestination) {
        val activity = rule.activity
        rule.onNodeWithContentDescription(activity.getString(R.string.nav_drawer_open)).performClick()
        rule.waitForIdle()
        runCatching { rule.onNodeWithText(activity.getString(destination.labelRes)).performClick() }
        rule.waitForIdle()
    }
}
