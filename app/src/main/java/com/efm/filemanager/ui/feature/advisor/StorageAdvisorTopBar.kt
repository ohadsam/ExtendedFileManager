package com.efm.filemanager.ui.feature.advisor

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.efm.filemanager.R

internal data class StorageAdvisorTopBarState(
    val runState: AdvisorScanRunState,
    val hasRecommendations: Boolean,
)

internal data class StorageAdvisorTopBarActions(
    val onOpenDrawer: () -> Unit,
    val onScan: () -> Unit,
    val onCancel: () -> Unit,
    val onCleanUpAll: () -> Unit,
)

@Composable
internal fun StorageAdvisorTopBar(
    state: StorageAdvisorTopBarState,
    actions: StorageAdvisorTopBarActions,
) {
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = actions.onOpenDrawer) {
                Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.nav_drawer_open))
            }
        },
        title = { Text(stringResource(R.string.nav_insights)) },
        actions = {
            if (state.runState == AdvisorScanRunState.RUNNING) {
                IconButton(onClick = actions.onCancel) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.storage_advisor_cancel_scan))
                }
            } else {
                if (state.hasRecommendations) {
                    IconButton(onClick = actions.onCleanUpAll) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = stringResource(R.string.storage_advisor_clean_up_action))
                    }
                }
                IconButton(onClick = actions.onScan) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.storage_advisor_scan))
                }
            }
        },
    )
}
