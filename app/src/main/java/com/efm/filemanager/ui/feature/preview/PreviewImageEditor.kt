package com.efm.filemanager.ui.feature.preview

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.efm.filemanager.R
import com.efm.filemanager.data.preview.PixelSize
import com.efm.filemanager.data.preview.ViewTransform
import com.efm.filemanager.data.preview.visibleBitmapRegion
import com.efm.filemanager.domain.model.FileEntry
import kotlinx.coroutines.launch

private const val EDIT_MIN_ZOOM = 1f
private const val EDIT_MAX_ZOOM = 5f

/** [PreviewImageEditorCanvas]'s pinch-zoom/pan state, bundled so the canvas stays under detekt's `LongParameterList`. */
private data class ImageTransform(
    val scale: Float = 1f,
    val offset: Offset = Offset.Zero,
)

/**
 * Preview's image "Edit" mode: rotate (90° increments) and "crop to view" (whatever the same
 * pinch-zoom/pan gesture [ImagePreview] already offers currently frames *is* the crop -- no
 * separate drag-handle crop UI to build) over an in-memory working [Bitmap], saved back to
 * [entry]'s own uri only once the user taps the checkmark.
 */
@Composable
internal fun PreviewImageEditor(
    entry: FileEntry,
    viewModel: PreviewViewModel,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    var bitmap by remember(entry.uri) { mutableStateOf<Bitmap?>(null) }
    var transform by remember { mutableStateOf(ImageTransform()) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var isSaving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(entry.uri) { bitmap = viewModel.decodeImageForEditing(entry.uri) }

    Scaffold(
        topBar = {
            PreviewImageEditorTopBar(
                saveEnabled = bitmap != null && !isSaving,
                onDismiss = onDismiss,
                onSave = {
                    val current = bitmap
                    if (current != null) {
                        isSaving = true
                        scope.launch {
                            val saved = viewModel.saveEditedImage(entry, current)
                            isSaving = false
                            saveFailed = !saved
                            if (saved) onSaved()
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            PreviewImageEditorCanvas(
                bitmap = bitmap,
                transform = transform,
                onViewportSizeChanged = { viewportSize = it },
                onTransform = { transform = it },
                modifier = Modifier.weight(1f).fillMaxSize(),
            )
            if (saveFailed) {
                Text(
                    text = stringResource(R.string.operation_failed),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
            PreviewImageEditorActions(
                enabled = bitmap != null && !isSaving,
                onRotate = {
                    bitmap = bitmap?.rotated90()
                    transform = ImageTransform()
                },
                onCrop = {
                    val current = bitmap
                    if (current != null) {
                        bitmap = current.croppedToVisibleRegion(viewportSize, transform)
                        transform = ImageTransform()
                    }
                },
            )
        }
    }
}

@Composable
private fun PreviewImageEditorCanvas(
    bitmap: Bitmap?,
    transform: ImageTransform,
    onViewportSizeChanged: (IntSize) -> Unit,
    onTransform: (ImageTransform) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.onSizeChanged(onViewportSizeChanged)) {
        if (bitmap == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = transform.scale,
                            scaleY = transform.scale,
                            translationX = transform.offset.x,
                            translationY = transform.offset.y,
                        ).pointerInput(bitmap) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (transform.scale * zoom).coerceIn(EDIT_MIN_ZOOM, EDIT_MAX_ZOOM)
                                onTransform(ImageTransform(newScale, transform.offset + pan))
                            }
                        },
            )
        }
    }
}

@Composable
private fun PreviewImageEditorTopBar(
    saveEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close))
            }
        },
        title = { Text(stringResource(R.string.preview_edit_title)) },
        actions = {
            IconButton(onClick = onSave, enabled = saveEnabled) {
                Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.preview_edit_save))
            }
        },
    )
}

@Composable
private fun PreviewImageEditorActions(
    enabled: Boolean,
    onRotate: () -> Unit,
    onCrop: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        IconButton(onClick = onRotate, enabled = enabled) {
            Icon(Icons.Filled.RotateRight, contentDescription = stringResource(R.string.preview_edit_rotate))
        }
        IconButton(onClick = onCrop, enabled = enabled) {
            Icon(Icons.Filled.Crop, contentDescription = stringResource(R.string.preview_edit_crop))
        }
    }
}

private fun Bitmap.rotated90(): Bitmap {
    val matrix = Matrix().apply { postRotate(90f) }
    return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
}

private fun Bitmap.croppedToVisibleRegion(
    viewportSize: IntSize,
    transform: ImageTransform,
): Bitmap {
    val region =
        visibleBitmapRegion(
            bitmapSize = PixelSize(width, height),
            viewportSize = PixelSize(viewportSize.width, viewportSize.height),
            transform = ViewTransform(userScale = transform.scale, offsetX = transform.offset.x, offsetY = transform.offset.y),
        )
    return Bitmap.createBitmap(this, region.left, region.top, region.width, region.height)
}
