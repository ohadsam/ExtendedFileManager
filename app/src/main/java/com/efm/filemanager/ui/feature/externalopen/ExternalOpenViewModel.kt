package com.efm.filemanager.ui.feature.externalopen

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.efm.filemanager.R
import com.efm.filemanager.data.archive.ArchiveFormat
import com.efm.filemanager.data.documenttree.DocumentTreeAccessManager
import com.efm.filemanager.data.documenttree.DocumentTreeRepository
import com.efm.filemanager.data.documenttree.FileOperationsRepository
import com.efm.filemanager.domain.model.FileEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ExternalOpenUiState(
    val isLoading: Boolean = true,
    val fileEntry: FileEntry? = null,
    val isArchive: Boolean = false,
    val extractDestination: Uri? = null,
    val loadFailed: Boolean = false,
)

sealed interface ExternalOpenEvent {
    data object SavedCopy : ExternalOpenEvent

    data object OperationFailed : ExternalOpenEvent
}

private enum class PendingDestinationAction { SAVE_COPY, EXTRACT }

/**
 * Backs [ExternalOpenScreen], the landing screen EFM shows when the system launches it with an
 * `ACTION_VIEW` intent -- i.e. the user picked EFM from another app's "Open with" chooser (see
 * the manifest's intent-filter and `MainActivity.onCreate`). Resolves the incoming, often non-SAF
 * `content://` Uri into a plain [FileEntry] the rest of the app's own file machinery already
 * understands, then offers to either save a copy into the app's own granted storage, or -- reusing
 * [com.efm.filemanager.ui.feature.browse.ArchiveViewModel] exactly as Browse's own Extract action
 * does -- extract it once a destination is picked, if it's a recognized archive.
 */
@HiltViewModel
class ExternalOpenViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val fileOperationsRepository: FileOperationsRepository,
        private val documentTreeAccessManager: DocumentTreeAccessManager,
        documentTreeRepository: DocumentTreeRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ExternalOpenUiState())
        val uiState: StateFlow<ExternalOpenUiState> = _uiState.asStateFlow()

        private val _events = MutableSharedFlow<ExternalOpenEvent>()
        val events: SharedFlow<ExternalOpenEvent> = _events.asSharedFlow()

        private var pendingAction: PendingDestinationAction? = null

        val destinationPicker =
            ExternalOpenPickerController(
                scope = viewModelScope,
                documentTreeAccessManager = documentTreeAccessManager,
                documentTreeRepository = documentTreeRepository,
                onPicked = ::onDestinationPicked,
            )

        fun load(uri: Uri) {
            viewModelScope.launch {
                // A sender that forgot FLAG_GRANT_READ_URI_PERMISSION, or whose grant was revoked
                // before this coroutine ran, makes the content resolver throw rather than return
                // null -- every other content-resolver touch point in this flow (copy/extract)
                // already goes through a repository's own runCatching, so this one needs its own.
                val fallbackName = context.getString(R.string.external_open_unknown_name)
                val entry = runCatching { withContext(Dispatchers.IO) { resolveExternalFile(context, uri, fallbackName) } }.getOrNull()
                _uiState.value =
                    if (entry != null) {
                        ExternalOpenUiState(
                            isLoading = false,
                            fileEntry = entry,
                            isArchive = ArchiveFormat.fromFileName(entry.name) != null,
                        )
                    } else {
                        ExternalOpenUiState(isLoading = false, loadFailed = true)
                    }
            }
        }

        fun hasGrantedTree(): Boolean = documentTreeAccessManager.grantedTreeUris().isNotEmpty()

        fun onTreeGranted(treeUri: Uri) {
            documentTreeAccessManager.persistAccess(treeUri)
            destinationPicker.open()
        }

        fun startSaveCopy() {
            pendingAction = PendingDestinationAction.SAVE_COPY
            destinationPicker.open()
        }

        fun startExtract() {
            pendingAction = PendingDestinationAction.EXTRACT
            destinationPicker.open()
        }

        fun dismissExtractDialog() {
            _uiState.update { it.copy(extractDestination = null) }
        }

        private fun onDestinationPicked(targetUri: Uri) {
            when (pendingAction) {
                PendingDestinationAction.SAVE_COPY -> saveCopy(targetUri)
                PendingDestinationAction.EXTRACT -> _uiState.update { it.copy(extractDestination = targetUri) }
                null -> Unit
            }
            pendingAction = null
        }

        private fun saveCopy(targetParentUri: Uri) {
            val entry = _uiState.value.fileEntry ?: return
            viewModelScope.launch {
                val result = fileOperationsRepository.copy(entry, targetParentUri)
                _events.emit(if (result.isSuccess) ExternalOpenEvent.SavedCopy else ExternalOpenEvent.OperationFailed)
            }
        }
    }
