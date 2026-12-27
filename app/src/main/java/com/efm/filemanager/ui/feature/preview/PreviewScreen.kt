package com.efm.filemanager.ui.feature.preview

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.efm.filemanager.R
import com.efm.filemanager.domain.model.FavoriteCollection
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.domain.model.FileTag
import com.efm.filemanager.domain.model.PreviewType
import com.efm.filemanager.domain.model.previewType
import com.efm.filemanager.ui.components.ConfirmDangerousActionDialog
import com.efm.filemanager.ui.components.FavoriteCollectionPickerDialog
import com.efm.filemanager.ui.components.MetadataMenuItems
import com.efm.filemanager.ui.components.MetadataQuickActions
import com.efm.filemanager.ui.components.ShareLauncher
import com.efm.filemanager.ui.components.TagPickerDialog
import com.efm.filemanager.ui.feature.filedetails.FileDetailsSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PreviewScreen(
    onNavigateBack: () -> Unit,
    onOpenManageTags: () -> Unit,
    viewModel: PreviewViewModel = hiltViewModel(),
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val current = session
    if (current == null) {
        LaunchedEffect(Unit) { onNavigateBack() }
    } else {
        PreviewContent(session = current, onNavigateBack = onNavigateBack, onOpenManageTags = onOpenManageTags, viewModel = viewModel)
    }
}

private const val SLIDESHOW_INTERVAL_MS = 3_000L

/** [PreviewContent]'s own transient UI state -- kept off its composable's stack to keep the function short. */
private class PreviewUiFlags {
    var tagPickerVisible by mutableStateOf(false)
    var detailsVisible by mutableStateOf(false)
    var collectionPickerVisible by mutableStateOf(false)
    var addToVaultConfirmVisible by mutableStateOf(false)
    var shareVisible by mutableStateOf(false)
    var editingEntry by mutableStateOf<FileEntry?>(null)
    var isSlideshowPlaying by mutableStateOf(false)

    // Bumped whenever the image editor overwrites a uri's bytes in place, so [ImagePreview]'s
    // Coil request key changes and the stale cached bitmap isn't shown after returning from Edit.
    var editVersion by mutableIntStateOf(0)
}

private data class PreviewContentState(
    val session: PreviewSession,
    val pagerState: PagerState,
    val selectedUris: SnapshotStateList<Uri>,
    val flags: PreviewUiFlags,
    val snackbarHostState: SnackbarHostState,
    val onNavigateBack: () -> Unit,
    val viewModel: PreviewViewModel,
)

@Composable
private fun PreviewContent(
    session: PreviewSession,
    onNavigateBack: () -> Unit,
    onOpenManageTags: () -> Unit,
    viewModel: PreviewViewModel,
) {
    val pagerState = rememberPagerState(initialPage = session.startIndex) { session.entries.size }
    val selectedUris = remember { mutableStateListOf<Uri>() }
    val flags = remember { PreviewUiFlags() }
    val snackbarHostState = remember { SnackbarHostState() }

    PreviewSnackbarEffect(viewModel = viewModel, snackbarHostState = snackbarHostState)

    // "Select as you go": once a selection is active, swiping to a new page adds it too,
    // instead of only ever acting on whichever file happens to be on screen right now. Also
    // where every file that ever gets shown in Preview -- tapped in or swiped to -- records
    // itself as opened, Phase 10's secondary "unused" signal.
    LaunchedEffect(pagerState.currentPage) {
        val entry = session.entries.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
        viewModel.metadataActions.recordOpened(entry.uri)
        if (selectedUris.isNotEmpty() && entry.uri !in selectedUris) {
            selectedUris.add(entry.uri)
        }
    }

    LaunchedEffect(flags.isSlideshowPlaying) {
        if (!flags.isSlideshowPlaying) return@LaunchedEffect
        while (true) {
            delay(SLIDESHOW_INTERVAL_MS)
            val next = (pagerState.currentPage + 1) % session.entries.size
            pagerState.animateScrollToPage(next)
        }
    }

    val editingEntry = flags.editingEntry
    if (editingEntry != null) {
        PreviewImageEditor(
            entry = editingEntry,
            viewModel = viewModel,
            onDismiss = { flags.editingEntry = null },
            onSaved = {
                flags.editingEntry = null
                flags.editVersion += 1
            },
        )
    } else {
        PreviewScaffold(PreviewContentState(session, pagerState, selectedUris, flags, snackbarHostState, onNavigateBack, viewModel))

        PreviewDialogsSection(
            flags = flags,
            session = session,
            selectedUris = selectedUris,
            viewModel = viewModel,
            onOpenManageTags = onOpenManageTags,
        )
    }
}

@Composable
private fun PreviewSnackbarEffect(
    viewModel: PreviewViewModel,
    snackbarHostState: SnackbarHostState,
) {
    val operationFailedMessage = stringResource(R.string.operation_failed)
    val unlockLabel = stringResource(R.string.file_details_lock)
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is PreviewEvent.AddToVaultBlockedByLock -> {
                    val message = context.getString(R.string.add_to_vault_blocked_by_lock, event.lockedEntries.size)
                    val result = snackbarHostState.showSnackbar(message = message, actionLabel = unlockLabel)
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.metadataActions.unlock(event.lockedEntries.map { it.uri })
                    }
                }

                PreviewEvent.OperationFailed -> {
                    snackbarHostState.showSnackbar(operationFailedMessage)
                }
            }
        }
    }
}

@Composable
private fun PreviewScaffold(state: PreviewContentState) {
    Scaffold(
        topBar = {
            PreviewTopBar(
                state = state,
                callbacks =
                    PreviewTopBarCallbacks(
                        onNavigateBack = state.onNavigateBack,
                        onAddTag = { state.flags.tagPickerVisible = true },
                        onShowDetails = { state.flags.detailsVisible = true },
                        onNeedsFavoriteCollection = { state.flags.collectionPickerVisible = true },
                        onAddToVault = { state.flags.addToVaultConfirmVisible = true },
                        onShare = { state.flags.shareVisible = true },
                    ),
            )
        },
        snackbarHost = { SnackbarHost(state.snackbarHostState) },
    ) { innerPadding ->
        HorizontalPager(
            state = state.pagerState,
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
        ) { page ->
            val entry = state.session.entries[page]
            PreviewPage(
                entry = entry,
                onLongPress = { if (state.selectedUris.isEmpty()) state.selectedUris.add(entry.uri) },
                editVersion = state.flags.editVersion,
            )
        }
    }
}

@Composable
private fun PreviewDialogsSection(
    flags: PreviewUiFlags,
    session: PreviewSession,
    selectedUris: SnapshotStateList<Uri>,
    viewModel: PreviewViewModel,
    onOpenManageTags: () -> Unit,
) {
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val favoriteCollections by viewModel.favoriteCollections.collectAsStateWithLifecycle()

    if (flags.tagPickerVisible) {
        PreviewTagPickerSheet(
            tags = tags,
            selectedUris = selectedUris,
            viewModel = viewModel,
            onOpenManageTags = onOpenManageTags,
            onDismiss = { flags.tagPickerVisible = false },
        )
    }

    if (flags.detailsVisible) {
        val target = session.entries.firstOrNull { it.uri == selectedUris.firstOrNull() }
        if (target == null) {
            flags.detailsVisible = false
        } else {
            FileDetailsSheet(entry = target, onDismiss = { flags.detailsVisible = false }, onOpenManageTags = onOpenManageTags)
        }
    }

    if (flags.collectionPickerVisible) {
        PreviewCollectionPicker(
            favoriteCollections = favoriteCollections,
            entries = session.entries.filter { it.uri in selectedUris },
            viewModel = viewModel,
            onDismiss = { flags.collectionPickerVisible = false },
        )
    }

    if (flags.addToVaultConfirmVisible) {
        val entries = session.entries.filter { it.uri in selectedUris }
        PreviewAddToVaultConfirmDialog(
            entries = entries,
            onConfirm = {
                viewModel.addToVault(entries)
                selectedUris.clear()
                flags.addToVaultConfirmVisible = false
            },
            onDismiss = { flags.addToVaultConfirmVisible = false },
        )
    }

    PreviewShareLauncherCase(flags = flags, session = session, selectedUris = selectedUris)
}

/** Extracted from [PreviewDialogsSection] to stay under detekt's `LongMethod` threshold. */
@Composable
private fun PreviewShareLauncherCase(
    flags: PreviewUiFlags,
    session: PreviewSession,
    selectedUris: SnapshotStateList<Uri>,
) {
    if (!flags.shareVisible) return
    ShareLauncher(
        entries = session.entries.filter { it.uri in selectedUris },
        onFinished = {
            selectedUris.clear()
            flags.shareVisible = false
        },
    )
}

@Composable
private fun PreviewAddToVaultConfirmDialog(
    entries: List<FileEntry>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmDangerousActionDialog(
        title = stringResource(R.string.add_to_vault_confirm_title),
        message = stringResource(R.string.add_to_vault_confirm_message, entries.size),
        confirmLabel = stringResource(R.string.add_to_vault_confirm_button),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun PreviewCollectionPicker(
    favoriteCollections: List<FavoriteCollection>,
    entries: List<FileEntry>,
    viewModel: PreviewViewModel,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    FavoriteCollectionPickerDialog(
        collections = favoriteCollections,
        onSelect = { collectionId ->
            scope.launch { viewModel.metadataActions.favoriteInto(entries, collectionId) }
            onDismiss()
        },
        onDismiss = onDismiss,
    )
}

private data class PreviewTopBarCallbacks(
    val onNavigateBack: () -> Unit,
    val onAddTag: () -> Unit,
    val onShowDetails: () -> Unit,
    val onNeedsFavoriteCollection: () -> Unit,
    val onAddToVault: () -> Unit,
    val onShare: () -> Unit,
)

private data class PreviewNormalTopBarActions(
    val onStartSelection: () -> Unit,
    val onEdit: (() -> Unit)?,
    val isSlideshowPlaying: Boolean,
    val onToggleSlideshow: (() -> Unit)?,
)

/** Extracted from [PreviewTopBar] to stay under detekt's `LongMethod` threshold. */
private fun previewNormalTopBarActions(
    state: PreviewContentState,
    currentEntry: FileEntry?,
): PreviewNormalTopBarActions {
    val entryCount = state.session.entries.size
    return PreviewNormalTopBarActions(
        onStartSelection = { currentEntry?.let { state.selectedUris.add(it.uri) } },
        onEdit =
            if (currentEntry?.previewType() == PreviewType.IMAGE) {
                { state.flags.editingEntry = currentEntry }
            } else {
                null
            },
        isSlideshowPlaying = state.flags.isSlideshowPlaying,
        onToggleSlideshow =
            if (entryCount > 1) {
                { state.flags.isSlideshowPlaying = !state.flags.isSlideshowPlaying }
            } else {
                null
            },
    )
}

@Composable
private fun PreviewTopBar(
    state: PreviewContentState,
    callbacks: PreviewTopBarCallbacks,
) {
    val scope = rememberCoroutineScope()
    val session = state.session
    val selectedUris = state.selectedUris
    val currentEntry = session.entries.getOrNull(state.pagerState.currentPage)
    val currentUri = currentEntry?.uri
    val currentSelected = currentUri != null && selectedUris.contains(currentUri)

    if (selectedUris.isEmpty()) {
        PreviewNormalTopBar(
            title = currentEntry?.name.orEmpty(),
            onNavigateBack = callbacks.onNavigateBack,
            actions = previewNormalTopBarActions(state, currentEntry),
        )
    } else {
        val actions =
            PreviewSelectionActions(
                onClose = { selectedUris.clear() },
                onToggleCurrent = { currentEntry?.let { toggleSelection(selectedUris, it.uri) } },
                onAddTag = callbacks.onAddTag,
                onToggleFavorite = {
                    val entries = session.entries.filter { it.uri in selectedUris }
                    if (state.viewModel.metadataActions.willFavorite(entries)) {
                        callbacks.onNeedsFavoriteCollection()
                    } else {
                        scope.launch { state.viewModel.metadataActions.toggleFavorite(entries) }
                    }
                },
                onToggleLock = {
                    val entries = session.entries.filter { it.uri in selectedUris }
                    scope.launch { state.viewModel.metadataActions.toggleLock(entries) }
                },
                onAddToVault = callbacks.onAddToVault,
                onShare = callbacks.onShare,
                onShowDetails = if (selectedUris.size == 1) callbacks.onShowDetails else null,
            )
        PreviewSelectionTopBar(
            count = selectedUris.size,
            currentSelected = currentSelected,
            actions = actions,
        )
    }
}

@Composable
private fun PreviewTagPickerSheet(
    tags: List<FileTag>,
    selectedUris: List<Uri>,
    viewModel: PreviewViewModel,
    onOpenManageTags: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    TagPickerDialog(
        tags = tags,
        onApply = { tagIds ->
            val uris = selectedUris.toList()
            scope.launch { tagIds.forEach { tagId -> viewModel.metadataActions.applyTag(uris, tagId) } }
            onDismiss()
        },
        onManageTags = {
            onDismiss()
            onOpenManageTags()
        },
        onDismiss = onDismiss,
    )
}

private fun toggleSelection(
    selected: SnapshotStateList<Uri>,
    uri: Uri,
) {
    if (selected.contains(uri)) selected.remove(uri) else selected.add(uri)
}

@Composable
private fun PreviewNormalTopBar(
    title: String,
    onNavigateBack: () -> Unit,
    actions: PreviewNormalTopBarActions,
) {
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.nav_back))
            }
        },
        title = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        actions = {
            val onEdit = actions.onEdit
            if (onEdit != null) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Crop, contentDescription = stringResource(R.string.preview_edit_title))
                }
            }
            val onToggleSlideshow = actions.onToggleSlideshow
            if (onToggleSlideshow != null) {
                IconButton(onClick = onToggleSlideshow) {
                    val icon = if (actions.isSlideshowPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow
                    val label = if (actions.isSlideshowPlaying) R.string.preview_slideshow_pause else R.string.preview_slideshow_play
                    Icon(icon, contentDescription = stringResource(label))
                }
            }
            IconButton(onClick = actions.onStartSelection) {
                Icon(Icons.Filled.RadioButtonUnchecked, contentDescription = stringResource(R.string.preview_select))
            }
        },
    )
}

@Composable
private fun PreviewSelectionTopBar(
    count: Int,
    currentSelected: Boolean,
    actions: PreviewSelectionActions,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = actions.onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.selection_clear))
            }
        },
        title = { Text(stringResource(R.string.selection_count, count)) },
        actions = {
            IconButton(onClick = actions.onToggleCurrent) {
                val icon = if (currentSelected) Icons.Filled.Check else Icons.Filled.RadioButtonUnchecked
                Icon(icon, contentDescription = stringResource(R.string.preview_select))
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.selection_more_actions))
                }
                PreviewOverflowMenu(
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    quickActions =
                        MetadataQuickActions(
                            onAddTag = actions.onAddTag,
                            onToggleFavorite = actions.onToggleFavorite,
                            onToggleLock = actions.onToggleLock,
                            onShowDetails = actions.onShowDetails,
                        ),
                    onAddToVault = actions.onAddToVault,
                    onShare = actions.onShare,
                )
            }
        },
    )
}

@Composable
private fun PreviewOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    quickActions: MetadataQuickActions,
    onAddToVault: () -> Unit,
    onShare: () -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        val onShowDetails = quickActions.onShowDetails
        if (onShowDetails != null) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.file_details_title)) },
                leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onShowDetails()
                },
            )
        }
        MetadataMenuItems(
            onAddTag = {
                onDismiss()
                quickActions.onAddTag()
            },
            onToggleFavorite = {
                onDismiss()
                quickActions.onToggleFavorite()
            },
            onToggleLock = {
                onDismiss()
                quickActions.onToggleLock()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_add_to_vault)) },
            onClick = {
                onDismiss()
                onAddToVault()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.action_share)) },
            onClick = {
                onDismiss()
                onShare()
            },
        )
    }
}
