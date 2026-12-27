package com.efm.filemanager.ui.feature.duplicates

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.efm.filemanager.data.documenttree.DocumentTreeAccessManager
import com.efm.filemanager.data.documenttree.LockedFileException
import com.efm.filemanager.data.duplicates.DuplicateScanRepository
import com.efm.filemanager.data.duplicates.DuplicateScanWorker
import com.efm.filemanager.data.duplicates.KEY_SCOPE_URI
import com.efm.filemanager.data.duplicates.SCAN_WORK_NAME
import com.efm.filemanager.data.duplicates.ScanProgress
import com.efm.filemanager.data.duplicates.toScanProgress
import com.efm.filemanager.data.metadata.ScreenMetadataSupport
import com.efm.filemanager.data.metadata.SelectionMetadataActions
import com.efm.filemanager.data.vault.VaultRepository
import com.efm.filemanager.domain.model.FavoriteCollection
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.domain.model.FileTag
import com.efm.filemanager.ui.feature.preview.PreviewSessionHolder
import com.efm.filemanager.ui.feature.preview.buildPreviewSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

sealed interface DuplicatesEvent {
    data class AddToVaultBlockedByLock(
        val lockedEntries: List<FileEntry>,
    ) : DuplicatesEvent

    data object OperationFailed : DuplicatesEvent
}

/** One granted folder, offered as a scan-scope choice alongside the always-available "every granted folder". */
data class ScanRoot(
    val uri: Uri,
    val label: String,
)

@HiltViewModel
class DuplicatesViewModel
    @Inject
    constructor(
        private val workManager: WorkManager,
        private val duplicateScanRepository: DuplicateScanRepository,
        private val vaultRepository: VaultRepository,
        private val previewSessionHolder: PreviewSessionHolder,
        private val screenMetadataSupport: ScreenMetadataSupport,
        private val documentTreeAccessManager: DocumentTreeAccessManager,
    ) : ViewModel() {
        private val _events = MutableSharedFlow<DuplicatesEvent>()
        val events: SharedFlow<DuplicatesEvent> = _events.asSharedFlow()

        val uiState: StateFlow<DuplicatesUiState> =
            combine(
                workManager.getWorkInfosForUniqueWorkFlow(SCAN_WORK_NAME).map { infos -> infos.toRunState() },
                duplicateScanRepository.observeGroups(),
            ) { (runState, progress), groups -> DuplicatesUiState(runState = runState, progress = progress, groups = groups) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DuplicatesUiState())

        val metadataActions: SelectionMetadataActions get() = screenMetadataSupport.metadataActions

        val tags: StateFlow<List<FileTag>> =
            screenMetadataSupport.tags.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

        val favoriteCollections: StateFlow<List<FavoriteCollection>> =
            screenMetadataSupport.favoriteCollections.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                emptyList(),
            )

        /** [scopeUri] null scans every granted folder; non-null restricts the scan to just that one. */
        fun startScan(scopeUri: Uri? = null) {
            val inputData = scopeUri?.let { workDataOf(KEY_SCOPE_URI to it.toString()) } ?: Data.EMPTY
            val request = OneTimeWorkRequestBuilder<DuplicateScanWorker>().setInputData(inputData).build()
            workManager.enqueueUniqueWork(SCAN_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }

        fun cancelScan() {
            workManager.cancelUniqueWork(SCAN_WORK_NAME)
        }

        /** Every folder the user has granted access to, for the scan-scope menu. */
        fun scanRoots(): List<ScanRoot> =
            documentTreeAccessManager.grantedTreeUris().map { uri -> ScanRoot(uri, documentTreeAccessManager.rootLabel(uri)) }

        fun deleteEntries(entries: List<FileEntry>) {
            viewModelScope.launch {
                entries.forEach { entry -> duplicateScanRepository.deleteFile(entry) }
            }
        }

        fun addToVault(entries: List<FileEntry>) {
            viewModelScope.launch {
                val results = entries.associateWith { entry -> vaultRepository.addToVault(entry) }
                val lockedEntries = results.filterValues { it.exceptionOrNull() is LockedFileException }.keys.toList()
                val otherFailureCount = entries.size - results.count { it.value.isSuccess } - lockedEntries.size
                if (lockedEntries.isNotEmpty()) _events.emit(DuplicatesEvent.AddToVaultBlockedByLock(lockedEntries))
                if (otherFailureCount > 0) _events.emit(DuplicatesEvent.OperationFailed)
            }
        }

        /** Starts a preview session over one duplicate group's own files, starting at [tapped]. */
        fun openPreview(
            groupFiles: List<FileEntry>,
            tapped: FileEntry,
        ) {
            val session = buildPreviewSession(groupFiles, tapped) ?: return
            previewSessionHolder.start(session.entries, session.startIndex)
        }
    }

private fun List<WorkInfo>.toRunState(): Pair<ScanRunState, ScanProgress?> {
    val info = firstOrNull() ?: return ScanRunState.IDLE to null
    val state =
        when (info.state) {
            WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING, WorkInfo.State.BLOCKED -> ScanRunState.RUNNING
            WorkInfo.State.SUCCEEDED -> ScanRunState.SUCCEEDED
            WorkInfo.State.FAILED -> ScanRunState.FAILED
            WorkInfo.State.CANCELLED -> ScanRunState.CANCELLED
        }
    val progress = if (state == ScanRunState.RUNNING) info.progress.toScanProgress() else null
    return state to progress
}
