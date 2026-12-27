package com.efm.filemanager.data.preview

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

// A working copy capped at this long side keeps editing (decode, rotate, crop, re-encode) fast
// and memory-safe even for a many-megapixel photo -- Preview's own display is screen-sized
// anyway, so there's no visible quality loss editing at this resolution.
private const val MAX_EDIT_DIMENSION = 2048
private const val JPEG_QUALITY = 92

/**
 * Backs Preview's image "Edit" mode (rotate + crop-to-view): decodes a capped-resolution working
 * copy for editing, then writes the edited result back to the same [Uri] in place via the same
 * `openOutputStream` pattern every other in-place overwrite in this app already uses.
 */
class ImageEditRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        suspend fun decodeForEditing(uri: Uri): Bitmap? =
            withContext(Dispatchers.IO) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
                val options =
                    BitmapFactory.Options().apply {
                        inSampleSize =
                            computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_EDIT_DIMENSION)
                    }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            }

        suspend fun saveEditedImage(
            uri: Uri,
            bitmap: Bitmap,
            mimeType: String?,
        ): Result<Unit> =
            withContext(Dispatchers.IO) {
                runCatching {
                    val format =
                        if (mimeType?.contains("png", ignoreCase = true) ==
                            true
                        ) {
                            Bitmap.CompressFormat.PNG
                        } else {
                            Bitmap.CompressFormat.JPEG
                        }
                    val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("Could not open $uri for writing")
                    stream.use { out -> check(bitmap.compress(format, JPEG_QUALITY, out)) { "Bitmap compression failed" } }
                }
            }
    }

/** The smallest power-of-two sample size that brings [width]x[height] down to at most [maxDimension] on its long side. */
internal fun computeInSampleSize(
    width: Int,
    height: Int,
    maxDimension: Int,
): Int {
    if (width <= 0 || height <= 0 || maxDimension <= 0) return 1
    var sampleSize = 1
    while (width / sampleSize > maxDimension || height / sampleSize > maxDimension) {
        sampleSize *= 2
    }
    return sampleSize
}
