package com.efm.filemanager.data.archive

import android.content.Context
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import com.efm.filemanager.data.documenttree.uniqueNameIn
import com.efm.filemanager.data.security.PathTraversalException
import com.efm.filemanager.data.security.isUnsafeName
import java.io.InputStream

private const val DEFAULT_MIME_TYPE = "application/octet-stream"

/** Per-archive-entry extraction logic shared by every readable [ArchiveFormat] (zip, 7z, rar). */
internal fun resolveEntryParent(
    root: DocumentFile,
    entryName: String,
    dirCache: MutableMap<String, DocumentFile>,
): Pair<DocumentFile, String> {
    val segments = entryName.replace('\\', '/').split('/').filter { it.isNotEmpty() }
    if (segments.isEmpty() || segments.any(::isUnsafeName)) throw PathTraversalException(entryName)
    var currentDir = root
    var pathSoFar = ""
    segments.dropLast(1).forEach { segment ->
        pathSoFar = if (pathSoFar.isEmpty()) segment else "$pathSoFar/$segment"
        currentDir =
            dirCache.getOrPut(pathSoFar) {
                val dir = currentDir
                requireNotNull(dir.findFile(segment) ?: dir.createDirectory(segment)) { "Could not create folder $segment" }
            }
    }
    return currentDir to segments.last()
}

internal fun writeEntry(
    context: Context,
    parent: DocumentFile,
    desiredName: String,
    input: InputStream,
    policy: ConflictPolicy,
): Boolean {
    val existing = parent.findFile(desiredName)
    if (existing != null && policy == ConflictPolicy.SKIP) return false
    if (existing != null && policy == ConflictPolicy.OVERWRITE) existing.delete()
    val name = if (existing != null && policy == ConflictPolicy.RENAME) uniqueNameIn(parent, desiredName) else desiredName
    val newFile = parent.createFile(guessMimeType(desiredName), name)
    return if (newFile == null) {
        false
    } else {
        context.contentResolver.openOutputStream(newFile.uri)?.use { output -> input.copyTo(output) }
        true
    }
}

internal fun guessMimeType(fileName: String): String {
    val extension = fileName.substringAfterLast('.', "")
    if (extension.isEmpty()) return DEFAULT_MIME_TYPE
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase()) ?: DEFAULT_MIME_TYPE
}
