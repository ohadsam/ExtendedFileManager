package com.efm.filemanager.ui.feature.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.efm.filemanager.R
import com.efm.filemanager.data.metadata.MoveDirection

/**
 * A TalkBack-reachable alternative to [WidgetDragHandle]'s drag gesture, the same role
 * `FavoritesScreen`'s own `CollectionMenu` plays for its drag-reordered rows.
 */
@Composable
internal fun WidgetReorderMenu(onMove: (MoveDirection) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.selection_more_actions))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.favorites_move_up)) },
                onClick = {
                    expanded = false
                    onMove(MoveDirection.UP)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.favorites_move_down)) },
                onClick = {
                    expanded = false
                    onMove(MoveDirection.DOWN)
                },
            )
        }
    }
}
