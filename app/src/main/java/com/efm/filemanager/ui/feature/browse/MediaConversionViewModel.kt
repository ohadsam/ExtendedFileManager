package com.efm.filemanager.ui.feature.browse

import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.efm.filemanager.data.media.MediaConversionRepository
import com.efm.filemanager.domain.model.FileEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MediaConversionUiState(
    val isRunning: Boolean = false,
    val progress: Int = 0,
)

sealed interface MediaConversionEvent {
    data object Failed : MediaConversionEvent
}

// @OptIn, not @UnstableApi: this consumes MediaConversionRepository's own opt-in requirement
// locally, rather than making MediaConversionViewModel itself unstable to ITS callers too.
@OptIn(markerClass = [UnstableApi::class])
@HiltViewModel
class MediaConversionViewModel
    @Inject
    constructor(
        private val mediaConversionRepository: MediaConversionRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(MediaConversionUiState())
        val uiState: StateFlow<MediaConversionUiState> = _uiState.asStateFlow()

        private val _events = MutableSharedFlow<MediaConversionEvent>()
        val events: SharedFlow<MediaConversionEvent> = _events.asSharedFlow()

        private var job: Job? = null

        fun convert(
            entry: FileEntry,
            parentUri: Uri,
        ) = run(entry, parentUri, mediaConversionRepository::convert)

        fun extractAudio(
            entry: FileEntry,
            parentUri: Uri,
        ) = run(entry, parentUri, mediaConversionRepository::extractAudio)

        private fun run(
            entry: FileEntry,
            parentUri: Uri,
            operation: suspend (FileEntry, Uri, (Int) -> Unit) -> Result<Unit>,
        ) {
            _uiState.value = MediaConversionUiState(isRunning = true)
            job =
                viewModelScope.launch {
                    val result =
                        operation(entry, parentUri) { progress ->
                            _uiState.value = MediaConversionUiState(isRunning = true, progress = progress)
                        }
                    _uiState.value = MediaConversionUiState()
                    if (result.isFailure) _events.emit(MediaConversionEvent.Failed)
                }
        }

        fun cancel() {
            job?.cancel()
            _uiState.value = MediaConversionUiState()
        }
    }
