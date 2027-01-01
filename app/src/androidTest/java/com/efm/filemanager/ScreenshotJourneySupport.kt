package com.efm.filemanager

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.platform.io.PlatformTestStorageRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.efm.filemanager.data.prefs.PreferencesRepository
import com.efm.filemanager.ui.nav.EfmDestination
import kotlinx.coroutines.runBlocking

internal const val SEED_DIR = "/sdcard/Download/EFM_Demo"

/**
 * Marks onboarding as already seen, so a cold-started [MainActivity] renders the Dashboard
 * directly instead of the first-launch [com.efm.filemanager.ui.feature.onboarding.OnboardingScreen].
 * Must run from `@BeforeClass`, before the test rule launches the activity -- by the time [run]
 * executes, [com.efm.filemanager.ui.feature.onboarding.OnboardingViewModel] has already read (and
 * latched) the old value.
 */
internal fun markOnboardingComplete() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    runBlocking { PreferencesRepository(context).setHasCompletedOnboarding(true) }
}

// A minimal valid 1x1 PNG, reused for both halves of the seeded duplicate pair.
internal const val TINY_PNG_BASE64 =
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="

private typealias JourneyRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>

/**
 * The shared "walk every screen and screenshot it" logic behind [ScreenshotJourneyTest] and
 * [ScreenshotJourneyHebrewTest] -- identical steps, run once against whatever locale the activity
 * already launched in (the caller decides that before the rule starts MainActivity).
 */
internal class ScreenshotJourneySupport(
    private val rule: JourneyRule,
    private val device: UiDevice,
) {
    fun run(filePrefix: String) {
        seedSampleFiles()
        grantFolderAccessToSeedDir()
        runDuplicateAndAdvisorScans()

        shot("${filePrefix}00_${EfmDestination.Dashboard.route}")
        EfmDestination.entries.filter { it != EfmDestination.Dashboard }.forEachIndexed { index, destination ->
            openDrawerAndNavigateTo(destination)
            shot("%s%02d_%s".format(filePrefix, index + 1, destination.route))
        }
    }

    private fun shot(name: String) {
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        PlatformTestStorageRegistry.getInstance().openOutputFile("$name.png").use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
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
        val drawerButtonDescription = activity.getString(R.string.nav_drawer_open)
        // The Compose tree may not have recomposed yet right after a cross-activity return (e.g. from
        // the DocumentsUI folder picker), so wait for the node to actually exist instead of clicking blind.
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithContentDescription(drawerButtonDescription).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithContentDescription(drawerButtonDescription).performClick()
        rule.waitForIdle()
        runCatching { rule.onNodeWithText(activity.getString(destination.labelRes)).performClick() }
        rule.waitForIdle()
    }
}
