package com.aefiles.es.core.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileHashUtilsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `computeSha256 and computeMd5 match known empty and hello vectors`() {
        val empty = tempFolder.newFile("empty.bin")
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            FileHashUtils.computeSha256(empty)
        )
        assertEquals(
            "d41d8cd98f00b204e9800998ecf8427e",
            FileHashUtils.computeMd5(empty)
        )

        val hello = tempFolder.newFile("hello.txt").apply { writeText("hello") }
        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
            FileHashUtils.computeSha256(hello)
        )
        assertEquals(
            "5d41402abc4b2a76b9719d911017c592",
            FileHashUtils.computeMd5(hello)
        )
    }

    @Test
    fun `computePartialHash matches for identical large files and separates different lengths or tails`() {
        val sample = 128
        val dataA = ByteArray(1024) { 1 }
        val dataB = ByteArray(1024) { 1 }
        val dataTailDiff = ByteArray(1024) { 1 }.apply { this[lastIndex] = 2 }
        val dataLenDiff = ByteArray(1025) { 1 }

        val fileA = tempFolder.newFile("a.bin").apply { writeBytes(dataA) }
        val fileB = tempFolder.newFile("b.bin").apply { writeBytes(dataB) }
        val fileTailDiff = tempFolder.newFile("tail.bin").apply { writeBytes(dataTailDiff) }
        val fileLenDiff = tempFolder.newFile("len.bin").apply { writeBytes(dataLenDiff) }

        assertEquals(
            FileHashUtils.computePartialHash(fileA, sample),
            FileHashUtils.computePartialHash(fileB, sample)
        )
        assertNotEquals(
            FileHashUtils.computePartialHash(fileA, sample),
            FileHashUtils.computePartialHash(fileTailDiff, sample)
        )
        assertNotEquals(
            FileHashUtils.computePartialHash(fileA, sample),
            FileHashUtils.computePartialHash(fileLenDiff, sample)
        )
    }
}
