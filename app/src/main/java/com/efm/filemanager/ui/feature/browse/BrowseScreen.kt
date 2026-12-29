package com.efm.filemanager.ui.feature.browse

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.efm.filemanager.R
import com.efm.filemanager.data.local.CloudUploadEntity
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.domain.model.FileTag
import com.efm.filemanager.domain.model.PreviewType
import com.efm.filemanager.domain.model.previewType
import com.efm.filemanager.domain.query.groupResult
import com.efm.filemanager.ui.components.EmptyState
import com.efm.filemanager.ui.components.EmptyStateAction
import com.efm.filemanager.ui.components.EmptyStateVisual
import com.efm.filemanager.ui.components.FileEntryActions
import com.efm.filemanager.ui.components.GroupedFileList
import com.efm.filemanager.ui.components.isReducedMotionEnabled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun BrowseScreen(
    navActions: BrowseNavActions,
    viewModel: BrowseViewModel = hiltViewModel(),
    archiveViewModel: ArchiveViewModel = hiltViewModel(),
    mediaConversionViewModel: MediaConversionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val treePickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) viewModel.onTreeGranted(uri)
        }
    val selectedUris = remember { mutableStateListOf<Uri>() }
    val dialogState = remember { BrowseScreenDialogState() }
    val selectedEntries = uiState.files.filter { selectedUris.contains(it.uri) }
    val parentUri = uiState.breadcrumbs.lastOrNull()?.uri
    val snackbarHostState = remember { SnackbarHostState() }
    val selectionActions = buildSelectionActions(selectedUris, selectedEntries, viewModel, scope) { dialogState.dialog = it }
    val archiveActions = buildArchiveBarActions(selectedEntries) { dialogState.archiveRequest = it }
    val mediaActions =
        buildMediaConversionBarActions(
            selectedEntries,
            parentUri,
            onConvert = { entry, uri -> mediaConversionViewModel.convert(entry, uri) },
            onExtractAudio = { entry, uri -> mediaConversionViewModel.extractAudio(entry, uri) },
        )
    val selectionBarState = buildSelectionBarState(selectedUris, selectedEntries, selectionActions, archiveActions, mediaActions)

    BrowseSnackbarEffect(viewModel = viewModel, snackbarHostState = snackbarHostState)

    BrowseScaffold(
        inputs = BrowseScaffoldInputs(uiState, tags, selectionBarState, selectedUris, navActions, viewModel),
        onGrantClick = { treePickerLauncher.launch(null) },
        snackbarHostState = snackbarHostState,
        dialogState = dialogState,
    )

    BrowseDialogsSection(
        dialogState = dialogState,
        viewModel = viewModel,
        archiveViewModel = archiveViewModel,
        mediaConversionViewModel = mediaConversionViewModel,
        inputs =
            BrowseDialogsInputs(
                selectedEntries = selectedEntries,
                parentUri = parentUri,
                onOpenManageTags = navActions.onOpenManageTags,
                onSelectionCleared = { selectedUris.clear() },
            ),
    )
}

private data class BrowseScaffoldInputs(
    val uiState: BrowseUiState,
    val tags: List<FileTag>,
    val selectionBarState: SelectionBarState,
    val selectedUris: SnapshotStateList<Uri>,
    val navActions: BrowseNavActions,
    val viewModel: BrowseViewModel,
)

@Composable
private fun BrowseScaffold(
    inputs: BrowseScaffoldInputs,
    onGrantClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
    dialogState: BrowseScreenDialogState,
) {
    val uiState = inputs.uiState
    val navActions = inputs.navActions
    val viewModel = inputs.viewModel
    val scope = rememberCoroutineScope()
    val activeUploads by viewModel.activeUploads.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            BrowseTopBar(
                state = BrowseTopBarState(uiState.breadcrumbs, inputs.selectionBarState, uiState.querySpec, uiState.viewMode, inputs.tags),
                actions =
                    BrowseTopBarActions(
                        onOpenDrawer = navActions.onOpenDrawer,
                        onNavigateToBreadcrumb = viewModel::navigateToBreadcrumb,
                        onQuerySpecChanged = viewModel::updateQuerySpec,
                        onOpenSearch = navActions.onOpenSearch,
                        onViewModeChanged = viewModel::setViewMode,
                    ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            BrowseFab(
                visible = uiState.hasAccess && inputs.selectedUris.isEmpty(),
                onClick = { dialogState.dialog = BrowseDialog.CREATE },
            )
        },
    ) { innerPadding ->
        BrowseScaffoldContent(
            modifier = Modifier.padding(innerPadding),
            inputs = inputs,
            activeUploads = activeUploads,
            onGrantClick = onGrantClick,
            scope = scope,
        )
    }
}

@Composable
private fun BrowseScaffoldContent(
    modifier: Modifier,
    inputs: BrowseScaffoldInputs,
    activeUploads: List<CloudUploadEntity>,
    onGrantClick: () -> Unit,
    scope: CoroutineScope,
) {
    val uiState = inputs.uiState
    val navActions = inputs.navActions
    val viewModel = inputs.viewModel
    Column(modifier = modifier) {
        if (activeUploads.isNotEmpty()) {
            UploadStatusBanner(uploads = activeUploads, onRetry = viewModel::retryUpload, onDismiss = viewModel::dismissUpload)
        }
        val pullToRefreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = viewModel::refresh,
            state = pullToRefreshState,
            indicator = { BrowseRefreshIndicator(isRefreshing = uiState.isRefreshing, state = pullToRefreshState) },
            modifier = Modifier.weight(1f),
        ) {
            BrowseBody(
                uiState = uiState,
                selectedUris = inputs.selectedUris,
                modifier = Modifier.fillMaxSize(),
                actions =
                    BrowseBodyActions(
                        onGrantClick = onGrantClick,
                        onEntryClick = { entry -> onFileEntryTapped(entry, inputs.selectedUris, viewModel, navActions.onOpenPreview) },
                        swipeActions =
                            BrowseSwipeActions(
                                onFavorite = { entry -> scope.launch { viewModel.metadataActions.toggleFavorite(listOf(entry)) } },
                                onDelete = { entry -> viewModel.deleteEntries(listOf(entry)) },
                            ),
                    ),
            )
        }
    }
}

@Composable
private fun BoxScope.BrowseRefreshIndicator(
    isRefreshing: Boolean,
    state: PullToRefreshState,
) {
    if (isRefreshing && !isReducedMotionEnabled()) {
        BrowseRefreshSpinner(modifier = Modifier.align(Alignment.TopCenter))
    } else {
        PullToRefreshDefaults.Indicator(modifier = Modifier.align(Alignment.TopCenter), isRefreshing = isRefreshing, state = state)
    }
}

@Composable
private fun BrowseFab(
    visible: Boolean,
    onClick: () -> Unit,
) {
    if (visible) {
        FloatingActionButton(onClick = onClick) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.create_entry_title))
        }
    }
}

private data class BrowseDialogsInputs(
    val selectedEntries: List<FileEntry>,
    val parentUri: Uri?,
    val onOpenManageTags: () -> Unit,
    val onSelectionCleared: () -> Unit,
)

/** Collects the picker/tags/favorites state [DialogsContext] needs on its own, so [BrowseScreen] doesn't have to. */
@Composable
private fun BrowseDialogsSection(
    dialogState: BrowseScreenDialogState,
    viewModel: BrowseViewModel,
    archiveViewModel: ArchiveViewModel,
    mediaConversionViewModel: MediaConversionViewModel,
    inputs: BrowseDialogsInputs,
) {
    val pickerState by viewModel.picker.pickerState.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val favoriteCollections by viewModel.favoriteCollections.collectAsStateWithLifecycle()
    val context =
        DialogsContext(
            selectedEntries = inputs.selectedEntries,
            pickerState = pickerState,
            parentUri = inputs.parentUri,
            tags = tags,
            favoriteCollections = favoriteCollections,
            onOpenManageTags = inputs.onOpenManageTags,
        )
    BrowseScreenDialogs(dialogState, viewModel, archiveViewModel, context, inputs.onSelectionCleared)
    MediaConversionProgressOverlay(mediaConversionViewModel = mediaConversionViewModel)
}

@Composable
private fun BrowseScreenDialogs(
    dialogState: BrowseScreenDialogState,
    viewModel: BrowseViewModel,
    archiveViewModel: ArchiveViewModel,
    context: DialogsContext,
    onSelectionCleared: () -> Unit,
) {
    val dialogScope = rememberCoroutineScope()
    BrowseDialogs(
        dialog = dialogState.dialog,
        onFinished = {
            dialogState.dialog = null
            onSelectionCleared()
        },
        viewModel = viewModel,
        context = context,
        scope = dialogScope,
    )

    ArchiveDialogsSection(
        request = dialogState.archiveRequest,
        parentUri = context.parentUri,
        archiveViewModel = archiveViewModel,
        selectedEntries = context.selectedEntries,
        onFinished = {
            dialogState.archiveRequest = null
            onSelectionCleared()
        },
    )
}

private fun onFileEntryTapped(
    entry: FileEntry,
    selectedUris: SnapshotStateList<Uri>,
    viewModel: BrowseViewModel,
    onOpenPreview: () -> Unit,
) {
    if (selectedUris.isNotEmpty()) {
        toggleSelection(selectedUris, entry.uri)
    } else if (entry.isDirectory) {
        viewModel.openEntry(entry)
    } else if (entry.previewType() != PreviewType.NONE) {
        viewModel.openPreview(entry)
        onOpenPreview()
    }
}

private fun toggleSelection(
    selected: SnapshotStateList<Uri>,
    uri: Uri,
) {
    if (selected.contains(uri)) selected.remove(uri) else selected.add(uri)
}

private data class BrowseSwipeActions(
    val onFavorite: (FileEntry) -> Unit,
    val onDelete: (FileEntry) -> Unit,
)

/** Bundles all of [BrowseBody]'s callbacks so its own param count stays under detekt's `LongParameterList` threshold. */
private data class BrowseBodyActions(
    val onGrantClick: () -> Unit,
    val onEntryClick: (FileEntry) -> Unit,
    val swipeActions: BrowseSwipeActions,
)

@Composable
private fun BrowseBody(
    uiState: BrowseUiState,
    selectedUris: SnapshotStateList<Uri>,
    modifier: Modifier = Modifier,
    actions: BrowseBodyActions,
) {
    val groups = remember(uiState.files, uiState.querySpec) { uiState.querySpec.groupResult(uiState.files) }
    when {
        !uiState.hasAccess -> {
            GrantAccessEmptyState(modifier = modifier, onGrantClick = actions.onGrantClick)
        }

        uiState.isLoading && uiState.files.isEmpty() -> {
            LoadingState(modifier)
        }

        uiState.files.isEmpty() -> {
            EmptyFolderState(modifier)
        }

        groups.sumOf { it.files.size } == 0 -> {
            NoMatchesState(modifier)
        }

        else -> {
            val inSelectionMode = selectedUris.isNotEmpty()
            GroupedFileList(
                modifier = modifier,
                groups = groups,
                selectedUris = selectedUris,
                viewMode = uiState.viewMode,
                actions =
                    FileEntryActions(
                        onClick = actions.onEntryClick,
                        onLongClick = { entry -> toggleSelection(selectedUris, entry.uri) },
                        onSwipeFavorite = actions.swipeActions.onFavorite.takeUnless { inSelectionMode },
                        onSwipeDelete = actions.swipeActions.onDelete.takeUnless { inSelectionMode },
                    ),
            )
        }
    }
}

@Composable
private fun GrantAccessEmptyState(
    modifier: Modifier = Modifier,
    onGrantClick: () -> Unit,
) {
    EmptyState(
        icon = Icons.Filled.FolderOpen,
        title = stringResource(R.string.grant_access_title),
        modifier = modifier,
        body = stringResource(R.string.grant_access_body),
        action = EmptyStateAction(label = stringResource(R.string.grant_access_button), onClick = onGrantClick),
    )
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyFolderState(modifier: Modifier = Modifier) {
    EmptyState(
        visual =
            EmptyStateVisual.Illustration(
                light = R.drawable.filos_illustration_empty_folder,
                dark = R.drawable.filos_illustration_empty_folder_dark,
            ),
        title = stringResource(R.string.folder_empty),
        modifier = modifier,
    )
}

@Composable
private fun NoMatchesState(modifier: Modifier = Modifier) {
    EmptyState(
        visual =
            EmptyStateVisual.Illustration(
                light = R.drawable.filos_illustration_empty_search,
                dark = R.drawable.filos_illustration_empty_search_dark,
            ),
        title = stringResource(R.string.no_matches),
        modifier = modifier,
    )
}

/** FilOS's own brand spinner, shown in place of the default Material indicator while refreshing. */
@Composable
private fun BrowseRefreshSpinner(modifier: Modifier = Modifier) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.filos_anim_spinner))
    val progress by animateLottieCompositionAsState(composition, iterations = LottieConstants.IterateForever)
    LottieAnimation(composition, progress, modifier = modifier.padding(top = 16.dp).size(40.dp))
}
