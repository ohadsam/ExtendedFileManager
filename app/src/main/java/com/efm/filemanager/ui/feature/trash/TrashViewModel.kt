package com.efm.filemanager.ui.feature.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efm.filemanager.data.documenttree.FileOperationsRepository
import com.efm.filemanager.data.trash.TrashedFileEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

sealed interface TrashEvent {
    data class OperationFailed(
        val cause: Throwable?,
    ) : TrashEvent
}

/** Every `.efm_trash` entry app-wide -- there's no per-folder Trash view, just this one list across the whole tree. */
@HiltViewModel
class TrashViewModel
    @Inject
    constructor(
        private val fileOperationsRepository: FileOperationsRepository,
    ) : ViewModel() {
        val entries: StateFlow<List<TrashedFileEntity>> =
            fileOperationsRepository
                .observeTrashedFiles()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

        private val _events = MutableSharedFlow<TrashEvent>()
        val events: SharedFlow<TrashEvent> = _events.asSharedFlow()

        fun restore(id: Long) {
            viewModelScope.launch {
                val result = fileOperationsRepository.restore(id)
                if (result.isFailure) _events.emit(TrashEvent.OperationFailed(result.exceptionOrNull()))
            }
        }

        fun permanentlyDelete(id: Long) {
            viewModelScope.launch {
                val result = fileOperationsRepository.permanentlyDelete(id)
                if (result.isFailure) _events.emit(TrashEvent.OperationFailed(result.exceptionOrNull()))
            }
        }

        fun emptyTrash() {
            val ids = entries.value.map { it.id }
            viewModelScope.launch {
                val failureCause =
                    ids
                        .map { id -> fileOperationsRepository.permanentlyDelete(id) }
                        .firstOrNull { it.isFailure }
                        ?.exceptionOrNull()
                if (failureCause != null) _events.emit(TrashEvent.OperationFailed(failureCause))
            }
        }
    }
