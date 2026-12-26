package com.aefiles.es.core.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FileCategoryTest {

    @Test
    fun `fromExtension classifies common media and archive types case-insensitively`() {
        assertEquals(FileCategory.IMAGE, FileCategory.fromExtension("JPG"))
        assertEquals(FileCategory.IMAGE, FileCategory.fromExtension("webp"))
        assertEquals(FileCategory.VIDEO, FileCategory.fromExtension("mkv"))
        assertEquals(FileCategory.AUDIO, FileCategory.fromExtension("FLAC"))
        assertEquals(FileCategory.DOCUMENT, FileCategory.fromExtension("pdf"))
        assertEquals(FileCategory.ARCHIVE, FileCategory.fromExtension("7z"))
        assertEquals(FileCategory.APK, FileCategory.fromExtension("apks"))
        assertEquals(FileCategory.CODE, FileCategory.fromExtension("kt"))
    }

    @Test
    fun `fromExtension returns OTHER for unknown or empty extensions`() {
        assertEquals(FileCategory.OTHER, FileCategory.fromExtension(""))
        assertEquals(FileCategory.OTHER, FileCategory.fromExtension("unknownext"))
    }

    @Test
    fun `fromExtension currently maps ts to VIDEO before CODE`() {
        // Documents current precedence where VIDEO lists "ts" ahead of CODE
        assertEquals(FileCategory.VIDEO, FileCategory.fromExtension("ts"))
    }
}
