package com.efm.filemanager.ui.feature.browse

internal data class SelectionBarState(
    val selectedCount: Int,
    val canExtract: Boolean,
    val canConvert: Boolean,
    val canExtractAudio: Boolean,
    val actions: SelectionBarActions,
    val archiveActions: ArchiveBarActions,
    val mediaActions: MediaConversionBarActions,
)
