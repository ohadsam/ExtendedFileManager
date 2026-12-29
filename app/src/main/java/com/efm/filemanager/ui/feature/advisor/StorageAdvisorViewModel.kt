package com.efm.filemanager.ui.feature.advisor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.efm.filemanager.data.advisor.ADVISOR_SCAN_WORK_NAME
import com.efm.filemanager.data.advisor.AdvisorScanProgress
import com.efm.filemanager.data.advisor.StorageAdvisorRepository
import com.efm.filemanager.data.advisor.StorageAdvisorScanWorker
import com.efm.filemanager.data.advisor.toAdvisorScanProgress
import com.efm.filemanager.data.duplicates.DuplicateScanRepository
import com.efm.filemanager.data.metadata.FileMetadataRepository
import com.efm.filemanager.data.metadata.SelectionMetadataActions
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.domain.model.StorageRecommendation
import com.efm.filemanager.domain.model.StorageRecommendationCategory
import com.efm.filemanager.domain.model.toDuplicateRecommendations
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

sealed interface StorageAdvisorEvent {
    data class CleanedUp(
        val count: Int,
    ) : StorageAdvisorEvent
}

@HiltViewModel
class StorageAdvisorViewModel
    @Inject
    constructor(
        private val workManager: WorkManager,
        private val storageAdvisorRepository: StorageAdvisorRepository,
        private val duplicateScanRepository: DuplicateScanRepository,
        private val previewSessionHolder: PreviewSessionHolder,
        private val fileMetadataRepository: FileMetadataRepository,
        val metadataActions: SelectionMetadataActions,
    ) : ViewModel() {
        val uiState: StateFlow<StorageAdvisorUiState> =
            combine(
                workManager.getWorkInfosForUniqueWorkFlow(ADVISOR_SCAN_WORK_NAME).map { infos -> infos.toRunState() },
                storageAdvisorRepository.observeRecommendations(),
                duplicateScanRepository.observeGroups(),
                fileMetadataRepository.snapshot,
            ) { (runState, progress), recommendations, duplicateGroups, _ ->
                val merged = recommendations + duplicateGroups.toDuplicateRecommendations()
                StorageAdvisorUiState(runState, progress, merged, fileMetadataRepository.resolveStagedEntries())
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StorageAdvisorUiState())

        private val _events = MutableSharedFlow<StorageAdvisorEvent>()
        val events: SharedFlow<StorageAdvisorEvent> = _events.asSharedFlow()

        fun startScan() {
            val request = OneTimeWorkRequestBuilder<StorageAdvisorScanWorker>().build()
            workManager.enqueueUniqueWork(ADVISOR_SCAN_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }

        fun cancelScan() {
            workManager.cancelUniqueWork(ADVISOR_SCAN_WORK_NAME)
        }

        /** Dedupes by uri first -- deleting a file removes every category row for it in one go. */
        fun deleteRecommendations(items: List<StorageRecommendation>) {
            viewModelScope.launch { performDelete(items) }
        }

        /**
         * The "clean up all" entry point -- same deletion as [deleteRecommendations], but emits
         * a completion event so the screen can show the brand success animation.
         */
        fun cleanUpAll(items: List<StorageRecommendation>) {
            viewModelScope.launch {
                val count = items.distinctBy { it.entry.uri }.size
                performDelete(items)
                _events.emit(StorageAdvisorEvent.CleanedUp(count))
            }
        }

        private suspend fun performDelete(items: List<StorageRecommendation>) {
            items.distinctBy { it.entry.uri }.forEach { recommendation ->
                if (recommendation.category == StorageRecommendationCategory.DUPLICATE) {
                    duplicateScanRepository.deleteFile(recommendation.entry)
                } else {
                    storageAdvisorRepository.deleteRecommendation(recommendation)
                }
            }
        }

        fun dismiss(items: List<StorageRecommendation>) {
            viewModelScope.launch {
                items.forEach { recommendation ->
                    if (recommendation.category == StorageRecommendationCategory.DUPLICATE) {
                        duplicateScanRepository.dismiss(recommendation.entry)
                    } else {
                        storageAdvisorRepository.dismiss(recommendation)
                    }
                }
            }
        }

        /** "Mark now, decide later" -- moves selected recommendations into the Staged review list without touching the file. */
        fun stageForLater(entries: List<FileEntry>) {
            viewModelScope.launch { metadataActions.stageForDeletion(entries) }
        }

        fun unstage(entries: List<FileEntry>) {
            viewModelScope.launch { metadataActions.unstage(entries) }
        }

        fun deleteStagedEntries(entries: List<FileEntry>) {
            viewModelScope.launch {
                entries.forEach { entry -> storageAdvisorRepository.deleteStagedEntry(entry) }
            }
        }

        /** Starts a preview session across every previewable recommendation, starting at [tapped]. */
        fun openPreview(
            recommendations: List<StorageRecommendation>,
            tapped: StorageRecommendation,
        ) {
            val session = buildPreviewSession(recommendations.map { it.entry }, tapped.entry) ?: return
            previewSessionHolder.start(session.entries, session.startIndex)
        }

        /** Starts a preview session across every previewable staged entry, starting at [tapped]. */
        fun openStagedPreview(
            entries: List<FileEntry>,
            tapped: FileEntry,
        ) {
            val session = buildPreviewSession(entries, tapped) ?: return
            previewSessionHolder.start(session.entries, session.startIndex)
        }
    }

private fun List<WorkInfo>.toRunState(): Pair<AdvisorScanRunState, AdvisorScanProgress?> {
    val info = firstOrNull() ?: return AdvisorScanRunState.IDLE to null
    val state =
        when (info.state) {
            WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING, WorkInfo.State.BLOCKED -> AdvisorScanRunState.RUNNING
            WorkInfo.State.SUCCEEDED -> AdvisorScanRunState.SUCCEEDED
            WorkInfo.State.FAILED -> AdvisorScanRunState.FAILED
            WorkInfo.State.CANCELLED -> AdvisorScanRunState.CANCELLED
        }
    val progress = if (state == AdvisorScanRunState.RUNNING) info.progress.toAdvisorScanProgress() else null
    return state to progress
}
