package com.efm.filemanager.data.archive

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.efm.filemanager.data.io.copyUriToFile
import com.efm.filemanager.data.io.withTempCacheFile
import com.github.junrar.Archive

/**
 * RAR has no free, legal writer, only a reader (junrar) -- see [ArchiveFormat.RAR]. Like 7z, RAR
 * needs random access to its own file, so the SAF source is staged through a temp file first.
 */
internal suspend fun readRar(
    context: Context,
    archiveUri: Uri,
    targetParent: DocumentFile,
    conflictPolicy: ConflictPolicy,
    onProgress: (Int) -> Unit,
) {
    withTempCacheFile(context, "efm_extract_", ".rar") { tempFile ->
        copyUriToFile(context, archiveUri, tempFile)
        val dirCache = mutableMapOf<String, DocumentFile>()
        var extractedCount = 0
        Archive(tempFile).use { archive ->
            archive.fileHeaders.forEach { header ->
                if (!header.isDirectory) {
                    val (parent, fileName) = resolveEntryParent(targetParent, header.fileName, dirCache)
                    archive.getInputStream(header).use { input ->
                        if (writeEntry(context, parent, fileName, input, conflictPolicy)) extractedCount++
                    }
                    onProgress(extractedCount)
                }
            }
        }
    }
}
