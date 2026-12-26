package com.efm.filemanager.data.archive

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.efm.filemanager.data.io.copyFileToDocument
import com.efm.filemanager.data.io.copyUriToFile
import com.efm.filemanager.data.io.withTempCacheFile
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile

/**
 * 7z needs seekable random access to both read and write (its central directory sits at the end
 * of the file), unlike zip's purely sequential [java.util.zip.ZipOutputStream]/[java.util.zip.ZipInputStream].
 * So both directions stage through a real temp file in the app's own cache dir rather than
 * streaming straight against a SAF `content://` [Uri].
 */
internal suspend fun writeSevenZip(
    context: Context,
    archiveUri: Uri,
    sources: List<Pair<String, DocumentFile>>,
    onProgress: (Int) -> Unit,
) {
    withTempCacheFile(context, "efm_archive_", ".7z") { tempFile ->
        SevenZOutputFile(tempFile).use { sevenZOut ->
            sources.forEachIndexed { index, (path, file) ->
                sevenZOut.putArchiveEntry(SevenZArchiveEntry().apply { name = path })
                context.contentResolver.openInputStream(file.uri)?.use { input -> sevenZOut.write(input) }
                sevenZOut.closeArchiveEntry()
                onProgress(index + 1)
            }
        }
        copyFileToDocument(context, tempFile, requireNotNull(DocumentFile.fromSingleUri(context, archiveUri)))
    }
}

internal suspend fun readSevenZip(
    context: Context,
    archiveUri: Uri,
    targetParent: DocumentFile,
    conflictPolicy: ConflictPolicy,
    onProgress: (Int) -> Unit,
) {
    withTempCacheFile(context, "efm_extract_", ".7z") { tempFile ->
        copyUriToFile(context, archiveUri, tempFile)
        val dirCache = mutableMapOf<String, DocumentFile>()
        var extractedCount = 0
        SevenZFile(tempFile).use { sevenZFile ->
            var entry = sevenZFile.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val (parent, fileName) = resolveEntryParent(targetParent, entry.name, dirCache)
                    sevenZFile.getInputStream(entry).use { input ->
                        if (writeEntry(context, parent, fileName, input, conflictPolicy)) extractedCount++
                    }
                    onProgress(extractedCount)
                }
                entry = sevenZFile.nextEntry
            }
        }
    }
}
