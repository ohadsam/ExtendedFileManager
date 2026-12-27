package com.efm.filemanager.ui.feature.duplicates

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.efm.filemanager.R

@Composable
internal fun DuplicatesTopBar(
    onOpenDrawer: () -> Unit,
    runState: ScanRunState,
    scanRoots: List<ScanRoot>,
    onScan: (Uri?) -> Unit,
    onCancel: () -> Unit,
) {
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onOpenDrawer) {
                Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.nav_drawer_open))
            }
        },
        title = { Text(stringResource(R.string.nav_duplicates)) },
        actions = {
            if (runState == ScanRunState.RUNNING) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.duplicates_cancel_scan))
                }
            } else {
                DuplicatesScanAction(scanRoots = scanRoots, onScan = onScan)
            }
        },
    )
}

/** The scan icon, plus (2+ granted folders) a dropdown to restrict the next scan to just one of them. */
@Composable
private fun DuplicatesScanAction(
    scanRoots: List<ScanRoot>,
    onScan: (Uri?) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { if (scanRoots.size > 1) menuExpanded = true else onScan(null) }) {
            Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.duplicates_scan))
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.duplicates_scan_all_folders)) },
                onClick = {
                    menuExpanded = false
                    onScan(null)
                },
            )
            scanRoots.forEach { root ->
                DropdownMenuItem(
                    text = { Text(root.label) },
                    onClick = {
                        menuExpanded = false
                        onScan(root.uri)
                    },
                )
            }
        }
    }
}
