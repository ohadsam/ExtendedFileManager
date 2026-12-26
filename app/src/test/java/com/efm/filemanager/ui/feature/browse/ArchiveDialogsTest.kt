package com.efm.filemanager.ui.feature.browse

import com.efm.filemanager.data.archive.ArchiveFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class ArchiveDialogsTest {
    @Test
    fun `name without an extension gets one appended for the chosen format`() {
        assertEquals("Archive.zip", ensureExtension("Archive", ArchiveFormat.ZIP))
        assertEquals("Archive.7z", ensureExtension("Archive", ArchiveFormat.SEVEN_ZIP))
    }

    @Test
    fun `name with a matching extension is left as-is`() {
        assertEquals("Archive.zip", ensureExtension("Archive.zip", ArchiveFormat.ZIP))
    }

    @Test
    fun `name with a different known archive extension is switched to the chosen format`() {
        assertEquals("Archive.7z", ensureExtension("Archive.zip", ArchiveFormat.SEVEN_ZIP))
    }

    @Test
    fun `name with an uppercase extension is normalized`() {
        assertEquals("Archive.zip", ensureExtension("Archive.ZIP", ArchiveFormat.ZIP))
    }
}
