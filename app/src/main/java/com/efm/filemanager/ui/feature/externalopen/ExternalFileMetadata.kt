package com.efm.filemanager.ui.feature.externalopen

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.efm.filemanager.domain.model.FileEntry

internal data class ExternalFileMetadata(
    val name: String?,
    val size: Long,
    val lastModified: Long?,
)

/**
 * Resolves an incoming, often non-SAF `content://` Uri (handed to [ExternalOpenViewModel] by the
 * system's "Open with" chooser) into a plain [FileEntry] the rest of this app's file machinery
 * already understands -- there's no DocumentsContract document id to look up here, unlike every
 * other [FileEntry] this app builds from its own
 * [com.efm.filemanager.data.documenttree.DocumentTreeRepository] index, so this reads whatever
 * [OpenableColumns]/[DocumentsContract] metadata the sending app's own content provider happens to
 * expose, falling back gracefully per column when it doesn't.
 */
internal fun resolveExternalFile(
    context: Context,
    uri: Uri,
    fallbackName: String,
): FileEntry {
    val columns = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED)
    val metadata = context.contentResolver.query(uri, columns, null, null, null)?.use(::readFileMetadata)
    return FileEntry(
        uri = uri,
        documentId = uri.toString(),
        name = metadata?.name ?: fallbackName,
        isDirectory = false,
        size = metadata?.size ?: 0L,
        lastModified = metadata?.lastModified ?: System.currentTimeMillis(),
        mimeType = context.contentResolver.getType(uri),
        sourceApp = null,
    )
}

internal fun readFileMetadata(cursor: Cursor): ExternalFileMetadata? {
    if (!cursor.moveToFirst()) return null
    return ExternalFileMetadata(
        name = cursor.stringOrNull(OpenableColumns.DISPLAY_NAME),
        size = cursor.longOrNull(OpenableColumns.SIZE) ?: 0L,
        lastModified = cursor.longOrNull(DocumentsContract.Document.COLUMN_LAST_MODIFIED),
    )
}

private fun Cursor.stringOrNull(column: String): String? {
    val index = getColumnIndex(column)
    return if (index >= 0) getString(index) else null
}

private fun Cursor.longOrNull(column: String): Long? {
    val index = getColumnIndex(column)
    return if (index >= 0 && !isNull(index)) getLong(index) else null
}
