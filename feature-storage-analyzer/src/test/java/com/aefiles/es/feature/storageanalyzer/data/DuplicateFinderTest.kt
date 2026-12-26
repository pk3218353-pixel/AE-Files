package com.aefiles.es.feature.storageanalyzer.data

import com.aefiles.es.feature.storageanalyzer.domain.model.AnalyzedFileItem
import com.aefiles.es.feature.storageanalyzer.domain.model.StorageCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DuplicateFinderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun analyzed(file: File) = AnalyzedFileItem(
        file = file,
        name = file.name,
        path = file.absolutePath,
        size = file.length(),
        lastModified = file.lastModified(),
        category = StorageCategory.fromExtension(file.extension)
    )

    @Test
    fun `findDuplicates ignores empty files and unique files`() {
        val e1 = tempFolder.newFile("empty1.txt")
        val e2 = tempFolder.newFile("empty2.txt")
        val u1 = tempFolder.newFile("a.txt").apply { writeText("alpha") }
        val u2 = tempFolder.newFile("b.txt").apply { writeText("bravo") }

        val groups = StorageAnalyzerRepository.findDuplicates(listOf(analyzed(e1), analyzed(e2), analyzed(u1), analyzed(u2)))
        assertTrue(groups.isEmpty())
    }

    @Test
    fun `findDuplicates distinguishes same-head-and-tail large files with different middles`() {
        val baseSize = 200 * 1024
        val contentA = ByteArray(baseSize) { 0x41 }
        val contentB = ByteArray(baseSize) { 0x41 }.apply {
            // Mutate only the middle byte outside both 64 KB head and tail samples
            this[baseSize / 2] = 0x42
        }

        val fileA = tempFolder.newFile("largeA.bin").apply { writeBytes(contentA) }
        val fileB = tempFolder.newFile("largeB.bin").apply { writeBytes(contentB) }

        val groups = StorageAnalyzerRepository.findDuplicates(listOf(analyzed(fileA), analyzed(fileB)))
        assertTrue("Full SHA-256 stage must reject files differing only in the middle", groups.isEmpty())
    }

    @Test
    fun `findDuplicates groups exact duplicates and sorts by reclaimable bytes`() {
        val smallPayload = "dup!".toByteArray()
        val largePayload = ByteArray(4096) { 0x7A }

        val s1 = tempFolder.newFile("s1.txt").apply { writeBytes(smallPayload) }
        val s2 = tempFolder.newFile("s2.txt").apply { writeBytes(smallPayload) }
        val l1 = tempFolder.newFile("l1.bin").apply { writeBytes(largePayload) }
        val l2 = tempFolder.newFile("l2.bin").apply { writeBytes(largePayload) }
        val l3 = tempFolder.newFile("l3.bin").apply { writeBytes(largePayload) }

        val groups = StorageAnalyzerRepository.findDuplicates(
            listOf(analyzed(s1), analyzed(s2), analyzed(l1), analyzed(l2), analyzed(l3))
        )

        assertEquals(2, groups.size)
        // Largest reclaimable group first: 4096 * (3 - 1) = 8192 bytes
        assertEquals(3, groups[0].files.size)
        assertEquals(8192L, groups[0].reclaimableBytes)
        // Second group: 4 * (2 - 1) = 4 bytes
        assertEquals(2, groups[1].files.size)
        assertEquals(4L, groups[1].reclaimableBytes)
    }
}
