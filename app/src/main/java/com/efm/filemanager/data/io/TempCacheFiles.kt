package com.efm.filemanager.data.io

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File

/**
 * Formats that need random (seekable) access -- 7z and RAR archives, and media transcoding --
 * can't operate directly against a SAF `content://` stream the way zip's sequential read/write
 * can. This stages one side of the operation through a real temp file in the app's own cache
 * dir, which a caller then reads or writes with ordinary [java.io.RandomAccessFile]/file APIs
 * before the result is copied back to or from SAF.
 */
internal suspend fun <T> withTempCacheFile(
    context: Context,
    prefix: String,
    suffix: String,
    block: suspend (File) -> T,
): T {
    val file = File.createTempFile(prefix, suffix, context.cacheDir)
    return try {
        block(file)
    } finally {
        file.delete()
    }
}

internal fun copyUriToFile(
    context: Context,
    source: Uri,
    destination: File,
) {
    context.contentResolver.openInputStream(source)?.use { input ->
        destination.outputStream().use { output -> input.copyTo(output) }
    }
}

internal fun copyFileToDocument(
    context: Context,
    source: File,
    destination: DocumentFile,
) {
    context.contentResolver.openOutputStream(destination.uri)?.use { output ->
        source.inputStream().use { input -> input.copyTo(output) }
    }
}
