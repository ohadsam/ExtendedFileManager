package com.efm.filemanager.ui.feature.browse

internal data class MediaConversionBarActions(
    val onConvert: () -> Unit,
    val onExtractAudio: () -> Unit,
)
