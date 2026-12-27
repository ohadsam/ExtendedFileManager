package com.efm.filemanager.ui.components

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.domain.model.FileGroup
import com.efm.filemanager.domain.model.GroupKey
import com.efm.filemanager.domain.model.ViewMode
import com.efm.filemanager.ui.components.query.displayLabel
import kotlinx.coroutines.launch

private val GRID_CELL_MIN_SIZE = 96.dp

/**
 * Renders [groups] in [viewMode] with a header per non-empty [GroupKey] -- shared by Browse and
 * Search. Search additionally provides [LocalFileRowHighlightQuery] above its own call to this
 * composable, so each row highlights the free-text query in its file name without this shared,
 * already wide component taking on a parameter only one of its two callers ever sets.
 */
@Composable
fun GroupedFileList(
    modifier: Modifier = Modifier,
    groups: List<FileGroup>,
    selectedUris: List<Uri>,
    viewMode: ViewMode = ViewMode.LIST,
    actions: FileEntryActions,
) {
    if (viewMode == ViewMode.GRID) {
        FileGrid(modifier = modifier, groups = groups, selectedUris = selectedUris, actions = actions)
    } else {
        FileColumn(modifier = modifier, groups = groups, selectedUris = selectedUris, viewMode = viewMode, actions = actions)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileColumn(
    modifier: Modifier,
    groups: List<FileGroup>,
    selectedUris: List<Uri>,
    viewMode: ViewMode,
    actions: FileEntryActions,
) {
    val density = viewMode.rowDensity()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val headerIndices = remember(groups) { groupHeaderItemIndices(groups) }
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            groups.forEach { group ->
                if (group.key != GroupKey.None) {
                    stickyHeader(key = "header_${group.key}") { GroupHeader(group.key) }
                }
                items(group.files, key = { entry -> "${group.key}_${entry.uri}" }) { entry ->
                    if (actions.onSwipeFavorite != null || actions.onSwipeDelete != null) {
                        SwipeableFileRow(entry, selectedUris.contains(entry.uri), density, actions)
                    } else {
                        FileRow(
                            entry = entry,
                            isSelected = selectedUris.contains(entry.uri),
                            onClick = { actions.onClick(entry) },
                            onLongClick = { actions.onLongClick(entry) },
                            density = density,
                        )
                    }
                }
            }
        }
        if (headerIndices.size > 1) {
            FastScrollIndex(
                headerIndices = headerIndices,
                onKeySelected = { index -> scope.launch { listState.scrollToItem(index) } },
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

/** The item index each non-[GroupKey.None] group's own header lands at, for [FastScrollIndex] to jump [LazyListState] to. */
private fun groupHeaderItemIndices(groups: List<FileGroup>): Map<GroupKey, Int> {
    var index = 0
    val result = linkedMapOf<GroupKey, Int>()
    groups.forEach { group ->
        if (group.key != GroupKey.None) {
            result[group.key] = index
            index += 1
        }
        index += group.files.size
    }
    return result
}

/**
 * A tap-to-jump rail of the on-screen group headers -- this app never groups by filename, so an
 * alphabetic A-Z index (the classic "fast scroll") wouldn't match any of its actual grouping modes
 * ([GroupKey]'s category/date/tag/source-app buckets); jumping by group is the equivalent that fits.
 * List-view only, same constraint as [FileColumn]'s own sticky headers -- [LazyVerticalGrid] still
 * has no [androidx.compose.foundation.lazy.grid.LazyGridState.scrollToItem] span bookkeeping this
 * reuses as cheaply.
 */
@Composable
private fun FastScrollIndex(
    headerIndices: Map<GroupKey, Int>,
    onKeySelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .padding(end = 4.dp)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), RoundedCornerShape(12.dp))
                .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        headerIndices.forEach { (key, index) ->
            val label = key.displayLabel()
            Text(
                text = label.take(1).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier =
                    Modifier
                        .clickable(onClickLabel = label) { onKeySelected(index) }
                        .padding(vertical = 3.dp, horizontal = 6.dp),
            )
        }
    }
}

/** Swipe-right favorites (snaps back, since the row doesn't disappear), swipe-left deletes (commits the dismiss). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableFileRow(
    entry: FileEntry,
    isSelected: Boolean,
    density: FileRowDensity,
    actions: FileEntryActions,
) {
    val dismissState =
        rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                when (value) {
                    SwipeToDismissBoxValue.StartToEnd -> {
                        actions.onSwipeFavorite?.invoke(entry)
                        false
                    }

                    SwipeToDismissBoxValue.EndToStart -> {
                        actions.onSwipeDelete?.invoke(entry)
                        true
                    }

                    SwipeToDismissBoxValue.Settled -> {
                        false
                    }
                }
            },
        )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = actions.onSwipeFavorite != null,
        enableDismissFromEndToStart = actions.onSwipeDelete != null,
        backgroundContent = { SwipeActionBackground(dismissState.dismissDirection) },
    ) {
        FileRow(
            entry = entry,
            isSelected = isSelected,
            onClick = { actions.onClick(entry) },
            onLongClick = { actions.onLongClick(entry) },
            density = density,
        )
    }
}

@Composable
private fun SwipeActionBackground(direction: SwipeToDismissBoxValue) {
    val (color, icon, alignment) =
        when (direction) {
            SwipeToDismissBoxValue.StartToEnd -> {
                Triple(
                    MaterialTheme.colorScheme.primaryContainer,
                    Icons.Filled.Star,
                    Alignment.CenterStart,
                )
            }

            SwipeToDismissBoxValue.EndToStart -> {
                Triple(MaterialTheme.colorScheme.errorContainer, Icons.Filled.Delete, Alignment.CenterEnd)
            }

            SwipeToDismissBoxValue.Settled -> {
                Triple(Color.Transparent, null, Alignment.Center)
            }
        }
    Box(
        modifier = Modifier.fillMaxSize().background(color).padding(horizontal = 20.dp),
        contentAlignment = alignment,
    ) {
        if (icon != null) Icon(icon, contentDescription = null)
    }
}

@Composable
private fun FileGrid(
    modifier: Modifier,
    groups: List<FileGroup>,
    selectedUris: List<Uri>,
    actions: FileEntryActions,
) {
    LazyVerticalGrid(columns = GridCells.Adaptive(minSize = GRID_CELL_MIN_SIZE), modifier = modifier.fillMaxSize()) {
        groups.forEach { group ->
            if (group.key != GroupKey.None) {
                item(key = "header_${group.key}", span = { GridItemSpan(maxLineSpan) }) { GroupHeader(group.key) }
            }
            items(group.files, key = { entry -> "${group.key}_${entry.uri}" }) { entry ->
                FileGridCell(
                    entry = entry,
                    isSelected = selectedUris.contains(entry.uri),
                    onClick = { actions.onClick(entry) },
                    onLongClick = { actions.onLongClick(entry) },
                )
            }
        }
    }
}

private fun ViewMode.rowDensity(): FileRowDensity =
    when (this) {
        ViewMode.COMPACT -> FileRowDensity.COMPACT
        ViewMode.DETAILED -> FileRowDensity.DETAILED
        ViewMode.LIST, ViewMode.GRID -> FileRowDensity.NORMAL
    }

/** Opaque background -- once sticky (see [FileColumn]), list rows scroll underneath this, not just up to it. */
@Composable
private fun GroupHeader(key: GroupKey) {
    Text(
        text = key.displayLabel(),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier =
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
