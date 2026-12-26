package com.aefiles.es.feature.mediaviewer.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TextFileHelperTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `isTextFile recognizes extensions and extensionless text filenames`() {
        assertTrue(TextFileHelper.isTextFile("notes.txt"))
        assertTrue(TextFileHelper.isTextFile("MainActivity.KT"))
        assertTrue(TextFileHelper.isTextFile("config.yaml"))
        assertTrue(TextFileHelper.isTextFile("README"))
        assertTrue(TextFileHelper.isTextFile("Dockerfile"))
        assertTrue(TextFileHelper.isTextFile(".gitignore"))

        assertFalse(TextFileHelper.isTextFile("video.mp4"))
        assertFalse(TextFileHelper.isTextFile("archive.zip"))
        assertFalse(TextFileHelper.isTextFile("photo.png"))
    }

    @Test
    fun `readTextSafely and saveTextAtomically round-trip UTF-8 content`() {
        val file = tempFolder.newFile("sample.md")
        val initial = "# Hello\nLine 2\nUTF-8 ✓"

        assertTrue(TextFileHelper.saveTextAtomically(file, initial).isSuccess)

        val loaded = TextFileHelper.readTextSafely(file).getOrThrow()
        assertEquals(initial, loaded.content)
        assertFalse(loaded.isTruncated)
        assertEquals(3, loaded.lineCount)

        val updated = "Updated content"
        assertTrue(TextFileHelper.saveTextAtomically(file, updated).isSuccess)
        assertEquals(updated, file.readText(Charsets.UTF_8))
    }

    @Test
    fun `readTextSafely truncates files larger than maxBytes`() {
        val file = tempFolder.newFile("big.log").apply { writeText("0123456789ABCDEF") }

        val loaded = TextFileHelper.readTextSafely(file, maxBytes = 8L).getOrThrow()
        assertTrue(loaded.isTruncated)
        assertEquals(16L, loaded.totalBytes)
        assertEquals("01234567", loaded.content)
    }
}
