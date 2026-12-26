package com.aefiles.es.feature.archive.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchiveFormatTest {

    @Test
    fun `fromFileName recognizes compound and single extensions`() {
        assertEquals(ArchiveFormat.TAR_GZ, ArchiveFormat.fromFileName("backup.tar.gz"))
        assertEquals(ArchiveFormat.TAR_GZ, ArchiveFormat.fromFileName("BACKUP.TGZ"))
        assertEquals(ArchiveFormat.TAR_BZ2, ArchiveFormat.fromFileName("logs.tar.bz2"))
        assertEquals(ArchiveFormat.TAR_BZ2, ArchiveFormat.fromFileName("logs.tbz2"))
        assertEquals(ArchiveFormat.ZIP, ArchiveFormat.fromFileName("files.zip"))
        assertEquals(ArchiveFormat.ZIP, ArchiveFormat.fromFileName("app.apk"))
        assertEquals(ArchiveFormat.SEVEN_Z, ArchiveFormat.fromFileName("bundle.7z"))
        assertEquals(ArchiveFormat.TAR, ArchiveFormat.fromFileName("disk.tar"))
        assertEquals(ArchiveFormat.RAR, ArchiveFormat.fromFileName("legacy.rar"))
        assertEquals(ArchiveFormat.UNKNOWN, ArchiveFormat.fromFileName("notes.txt"))
    }

    @Test
    fun `isArchive returns false for non-archives`() {
        assertTrue(ArchiveFormat.isArchive("photos.zip"))
        assertFalse(ArchiveFormat.isArchive("document.pdf"))
        assertFalse(ArchiveFormat.isArchive("README"))
    }
}
