package com.efm.filemanager.ui.feature.externalopen

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExternalFileMetadataTest {
    @Test
    fun `a cursor with no row resolves to nothing`() {
        val cursor = mockk<Cursor> { every { moveToFirst() } returns false }

        assertNull(readFileMetadata(cursor))
    }

    @Test
    fun `a cursor with every column reads name, size, and last-modified`() {
        val cursor =
            cursorWithColumns(
                displayNameIndex = 0,
                sizeIndex = 1,
                lastModifiedIndex = 2,
            ) {
                every { getString(0) } returns "report.pdf"
                every { isNull(1) } returns false
                every { getLong(1) } returns 1_024L
                every { isNull(2) } returns false
                every { getLong(2) } returns 1_700_000_000_000L
            }

        val metadata = readFileMetadata(cursor)

        assertEquals("report.pdf", metadata?.name)
        assertEquals(1_024L, metadata?.size)
        assertEquals(1_700_000_000_000L, metadata?.lastModified)
    }

    @Test
    fun `a sending app's provider missing every column still resolves, with graceful defaults`() {
        val cursor =
            cursorWithColumns(displayNameIndex = -1, sizeIndex = -1, lastModifiedIndex = -1) {}

        val metadata = readFileMetadata(cursor)

        assertNull(metadata?.name)
        assertEquals(0L, metadata?.size)
        assertNull(metadata?.lastModified)
    }

    @Test
    fun `a null size column value falls back to zero rather than crashing`() {
        val cursor =
            cursorWithColumns(displayNameIndex = 0, sizeIndex = 1, lastModifiedIndex = -1) {
                every { getString(0) } returns "note.txt"
                every { isNull(1) } returns true
            }

        assertEquals(0L, readFileMetadata(cursor)?.size)
    }

    @Test
    fun `resolveExternalFile falls back to the given name when the provider can't be queried`() {
        val uri = mockk<Uri>()
        val resolver =
            mockk<ContentResolver> {
                every { query(uri, any(), null, null, null) } returns null
                every { getType(uri) } returns "application/zip"
            }
        val context = mockk<Context> { every { contentResolver } returns resolver }

        val entry = resolveExternalFile(context, uri, fallbackName = "File")

        assertEquals("File", entry.name)
        assertEquals(0L, entry.size)
        assertEquals("application/zip", entry.mimeType)
        assertEquals(false, entry.isDirectory)
    }

    private fun cursorWithColumns(
        displayNameIndex: Int,
        sizeIndex: Int,
        lastModifiedIndex: Int,
        stub: Cursor.() -> Unit,
    ): Cursor =
        mockk<Cursor> {
            every { moveToFirst() } returns true
            every { getColumnIndex(OpenableColumns.DISPLAY_NAME) } returns displayNameIndex
            every { getColumnIndex(OpenableColumns.SIZE) } returns sizeIndex
            every { getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED) } returns lastModifiedIndex
            stub()
        }
}
