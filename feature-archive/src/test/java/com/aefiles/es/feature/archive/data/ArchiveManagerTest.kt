package com.aefiles.es.feature.archive.data

import com.aefiles.es.feature.archive.domain.model.ArchiveCompressionLevel
import com.aefiles.es.feature.archive.domain.model.ArchiveCompressionOptions
import com.aefiles.es.feature.archive.domain.model.ArchiveEncryptionMethod
import com.aefiles.es.feature.archive.domain.model.ArchiveOperationProgress
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ArchiveManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val archiveManager = ArchiveManager()

    @Test
    fun `resolveSafeEntryFile allows nested relative paths and blocks traversal`() {
        val destDir = tempFolder.newFolder("extract")

        val safe = archiveManager.resolveSafeEntryFile(destDir, "nested/dir/file.txt")
        assertTrue(safe.canonicalPath.startsWith(destDir.canonicalPath + File.separator))

        var threwParentTraversal = false
        try {
            archiveManager.resolveSafeEntryFile(destDir, "../escape.txt")
        } catch (e: SecurityException) {
            threwParentTraversal = true
        }
        assertTrue("Expected SecurityException for ../escape.txt", threwParentTraversal)

        var threwBackslashTraversal = false
        try {
            archiveManager.resolveSafeEntryFile(destDir, "..\\..\\windows.txt")
        } catch (e: SecurityException) {
            threwBackslashTraversal = true
        }
        assertTrue("Expected SecurityException for backslash traversal", threwBackslashTraversal)
    }

    @Test
    fun `create list and extract ZIP archive round-trips content`() = runBlocking {
        val srcFile = tempFolder.newFile("hello.txt").apply { writeText("AeFiles ZIP test payload") }
        val zipFile = File(tempFolder.root, "bundle.zip")
        val destDir = tempFolder.newFolder("zip_out")

        val createEvents = archiveManager.createZipArchive(
            sourceFiles = listOf(srcFile),
            outputZipFile = zipFile,
            options = ArchiveCompressionOptions(compressionLevel = ArchiveCompressionLevel.NORMAL)
        ).toList()
        assertTrue(createEvents.last() is ArchiveOperationProgress.Success)
        assertFalse(archiveManager.isEncrypted(zipFile))

        val entries = archiveManager.listEntries(zipFile)
        assertEquals(1, entries.size)
        assertEquals("hello.txt", entries.first().name)

        val extractEvents = archiveManager.extractArchive(zipFile, destDir).toList()
        assertTrue(extractEvents.last() is ArchiveOperationProgress.Success)
        assertEquals("AeFiles ZIP test payload", File(destDir, "hello.txt").readText())
    }

    @Test
    fun `encrypted ZIP reports PasswordRequired without password and extracts with password`() = runBlocking {
        val srcFile = tempFolder.newFile("secret.txt").apply { writeText("Top secret") }
        val zipFile = File(tempFolder.root, "encrypted.zip")
        val destDir = tempFolder.newFolder("enc_out")

        archiveManager.createZipArchive(
            sourceFiles = listOf(srcFile),
            outputZipFile = zipFile,
            options = ArchiveCompressionOptions(
                password = "correct-horse-battery",
                encryptionMethod = ArchiveEncryptionMethod.AES_256
            )
        ).toList()
        assertTrue(archiveManager.isEncrypted(zipFile))

        val noPassEvents = archiveManager.extractArchive(zipFile, destDir).toList()
        assertTrue(noPassEvents.last() is ArchiveOperationProgress.PasswordRequired)

        val passEvents = archiveManager.extractArchive(zipFile, destDir, password = "correct-horse-battery").toList()
        assertTrue(passEvents.last() is ArchiveOperationProgress.Success)
        assertEquals("Top secret", File(destDir, "secret.txt").readText())
    }

    @Test
    fun `create list and extract TAR_GZ archive round-trips content`() = runBlocking {
        val srcDir = tempFolder.newFolder("src_dir")
        File(srcDir, "note.txt").writeText("tar gzip content")
        val tarGzFile = File(tempFolder.root, "bundle.tar.gz")
        val destDir = tempFolder.newFolder("targz_out")

        val createEvents = archiveManager.createTarArchive(listOf(srcDir), tarGzFile, gzip = true).toList()
        assertTrue(createEvents.last() is ArchiveOperationProgress.Success)

        val entries = archiveManager.listEntries(tarGzFile)
        assertTrue(entries.any { it.name == "note.txt" })

        val extractEvents = archiveManager.extractArchive(tarGzFile, destDir).toList()
        assertTrue(extractEvents.last() is ArchiveOperationProgress.Success)
        assertEquals("tar gzip content", File(destDir, "src_dir/note.txt").readText())
    }

    @Test
    fun `extractArchive blocks Zip Slip entry in malicious ZIP`() = runBlocking {
        val evilZip = File(tempFolder.root, "evil.zip")
        val destDir = tempFolder.newFolder("safe_zip_dest")
        val escapedFile = File(tempFolder.root, "pwned_zip.txt")

        ZipOutputStream(FileOutputStream(evilZip)).use { zos ->
            zos.putNextEntry(ZipEntry("../pwned_zip.txt"))
            zos.write("malicious".toByteArray())
            zos.closeEntry()
        }

        val events = archiveManager.extractArchive(evilZip, destDir).toList()
        assertTrue(events.last() is ArchiveOperationProgress.Error)
        assertFalse("Zip Slip file must not be created outside destination", escapedFile.exists())
    }

    @Test
    fun `extractArchive blocks Zip Slip entry in malicious TAR`() = runBlocking {
        val evilTar = File(tempFolder.root, "evil.tar")
        val destDir = tempFolder.newFolder("safe_tar_dest")
        val escapedFile = File(tempFolder.root, "pwned_tar.txt")

        TarArchiveOutputStream(FileOutputStream(evilTar)).use { tos ->
            val payload = "malicious".toByteArray()
            val entry = TarArchiveEntry("../pwned_tar.txt").apply { size = payload.size.toLong() }
            tos.putArchiveEntry(entry)
            tos.write(payload)
            tos.closeArchiveEntry()
        }

        val events = archiveManager.extractArchive(evilTar, destDir).toList()
        assertTrue(events.last() is ArchiveOperationProgress.Error)
        assertFalse("TAR path traversal file must not be created outside destination", escapedFile.exists())
    }

    @Test
    fun `extractArchive returns Error for unsupported RAR format`() = runBlocking {
        val rarFile = tempFolder.newFile("sample.rar")
        val destDir = tempFolder.newFolder("rar_out")

        val events = archiveManager.extractArchive(rarFile, destDir).toList()
        assertTrue(events.last() is ArchiveOperationProgress.Error)
    }
}
