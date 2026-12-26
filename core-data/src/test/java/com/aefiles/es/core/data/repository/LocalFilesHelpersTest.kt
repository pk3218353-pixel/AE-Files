package com.aefiles.es.core.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LocalFilesHelpersTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `validateSingleName accepts valid names`() {
        assertNull(LocalFilesRepositoryImpl.validateSingleName("Documents"))
        assertNull(LocalFilesRepositoryImpl.validateSingleName("report_2026.pdf"))
        assertNull(LocalFilesRepositoryImpl.validateSingleName(".hidden"))
    }

    @Test
    fun `validateSingleName rejects blank traversal separators and null bytes`() {
        assertNotNull(LocalFilesRepositoryImpl.validateSingleName(""))
        assertNotNull(LocalFilesRepositoryImpl.validateSingleName("   "))
        assertNotNull(LocalFilesRepositoryImpl.validateSingleName("."))
        assertNotNull(LocalFilesRepositoryImpl.validateSingleName(".."))
        assertNotNull(LocalFilesRepositoryImpl.validateSingleName("a/b"))
        assertNotNull(LocalFilesRepositoryImpl.validateSingleName("a\\b"))
        assertNotNull(LocalFilesRepositoryImpl.validateSingleName("bad\u0000name"))
    }

    @Test
    fun `getUniqueDestination appends incrementing counter on collision`() {
        val dir = tempFolder.root
        val first = LocalFilesRepositoryImpl.getUniqueDestination(dir, "photo.jpg")
        assertEquals("photo.jpg", first.name)
        first.createNewFile()

        val second = LocalFilesRepositoryImpl.getUniqueDestination(dir, "photo.jpg")
        assertEquals("photo (1).jpg", second.name)
        second.createNewFile()

        val third = LocalFilesRepositoryImpl.getUniqueDestination(dir, "photo.jpg")
        assertEquals("photo (2).jpg", third.name)

        // Extensionless file
        File(dir, "Makefile").createNewFile()
        assertEquals("Makefile (1)", LocalFilesRepositoryImpl.getUniqueDestination(dir, "Makefile").name)
    }
}
