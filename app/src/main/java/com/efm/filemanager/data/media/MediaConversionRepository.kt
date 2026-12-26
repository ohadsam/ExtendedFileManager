package com.efm.filemanager.data.media

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.efm.filemanager.data.documenttree.requireTreeDocument
import com.efm.filemanager.data.io.copyFileToDocument
import com.efm.filemanager.data.io.withTempCacheFile
import com.efm.filemanager.data.security.PathGuard
import com.efm.filemanager.domain.model.FileCategory
import com.efm.filemanager.domain.model.FileEntry
import com.efm.filemanager.domain.model.category
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val UNSUPPORTED_MESSAGE = "Only video and audio files can be converted"
private const val NOT_A_VIDEO_MESSAGE = "Only video files have an audio track to extract"
private const val PROGRESS_POLL_INTERVAL_MS = 300L

/**
 * Transcodes a video to MP4/H.264 or an audio file to AAC/M4A using Android's own [Transformer]
 * (part of Media3 -- the app already pulls in `media3-exoplayer` for preview playback, so this
 * is the same codec stack, not a separate native library). Deliberately not a general
 * format-to-format converter -- see docs/PLAN.md's Phase 20 note on why this stays scoped to
 * whatever Android's own encoders already support, rather than bundling something like FFmpeg.
 *
 * [extractAudio] shares the same [export]/[runTransform] path, swapping in an [EditedMediaItem]
 * with its video track removed instead of a plain [MediaItem] -- [Transformer] accepts either.
 *
 * [Transformer] must be created and driven from a single thread that has a [android.os.Looper]
 * (its own Javadoc: "Transformer instances must be accessed from a single application thread"),
 * so [runTransform] hops to [Dispatchers.Main] rather than running on [Dispatchers.IO] like the
 * rest of this repository. Its output must be a local file path, not a SAF `content://` [Uri],
 * so the result is staged through a temp cache file and then copied into the real destination --
 * the same pattern `data.archive.SevenZipArchiveSupport` uses for 7z.
 */
@UnstableApi
class MediaConversionRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        suspend fun convert(
            source: FileEntry,
            targetParentUri: Uri,
            onProgress: (Int) -> Unit,
        ): Result<Unit> =
            runCatching {
                val isVideo =
                    when (source.category()) {
                        FileCategory.VIDEO -> true
                        FileCategory.AUDIO -> false
                        else -> error(UNSUPPORTED_MESSAGE)
                    }
                val outputExtension = if (isVideo) "mp4" else "m4a"
                val editedMediaItem = EditedMediaItem.Builder(MediaItem.fromUri(source.uri)).build()
                export(source, targetParentUri, outputExtension, editedMediaItem, onProgress)
            }

        suspend fun extractAudio(
            source: FileEntry,
            targetParentUri: Uri,
            onProgress: (Int) -> Unit,
        ): Result<Unit> =
            runCatching {
                if (source.category() != FileCategory.VIDEO) error(NOT_A_VIDEO_MESSAGE)
                val editedMediaItem =
                    EditedMediaItem
                        .Builder(MediaItem.fromUri(source.uri))
                        .setRemoveVideo(true)
                        .build()
                export(source, targetParentUri, "m4a", editedMediaItem, onProgress)
            }

        private suspend fun export(
            source: FileEntry,
            targetParentUri: Uri,
            outputExtension: String,
            editedMediaItem: EditedMediaItem,
            onProgress: (Int) -> Unit,
        ) {
            val outputMimeType = if (outputExtension == "mp4") "video/mp4" else "audio/mp4"
            val outputName = "${source.name.substringBeforeLast('.')}.$outputExtension"
            withContext(Dispatchers.IO) {
                PathGuard.checkAllowed(targetParentUri)
                val targetParent = requireTreeDocument(context, targetParentUri)
                val outputFile = requireNotNull(targetParent.createFile(outputMimeType, outputName)) { "Could not create output file" }
                withTempCacheFile(context, "efm_convert_", ".$outputExtension") { tempFile ->
                    runTransform(context, editedMediaItem, tempFile.absolutePath, onProgress)
                    copyFileToDocument(context, tempFile, outputFile)
                }
            }
        }

        private suspend fun runTransform(
            context: Context,
            editedMediaItem: EditedMediaItem,
            outputPath: String,
            onProgress: (Int) -> Unit,
        ) = withContext(Dispatchers.Main) {
            coroutineScope {
                suspendCancellableCoroutine { continuation ->
                    val transformer = Transformer.Builder(context).build()
                    val progressJob = launch { pollProgress(transformer, onProgress) }
                    transformer.addListener(
                        object : Transformer.Listener {
                            override fun onCompleted(
                                composition: Composition,
                                exportResult: ExportResult,
                            ) {
                                progressJob.cancel()
                                transformer.removeAllListeners()
                                continuation.resume(Unit)
                            }

                            override fun onError(
                                composition: Composition,
                                exportResult: ExportResult,
                                exportException: ExportException,
                            ) {
                                progressJob.cancel()
                                transformer.removeAllListeners()
                                continuation.resumeWithException(exportException)
                            }
                        },
                    )
                    continuation.invokeOnCancellation {
                        progressJob.cancel()
                        transformer.cancel()
                    }
                    transformer.start(editedMediaItem, outputPath)
                }
            }
        }

        private suspend fun pollProgress(
            transformer: Transformer,
            onProgress: (Int) -> Unit,
        ) {
            val progressHolder = ProgressHolder()
            while (coroutineContext.isActive) {
                if (transformer.getProgress(progressHolder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(progressHolder.progress)
                }
                delay(PROGRESS_POLL_INTERVAL_MS)
            }
        }
    }
