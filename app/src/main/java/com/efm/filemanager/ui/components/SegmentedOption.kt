package com.efm.filemanager.ui.components

/** One choice in a [SegmentedOptionRow]: the value it selects, and the label shown for it. */
data class SegmentedOption<T>(
    val value: T,
    val label: String,
)
