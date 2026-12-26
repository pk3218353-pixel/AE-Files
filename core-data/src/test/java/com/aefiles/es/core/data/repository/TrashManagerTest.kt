package com.aefiles.es.core.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TrashManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val trashManager = TrashManager()

    @Test
    fun `moveToTrash listTrash and restore round-trip a file`() {
        val trashRoot = File(tempFolder.root, ".aefiles_trash")
        val source = tempFolder.newFile("important.txt").apply { writeText("keep me safe") }

        val moveResult = trashManager.moveToTrash(source, trashRoot)
        assertTrue(moveResult.isSuccess)
        assertFalse(source.exists())

        val items = trashManager.listTrash(trashRoot)
        assertEquals(1, items.size)
        assertEquals("important.txt", items.first().originalName)
        assertEquals(12L, items.first().sizeBytes)

        val restoreResult = trashManager.restore(items.first())
        assertTrue(restoreResult.isSuccess)
        assertEquals("keep me safe", restoreResult.getOrNull()?.readText())
        assertTrue(trashManager.listTrash(trashRoot).isEmpty())
    }

    @Test
    fun `restore avoids overwriting existing file with same name`() {
        val trashRoot = File(tempFolder.root, ".aefiles_trash")
        val original = tempFolder.newFile("dup.txt").apply { writeText("trashed copy") }

        val trashed = trashManager.moveToTrash(original, trashRoot).getOrThrow()
        // Create a new file at the original path before restoring
        File(trashed.originalPath).writeText("new copy")

        val restored = trashManager.restore(trashed).getOrThrow()
        assertEquals("new copy", File(trashed.originalPath).readText())
        assertEquals("trashed copy", restored.readText())
        assertEquals("dup (1).txt", restored.name)
    }

    @Test
    fun `moveToTrash supports directories and emptyTrash clears entries`() {
        val trashRoot = File(tempFolder.root, ".aefiles_trash")
        val dir = tempFolder.newFolder("old_project")
        File(dir, "a.txt").writeText("hello")
        val file2 = tempFolder.newFile("temp.log").apply { writeText("log") }

        assertTrue(trashManager.moveToTrash(dir, trashRoot).isSuccess)
        assertTrue(trashManager.moveToTrash(file2, trashRoot).isSuccess)
        assertEquals(2, trashManager.listTrash(trashRoot).size)

        val removed = trashManager.emptyTrash(trashRoot)
        assertEquals(2, removed)
        assertTrue(trashManager.listTrash(trashRoot).isEmpty())
    }

    @Test
    fun `moveToTrash rejects items already inside trash root`() {
        val trashRoot = File(tempFolder.root, ".aefiles_trash").apply { mkdirs() }
        val inner = File(trashRoot, "inner.txt").apply { writeText("x") }

        assertTrue(trashManager.moveToTrash(inner, trashRoot).isFailure)
    }
}
