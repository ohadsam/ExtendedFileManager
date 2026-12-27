package com.efm.filemanager.ui.feature.duplicates

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.efm.filemanager.R
import com.efm.filemanager.domain.model.DuplicateGroup
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.domain.model.PreviewType
import com.efm.filemanager.domain.model.previewType
import com.efm.filemanager.ui.components.FileRow
import com.efm.filemanager.ui.components.FileThumbnail
import com.efm.filemanager.ui.feature.browse.formatFileSize

private val THUMBNAIL_STRIP_SIZE = 72.dp

@Composable
internal fun DuplicateGroupCard(
    group: DuplicateGroup,
    selectedUris: SnapshotStateList<Uri>,
    onPreview: (FileEntry) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.duplicate_group_summary, group.files.size, formatFileSize(group.fileSize)),
                    style = MaterialTheme.typography.titleSmall,
                )
                DuplicateAutoSelectMenu(group = group, selectedUris = selectedUris)
            }
            if (group.files.any { it.previewType() == PreviewType.IMAGE }) {
                DuplicateThumbnailStrip(group = group, selectedUris = selectedUris, onTap = onPreview)
            }
            group.files.forEach { entry ->
                FileRow(
                    entry = entry,
                    isSelected = selectedUris.contains(entry.uri),
                    onClick = { toggleSelection(selectedUris, entry.uri) },
                    onLongClick = { onPreview(entry) },
                )
            }
        }
    }
}

/**
 * A horizontal strip of full-size thumbnails, so visually near-identical copies can be told
 * apart at a glance before scrolling the row list below.
 */
@Composable
private fun DuplicateThumbnailStrip(
    group: DuplicateGroup,
    selectedUris: SnapshotStateList<Uri>,
    onTap: (FileEntry) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        items(group.files, key = { it.uri }) { entry ->
            val isSelected = selectedUris.contains(entry.uri)
            val border =
                if (isSelected) {
                    BorderStroke(
                        2.dp,
                        MaterialTheme.colorScheme.primary,
                    )
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                }
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(border, RoundedCornerShape(8.dp))
                        .clickable { onTap(entry) },
            ) {
                FileThumbnail(entry, size = THUMBNAIL_STRIP_SIZE)
            }
        }
    }
}

private enum class KeepStrategy { FIRST, NEWEST, OLDEST }

/** Replaces every selection in [group] with "every file except the one [KeepStrategy] picks to keep". */
@Composable
private fun DuplicateAutoSelectMenu(
    group: DuplicateGroup,
    selectedUris: SnapshotStateList<Uri>,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { menuExpanded = true }) {
            Text(stringResource(R.string.duplicate_auto_select))
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.duplicate_keep_first)) },
                onClick = {
                    menuExpanded = false
                    applyKeepStrategy(group, selectedUris, KeepStrategy.FIRST)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.duplicate_keep_newest)) },
                onClick = {
                    menuExpanded = false
                    applyKeepStrategy(group, selectedUris, KeepStrategy.NEWEST)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.duplicate_keep_oldest)) },
                onClick = {
                    menuExpanded = false
                    applyKeepStrategy(group, selectedUris, KeepStrategy.OLDEST)
                },
            )
        }
    }
}

private fun applyKeepStrategy(
    group: DuplicateGroup,
    selectedUris: SnapshotStateList<Uri>,
    strategy: KeepStrategy,
) {
    val keeper =
        when (strategy) {
            KeepStrategy.FIRST -> group.files.first()
            KeepStrategy.NEWEST -> group.files.maxBy { it.lastModified }
            KeepStrategy.OLDEST -> group.files.minBy { it.lastModified }
        }
    group.files.forEach { entry ->
        val shouldSelect = entry.uri != keeper.uri
        if (shouldSelect && !selectedUris.contains(entry.uri)) selectedUris.add(entry.uri)
        if (!shouldSelect) selectedUris.remove(entry.uri)
    }
}

private fun toggleSelection(
    selectedUris: SnapshotStateList<Uri>,
    uri: Uri,
) {
    if (selectedUris.contains(uri)) selectedUris.remove(uri) else selectedUris.add(uri)
}
