package com.efm.filemanager

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.efm.filemanager.data.insights.EXTRA_OPEN_DESTINATION
import com.efm.filemanager.ui.EfmRoot
import dagger.hilt.android.AndroidEntryPoint

/**
 * Extends [AppCompatActivity], not the plain `ComponentActivity`, so that
 * Settings' per-app language switch (via `AppCompatDelegate`) reliably
 * recreates this activity with the new locale below API 33.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Set by InsightsNotifier's PendingIntent (Phase 17) so tapping the daily summary
        // notification lands straight on the Insights screen, not just Browse.
        val initialDestinationRoute = intent?.getStringExtra(EXTRA_OPEN_DESTINATION)
        // Set when the OS launches EFM via the "Open with" chooser's ACTION_VIEW intent
        // (see the manifest's intent-filter on this activity) -- the file another app handed
        // off, shown by ExternalOpenScreen instead of landing on the normal Dashboard start.
        val externalFileUri = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data
        setContent {
            EfmRoot(initialDestinationRoute = initialDestinationRoute, externalFileUri = externalFileUri)
        }
    }
}
