package com.efm.filemanager.ui.components

import com.efm.filemanager.domain.model.FileEntry

/**
 * Bundles a grouped file list's callbacks so [GroupedFileList] stays within the app's
 * function-arity convention. The swipe callbacks are null when that gesture isn't offered --
 * [GroupedFileList]'s list rows only render swipe-to-reveal actions when at least one is non-null,
 * and its grid cells never do (swipe doesn't fit a tile layout).
 */
data class FileEntryActions(
    val onClick: (FileEntry) -> Unit,
    val onLongClick: (FileEntry) -> Unit,
    val onSwipeFavorite: ((FileEntry) -> Unit)? = null,
    val onSwipeDelete: ((FileEntry) -> Unit)? = null,
)
