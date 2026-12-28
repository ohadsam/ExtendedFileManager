package com.efm.filemanager.ui.feature.externalopen

import android.net.Uri
import com.efm.filemanager.data.documenttree.DocumentTreeAccessManager
import com.efm.filemanager.data.documenttree.DocumentTreeRepository
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.ui.feature.browse.BreadcrumbEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExternalOpenPickerState(
    val visible: Boolean = false,
    val breadcrumbs: List<BreadcrumbEntry> = emptyList(),
    val folders: List<FileEntry> = emptyList(),
    val isLoading: Boolean = false,
)

/**
 * [ExternalOpenScreen]'s own destination picker -- the same single-destination shape as
 * [com.efm.filemanager.ui.feature.vault.VaultExportPickerController], but generic over what
 * happens once a folder is confirmed (save a copy, or extract into it), since this screen offers
 * both rather than one fixed action.
 */
class ExternalOpenPickerController(
    private val scope: CoroutineScope,
    private val documentTreeAccessManager: DocumentTreeAccessManager,
    private val documentTreeRepository: DocumentTreeRepository,
    private val onPicked: (Uri) -> Unit,
) {
    private val _pickerState = MutableStateFlow(ExternalOpenPickerState())
    val pickerState: StateFlow<ExternalOpenPickerState> = _pickerState.asStateFlow()

    private var observeJob: Job? = null

    fun open() {
        val root = documentTreeAccessManager.grantedTreeUris().firstOrNull() ?: return
        val rootCrumb = BreadcrumbEntry(root, documentTreeAccessManager.rootLabel(root))
        _pickerState.value = ExternalOpenPickerState(visible = true, breadcrumbs = listOf(rootCrumb))
        observeFolder(root)
    }

    fun navigateInto(entry: FileEntry) {
        if (!entry.isDirectory) return
        val updated = _pickerState.value.breadcrumbs + BreadcrumbEntry(entry.uri, entry.name)
        _pickerState.update { it.copy(breadcrumbs = updated) }
        observeFolder(entry.uri)
    }

    fun navigateToBreadcrumb(index: Int) {
        val breadcrumbs = _pickerState.value.breadcrumbs
        val target = breadcrumbs.getOrNull(index) ?: return
        _pickerState.update { it.copy(breadcrumbs = breadcrumbs.take(index + 1)) }
        observeFolder(target.uri)
    }

    fun dismiss() {
        observeJob?.cancel()
        _pickerState.value = ExternalOpenPickerState()
    }

    fun confirm() {
        val targetUri =
            _pickerState.value.breadcrumbs
                .lastOrNull()
                ?.uri ?: return
        dismiss()
        onPicked(targetUri)
    }

    private fun observeFolder(uri: Uri) {
        observeJob?.cancel()
        _pickerState.update { it.copy(isLoading = true) }
        observeJob =
            scope.launch {
                launch { documentTreeRepository.refresh(uri) }
                documentTreeRepository.observeChildren(uri).collect { files ->
                    _pickerState.update { it.copy(folders = files.filter { entry -> entry.isDirectory }, isLoading = false) }
                }
            }
    }
}
