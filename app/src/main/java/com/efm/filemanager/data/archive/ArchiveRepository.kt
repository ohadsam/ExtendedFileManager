package com.efm.filemanager.data.archive

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.efm.filemanager.data.documenttree.DocumentTreeRepository
import com.efm.filemanager.data.documenttree.requireSingleDocument
import com.efm.filemanager.data.documenttree.requireTreeDocument
import com.efm.filemanager.data.security.PathGuard
import com.efm.filemanager.domain.model.FileEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject

private const val ZIP_MIME_TYPE = "application/zip"
private const val SEVEN_ZIP_MIME_TYPE = "application/x-7z-compressed"
private const val UNSUPPORTED_FORMAT_MESSAGE = "This archive format isn't supported"

/**
 * Archive create/extract. Zip streams directly against SAF `content://` URIs (no temp-file copy);
 * 7z and RAR need a real seekable file underneath them, so those two stage through the app's own
 * cache dir instead -- see [SevenZipArchiveSupport] and [RarArchiveSupport]. Progress is reported
 * as a running count rather than a percentage -- getting a true total ahead of time would mean
 * reading the whole archive twice, which isn't worth it for the "how many files so far" feedback
 * a progress dialog actually needs.
 */
class ArchiveRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val documentTreeRepository: DocumentTreeRepository,
    ) {
        suspend fun compress(
            entries: List<FileEntry>,
            targetParentUri: Uri,
            archiveName: String,
            format: ArchiveFormat,
            onProgress: (Int) -> Unit,
        ): Result<Unit> =
            runCatching {
                require(format.canCompress) { UNSUPPORTED_FORMAT_MESSAGE }
                withContext(Dispatchers.IO) {
                    PathGuard.checkAllowed(targetParentUri)
                    PathGuard.checkNameAllowed(archiveName)
                    val targetParent = requireTreeDocument(context, targetParentUri)
                    val mimeType = if (format == ArchiveFormat.SEVEN_ZIP) SEVEN_ZIP_MIME_TYPE else ZIP_MIME_TYPE
                    val archiveFile =
                        requireNotNull(targetParent.createFile(mimeType, archiveName)) { "Could not create archive" }
                    val sources = collectCompressSources(entries)
                    when (format) {
                        ArchiveFormat.SEVEN_ZIP -> writeSevenZip(context, archiveFile.uri, sources, onProgress)
                        else -> writeZip(archiveFile.uri, sources, onProgress)
                    }
                    documentTreeRepository.refresh(targetParentUri)
                }
            }

        suspend fun extract(
            archive: FileEntry,
            targetParentUri: Uri,
            conflictPolicy: ConflictPolicy,
            onProgress: (Int) -> Unit,
        ): Result<Unit> =
            runCatching {
                val format = requireNotNull(ArchiveFormat.fromFileName(archive.name)) { UNSUPPORTED_FORMAT_MESSAGE }
                withContext(Dispatchers.IO) {
                    PathGuard.checkAllowed(targetParentUri)
                    val targetParent = requireTreeDocument(context, targetParentUri)
                    when (format) {
                        ArchiveFormat.ZIP -> readZip(archive.uri, targetParent, conflictPolicy, onProgress)
                        ArchiveFormat.SEVEN_ZIP -> readSevenZip(context, archive.uri, targetParent, conflictPolicy, onProgress)
                        ArchiveFormat.RAR -> readRar(context, archive.uri, targetParent, conflictPolicy, onProgress)
                    }
                    documentTreeRepository.refresh(targetParentUri)
                }
            }

        private fun collectCompressSources(entries: List<FileEntry>): List<Pair<String, DocumentFile>> {
            val sources = mutableListOf<Pair<String, DocumentFile>>()
            entries.forEach { entry ->
                if (entry.isDirectory) {
                    collectRecursively(requireTreeDocument(context, entry.uri), entry.name, sources)
                } else {
                    sources.add(entry.name to requireSingleDocument(context, entry.uri))
                }
            }
            return sources
        }

        private fun collectRecursively(
            dir: DocumentFile,
            path: String,
            out: MutableList<Pair<String, DocumentFile>>,
        ) {
            dir.listFiles().forEach { child ->
                val childName = child.name
                if (childName != null) {
                    val childPath = "$path/$childName"
                    if (child.isDirectory) {
                        collectRecursively(child, childPath, out)
                    } else {
                        out.add(childPath to child)
                    }
                }
            }
        }

        private fun writeZip(
            archiveUri: Uri,
            sources: List<Pair<String, DocumentFile>>,
            onProgress: (Int) -> Unit,
        ) {
            context.contentResolver.openOutputStream(archiveUri)?.use { rawOut ->
                ZipOutputStream(rawOut).use { zipOut ->
                    sources.forEachIndexed { index, (path, file) ->
                        zipOut.putNextEntry(ZipEntry(path))
                        context.contentResolver.openInputStream(file.uri)?.use { input -> input.copyTo(zipOut) }
                        zipOut.closeEntry()
                        onProgress(index + 1)
                    }
                }
            }
        }

        private fun readZip(
            archiveUri: Uri,
            targetParent: DocumentFile,
            conflictPolicy: ConflictPolicy,
            onProgress: (Int) -> Unit,
        ) {
            val dirCache = mutableMapOf<String, DocumentFile>()
            context.contentResolver.openInputStream(archiveUri)?.use { rawIn ->
                ZipInputStream(rawIn).use { zipIn ->
                    extractZipEntries(zipIn, targetParent, conflictPolicy, dirCache, onProgress)
                }
            }
        }

        // Split out of readZip so the while/if body isn't nested inside two stream .use{} blocks --
        // that combination alone was enough to trip detekt's NestedBlockDepth.
        private fun extractZipEntries(
            zipIn: ZipInputStream,
            targetParent: DocumentFile,
            conflictPolicy: ConflictPolicy,
            dirCache: MutableMap<String, DocumentFile>,
            onProgress: (Int) -> Unit,
        ) {
            var extractedCount = 0
            var entry = zipIn.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val (parent, fileName) = resolveEntryParent(targetParent, entry.name, dirCache)
                    if (writeEntry(context, parent, fileName, zipIn, conflictPolicy)) extractedCount++
                    onProgress(extractedCount)
                }
                zipIn.closeEntry()
                entry = zipIn.nextEntry
            }
        }
    }
