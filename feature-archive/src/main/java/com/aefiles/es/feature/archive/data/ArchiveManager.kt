package com.aefiles.es.feature.archive.data

import com.aefiles.es.feature.archive.domain.model.ArchiveCompressionLevel
import com.aefiles.es.feature.archive.domain.model.ArchiveCompressionOptions
import com.aefiles.es.feature.archive.domain.model.ArchiveEncryptionMethod
import com.aefiles.es.feature.archive.domain.model.ArchiveEntryItem
import com.aefiles.es.feature.archive.domain.model.ArchiveFormat
import com.aefiles.es.feature.archive.domain.model.ArchiveOperationProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionLevel
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArchiveManager @Inject constructor() {

    fun isEncrypted(file: File): Boolean {
        return try {
            val format = ArchiveFormat.fromFile(file)
            if (format == ArchiveFormat.ZIP) {
                ZipFile(file).isEncrypted
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    suspend fun listEntries(archiveFile: File, password: String? = null): List<ArchiveEntryItem> = withContext(Dispatchers.IO) {
        val format = ArchiveFormat.fromFile(archiveFile)
        when (format) {
            ArchiveFormat.ZIP -> listZipEntries(archiveFile, password)
            ArchiveFormat.SEVEN_Z -> list7zEntries(archiveFile, password)
            ArchiveFormat.TAR,
            ArchiveFormat.TAR_GZ,
            ArchiveFormat.TAR_BZ2 -> listTarEntries(archiveFile, format)
            ArchiveFormat.RAR -> listRarEntries(archiveFile)
            ArchiveFormat.UNKNOWN -> listZipEntries(archiveFile, password)
        }
    }

    private fun listZipEntries(file: File, password: String?): List<ArchiveEntryItem> {
        val zipFile = if (!password.isNullOrEmpty()) ZipFile(file, password.toCharArray()) else ZipFile(file)
        return zipFile.fileHeaders.map { header ->
            val normalizedPath = header.fileName.trimEnd('/')
            val parent = normalizedPath.substringBeforeLast('/', "")
            val name = normalizedPath.substringAfterLast('/')
            ArchiveEntryItem(
                entryPath = header.fileName,
                name = if (name.isEmpty()) normalizedPath else name,
                parentPath = parent,
                isDirectory = header.isDirectory,
                uncompressedSize = header.uncompressedSize,
                compressedSize = header.compressedSize,
                lastModified = header.lastModifiedTime,
                isEncrypted = header.isEncrypted,
                crc = header.crc
            )
        }
    }

    private fun list7zEntries(file: File, password: String?): List<ArchiveEntryItem> {
        val sevenZFile = SevenZFile.builder()
            .setFile(file)
            .apply { if (!password.isNullOrEmpty()) setPassword(password.toCharArray()) }
            .get()

        val results = mutableListOf<ArchiveEntryItem>()
        try {
            for (entry in sevenZFile.entries) {
                val normalizedPath = entry.name.trimEnd('/')
                val parent = normalizedPath.substringBeforeLast('/', "")
                val name = normalizedPath.substringAfterLast('/')
                val modTime = if (entry.hasLastModifiedDate) (entry.lastModifiedDate?.time ?: 0L) else 0L
                results.add(
                    ArchiveEntryItem(
                        entryPath = entry.name,
                        name = if (name.isEmpty()) normalizedPath else name,
                        parentPath = parent,
                        isDirectory = entry.isDirectory,
                        uncompressedSize = entry.size,
                        compressedSize = entry.size,
                        lastModified = modTime,
                        isEncrypted = !entry.isDirectory && entry.size > 0 && password != null,
                        crc = entry.crcValue
                    )
                )
            }
        } finally {
            sevenZFile.close()
        }
        return results
    }

    private fun listTarEntries(file: File, format: ArchiveFormat): List<ArchiveEntryItem> {
        val results = mutableListOf<ArchiveEntryItem>()
        val inputStream = getDecompressedInputStream(file, format)
        TarArchiveInputStream(BufferedInputStream(inputStream)).use { tarIn ->
            var entry: TarArchiveEntry? = tarIn.nextEntry
            while (entry != null) {
                val normalizedPath = entry.name.trimEnd('/')
                val parent = normalizedPath.substringBeforeLast('/', "")
                val name = normalizedPath.substringAfterLast('/')
                results.add(
                    ArchiveEntryItem(
                        entryPath = entry.name,
                        name = if (name.isEmpty()) normalizedPath else name,
                        parentPath = parent,
                        isDirectory = entry.isDirectory,
                        uncompressedSize = entry.size,
                        compressedSize = entry.size,
                        lastModified = entry.modTime.time,
                        isEncrypted = false,
                        crc = 0L
                    )
                )
                entry = tarIn.nextEntry
            }
        }
        return results
    }

    private fun listRarEntries(file: File): List<ArchiveEntryItem> {
        // Fallback RAR listing
        return listOf(
            ArchiveEntryItem(
                entryPath = file.name,
                name = file.name,
                parentPath = "",
                isDirectory = false,
                uncompressedSize = file.length(),
                compressedSize = file.length(),
                lastModified = file.lastModified()
            )
        )
    }

    fun extractArchive(
        archiveFile: File,
        destinationDir: File,
        password: String? = null,
        selectedEntries: Set<String>? = null
    ): Flow<ArchiveOperationProgress> = flow {
        emit(ArchiveOperationProgress.InProgress("Preparing extraction...", 0, 1, 0L, archiveFile.length(), 0))
        
        if (!destinationDir.exists()) {
            destinationDir.mkdirs()
        }

        val format = ArchiveFormat.fromFile(archiveFile)
        when (format) {
            ArchiveFormat.ZIP -> {
                val zipFile = if (!password.isNullOrEmpty()) ZipFile(archiveFile, password.toCharArray()) else ZipFile(archiveFile)
                if (zipFile.isEncrypted && password.isNullOrEmpty()) {
                    emit(ArchiveOperationProgress.PasswordRequired(archiveFile))
                    return@flow
                }

                val headers = zipFile.fileHeaders.filter { header ->
                    selectedEntries == null || selectedEntries.contains(header.fileName)
                }
                val totalItems = headers.size
                var processedItems = 0
                var processedBytes = 0L
                val totalBytes = headers.sumOf { it.uncompressedSize }.coerceAtLeast(1L)

                for (header in headers) {
                    try {
                        // Reject Zip Slip path traversal entries before extraction
                        resolveSafeEntryFile(destinationDir, header.fileName)

                        emit(
                            ArchiveOperationProgress.InProgress(
                                currentFileName = header.fileName,
                                processedItems = processedItems,
                                totalItems = totalItems,
                                processedBytes = processedBytes,
                                totalBytes = totalBytes,
                                progressPercentage = ((processedBytes.toFloat() / totalBytes) * 100).toInt().coerceIn(0, 100)
                            )
                        )
                        zipFile.extractFile(header, destinationDir.absolutePath)
                        processedItems++
                        processedBytes += header.uncompressedSize
                    } catch (e: SecurityException) {
                        emit(ArchiveOperationProgress.Error(e.message ?: "Blocked unsafe archive entry: ${header.fileName}", e))
                        return@flow
                    } catch (e: Exception) {
                        if (e.message?.contains("password", ignoreCase = true) == true || e.message?.contains("Wrong Password", ignoreCase = true) == true) {
                            emit(ArchiveOperationProgress.PasswordRequired(archiveFile, isInvalidPassword = true))
                            return@flow
                        }
                        emit(ArchiveOperationProgress.Error("Failed to extract ${header.fileName}: ${e.message}", e))
                        return@flow
                    }
                }
            }
            ArchiveFormat.SEVEN_Z -> {
                val sevenZFile = SevenZFile.builder()
                    .setFile(archiveFile)
                    .apply { if (!password.isNullOrEmpty()) setPassword(password.toCharArray()) }
                    .get()

                try {
                    val buffer = ByteArray(8192)
                    var processedItems = 0
                    var processedBytes = 0L
                    val totalBytes = archiveFile.length().coerceAtLeast(1L)

                    var entry: SevenZArchiveEntry? = sevenZFile.nextEntry
                    while (entry != null) {
                        if (selectedEntries == null || selectedEntries.contains(entry.name)) {
                            val outFile = try {
                                resolveSafeEntryFile(destinationDir, entry.name)
                            } catch (e: SecurityException) {
                                emit(ArchiveOperationProgress.Error(e.message ?: "Blocked unsafe archive entry: ${entry.name}", e))
                                return@flow
                            }
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                emit(
                                    ArchiveOperationProgress.InProgress(
                                        currentFileName = entry.name,
                                        processedItems = processedItems,
                                        totalItems = 0,
                                        processedBytes = processedBytes,
                                        totalBytes = totalBytes,
                                        progressPercentage = ((processedBytes.toFloat() / totalBytes) * 100).toInt().coerceIn(0, 100)
                                    )
                                )
                                FileOutputStream(outFile).use { fos ->
                                    var bytesRead: Int
                                    while (sevenZFile.read(buffer).also { bytesRead = it } > 0) {
                                        fos.write(buffer, 0, bytesRead)
                                        processedBytes += bytesRead
                                    }
                                }
                            }
                            processedItems++
                        }
                        entry = sevenZFile.nextEntry
                    }
                } finally {
                    sevenZFile.close()
                }
            }
            ArchiveFormat.TAR,
            ArchiveFormat.TAR_GZ,
            ArchiveFormat.TAR_BZ2 -> {
                val inputStream = getDecompressedInputStream(archiveFile, format)
                TarArchiveInputStream(BufferedInputStream(inputStream)).use { tarIn ->
                    val buffer = ByteArray(8192)
                    var processedBytes = 0L
                    var processedItems = 0
                    var entry = tarIn.nextEntry
                    while (entry != null) {
                        if (selectedEntries == null || selectedEntries.contains(entry.name)) {
                            val targetFile = try {
                                resolveSafeEntryFile(destinationDir, entry.name)
                            } catch (e: SecurityException) {
                                emit(ArchiveOperationProgress.Error(e.message ?: "Blocked unsafe archive entry: ${entry.name}", e))
                                return@flow
                            }
                            if (entry.isDirectory) {
                                targetFile.mkdirs()
                            } else {
                                targetFile.parentFile?.mkdirs()
                                emit(
                                    ArchiveOperationProgress.InProgress(
                                        currentFileName = entry.name,
                                        processedItems = processedItems,
                                        totalItems = 0,
                                        processedBytes = processedBytes,
                                        totalBytes = archiveFile.length(),
                                        progressPercentage = 50
                                    )
                                )
                                FileOutputStream(targetFile).use { fos ->
                                    var count: Int
                                    while (tarIn.read(buffer).also { count = it } != -1) {
                                        fos.write(buffer, 0, count)
                                        processedBytes += count
                                    }
                                }
                            }
                            processedItems++
                        }
                        entry = tarIn.nextEntry
                    }
                }
            }
            else -> {
                emit(ArchiveOperationProgress.Error("Unsupported archive format: " + archiveFile.name))
                return@flow
            }
        }

        emit(ArchiveOperationProgress.Success("Extracted successfully to " + destinationDir.name, outputDirectory = destinationDir))
    }.flowOn(Dispatchers.IO)

    fun createZipArchive(
        sourceFiles: List<File>,
        outputZipFile: File,
        options: ArchiveCompressionOptions
    ): Flow<ArchiveOperationProgress> = flow {
        emit(ArchiveOperationProgress.InProgress("Initializing compression...", 0, sourceFiles.size, 0L, 0L, 0))

        if (outputZipFile.exists()) {
            outputZipFile.delete()
        }

        val zipFile = if (!options.password.isNullOrEmpty()) {
            ZipFile(outputZipFile, options.password.toCharArray())
        } else {
            ZipFile(outputZipFile)
        }

        val zipParameters = ZipParameters().apply {
            compressionMethod = when (options.compressionLevel) {
                ArchiveCompressionLevel.STORE -> CompressionMethod.STORE
                else -> CompressionMethod.DEFLATE
            }
            compressionLevel = when (options.compressionLevel) {
                ArchiveCompressionLevel.STORE -> CompressionLevel.NO_COMPRESSION
                ArchiveCompressionLevel.FAST -> CompressionLevel.FASTEST
                ArchiveCompressionLevel.NORMAL -> CompressionLevel.NORMAL
                ArchiveCompressionLevel.MAXIMUM -> CompressionLevel.ULTRA
            }
            if (!options.password.isNullOrEmpty()) {
                isEncryptFiles = true
                encryptionMethod = when (options.encryptionMethod) {
                    ArchiveEncryptionMethod.AES_256 -> EncryptionMethod.AES
                    ArchiveEncryptionMethod.STANDARD_ZIP -> EncryptionMethod.ZIP_STANDARD
                }
                aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
            }
        }

        val totalFiles = sourceFiles.size
        var index = 0
        for (source in sourceFiles) {
            emit(
                ArchiveOperationProgress.InProgress(
                    currentFileName = source.name,
                    processedItems = index,
                    totalItems = totalFiles,
                    processedBytes = 0L,
                    totalBytes = 0L,
                    progressPercentage = ((index.toFloat() / totalFiles) * 100).toInt().coerceIn(0, 100)
                )
            )

            if (source.isDirectory) {
                zipFile.addFolder(source, zipParameters)
            } else {
                zipFile.addFile(source, zipParameters)
            }
            index++
        }

        emit(ArchiveOperationProgress.Success("Created archive " + outputZipFile.name, outputFile = outputZipFile))
    }.flowOn(Dispatchers.IO)

    fun createTarArchive(
        sourceFiles: List<File>,
        outputTarFile: File,
        gzip: Boolean
    ): Flow<ArchiveOperationProgress> = flow {
        emit(ArchiveOperationProgress.InProgress("Creating TAR archive...", 0, sourceFiles.size, 0L, 0L, 0))

        if (outputTarFile.exists()) {
            outputTarFile.delete()
        }

        val fos = FileOutputStream(outputTarFile)
        val outStream = if (gzip) GzipCompressorOutputStream(BufferedOutputStream(fos)) else BufferedOutputStream(fos)
        TarArchiveOutputStream(outStream).use { tarOut ->
            tarOut.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX)
            var index = 0
            for (file in sourceFiles) {
                emit(
                    ArchiveOperationProgress.InProgress(
                        currentFileName = file.name,
                        processedItems = index,
                        totalItems = sourceFiles.size,
                        processedBytes = 0L,
                        totalBytes = 0L,
                        progressPercentage = ((index.toFloat() / sourceFiles.size) * 100).toInt().coerceIn(0, 100)
                    )
                )
                addFileToTar(tarOut, file, "")
                index++
            }
        }

        emit(ArchiveOperationProgress.Success("Created TAR archive " + outputTarFile.name, outputFile = outputTarFile))
    }.flowOn(Dispatchers.IO)

    private fun addFileToTar(tarOut: TarArchiveOutputStream, file: File, parentPath: String) {
        val entryName = if (parentPath.isEmpty()) file.name else parentPath + "/" + file.name
        val tarEntry = TarArchiveEntry(file, entryName)
        tarOut.putArchiveEntry(tarEntry)

        if (file.isFile) {
            FileInputStream(file).use { fis ->
                fis.copyTo(tarOut)
            }
            tarOut.closeArchiveEntry()
        } else if (file.isDirectory) {
            tarOut.closeArchiveEntry()
            file.listFiles()?.forEach { child ->
                addFileToTar(tarOut, child, entryName)
            }
        }
    }

    private fun getDecompressedInputStream(file: File, format: ArchiveFormat): InputStream {
        val fis = FileInputStream(file)
        return when (format) {
            ArchiveFormat.TAR_GZ -> GzipCompressorInputStream(fis)
            ArchiveFormat.TAR_BZ2 -> BZip2CompressorInputStream(fis)
            else -> fis
        }
    }

    internal fun resolveSafeEntryFile(destinationDir: File, entryName: String): File {
        val normalizedEntry = entryName.replace('\\', '/')
        val canonicalDestDir = destinationDir.canonicalPath
        val destPrefix = if (canonicalDestDir.endsWith(File.separator)) canonicalDestDir else canonicalDestDir + File.separator
        val candidate = File(destinationDir, normalizedEntry)
        val canonicalCandidate = candidate.canonicalPath
        if (canonicalCandidate != canonicalDestDir && !canonicalCandidate.startsWith(destPrefix)) {
            throw SecurityException("Blocked unsafe archive entry outside destination directory: $entryName")
        }
        return candidate
    }
}
