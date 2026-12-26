package com.efm.filemanager.ui.components

/** A call-to-action button for [EmptyState], bundled so the composable itself stays under the parameter limit. */
data class EmptyStateAction(
    val label: String,
    val onClick: () -> Unit,
)
