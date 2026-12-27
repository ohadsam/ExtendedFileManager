package com.efm.filemanager.tile

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.efm.filemanager.MainActivity
import com.efm.filemanager.R
import com.efm.filemanager.data.insights.EXTRA_OPEN_DESTINATION
import com.efm.filemanager.ui.feature.browse.formatFileSize
import com.efm.filemanager.ui.nav.EfmDestination
import com.efm.filemanager.widget.openAppPendingIntent

private const val TILE_REQUEST_CODE = 1001

/**
 * A Quick Settings tile showing the device's current free storage, that opens the Storage
 * Advisor screen on tap -- the same destination Phase 10's drawer entry and Phase 19's
 * low-storage Dashboard widget both already point at.
 */
class EfmQuickSettingsTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        launchStorageAdvisor()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val freeBytes = tileEntryPoint(this).deviceStorageRepository().freeBytes()
        tile.label = getString(R.string.tile_storage_label)
        tile.state = Tile.STATE_ACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(R.string.tile_storage_subtitle, formatFileSize(freeBytes))
        }
        tile.updateTile()
    }

    private fun launchStorageAdvisor() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(openAppPendingIntent(this, EfmDestination.Insights.route, TILE_REQUEST_CODE))
        } else {
            val intent =
                Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    putExtra(EXTRA_OPEN_DESTINATION, EfmDestination.Insights.route)
                }
            @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(intent)
        }
    }
}
