package com.aefiles.es.core.data.repository

import android.os.Environment
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Properties
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class TrashItem(
    val id: String,
    val originalPath: String,
    val originalName: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val deletedAt: Long,
    val trashEntryDir: File,
    val payloadFile: File
)

/**
 * Manages a recoverable local Recycle Bin stored under `<root>/.aefiles_trash/`.
 * Each trashed item lives in its own folder with `meta.properties` and `payload`.
 */
@Singleton
class TrashManager @Inject constructor() {

    fun defaultTrashRoot(): File =
        File(Environment.getExternalStorageDirectory(), TRASH_DIR_NAME)

    fun moveToTrash(
        source: File,
        trashRoot: File = defaultTrashRoot()
    ): Result<TrashItem> {
        return try {
            if (!source.exists()) {
                return Result.failure(IllegalArgumentException("File does not exist: ${source.path}"))
            }
            // Prevent moving the trash directory itself or items already inside it
            val canonicalTrash = trashRoot.canonicalPath
            val canonicalSource = source.canonicalPath
            if (canonicalSource == canonicalTrash || canonicalSource.startsWith(canonicalTrash + File.separator)) {
                return Result.failure(IllegalArgumentException("Cannot move trash directory items into trash"))
            }

            val id = UUID.randomUUID().toString()
            val entryDir = File(trashRoot, id)
            if (!entryDir.mkdirs() && !entryDir.exists()) {
                return Result.failure(IllegalStateException("Failed to create trash entry directory"))
            }

            val payload = File(entryDir, PAYLOAD_NAME)
            val isDir = source.isDirectory
            val totalSize = computeSize(source)
            val moved = source.renameTo(payload)
            if (!moved) {
                copyRecursivelySafe(source, payload)
                if (!deleteRecursivelySafe(source)) {
                    deleteRecursivelySafe(entryDir)
                    return Result.failure(IllegalStateException("Copied to trash but failed to remove original: ${source.name}"))
                }
            }

            val deletedAt = System.currentTimeMillis()
            val props = Properties().apply {
                setProperty(PROP_ORIGINAL_PATH, source.absolutePath)
                setProperty(PROP_ORIGINAL_NAME, source.name)
                setProperty(PROP_IS_DIR, isDir.toString())
                setProperty(PROP_SIZE, totalSize.toString())
                setProperty(PROP_DELETED_AT, deletedAt.toString())
            }
            FileOutputStream(File(entryDir, META_FILE_NAME)).use { out ->
                props.store(out, "AeFiles Recycle Bin Entry")
            }

            Result.success(
                TrashItem(
                    id = id,
                    originalPath = source.absolutePath,
                    originalName = source.name,
                    isDirectory = isDir,
                    sizeBytes = totalSize,
                    deletedAt = deletedAt,
                    trashEntryDir = entryDir,
                    payloadFile = payload
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun listTrash(trashRoot: File = defaultTrashRoot()): List<TrashItem> {
        if (!trashRoot.exists() || !trashRoot.isDirectory) return emptyList()
        val entries = trashRoot.listFiles() ?: return emptyList()
        return entries.mapNotNull { entryDir ->
            if (!entryDir.isDirectory) return@mapNotNull null
            val metaFile = File(entryDir, META_FILE_NAME)
            val payload = File(entryDir, PAYLOAD_NAME)
            if (!metaFile.exists() || !payload.exists()) return@mapNotNull null
            try {
                val props = Properties()
                FileInputStream(metaFile).use { props.load(it) }
                val originalPath = props.getProperty(PROP_ORIGINAL_PATH) ?: return@mapNotNull null
                val originalName = props.getProperty(PROP_ORIGINAL_NAME) ?: File(originalPath).name
                val isDir = props.getProperty(PROP_IS_DIR)?.toBoolean() ?: payload.isDirectory
                val size = props.getProperty(PROP_SIZE)?.toLongOrNull() ?: computeSize(payload)
                val deletedAt = props.getProperty(PROP_DELETED_AT)?.toLongOrNull() ?: entryDir.lastModified()
                TrashItem(
                    id = entryDir.name,
                    originalPath = originalPath,
                    originalName = originalName,
                    isDirectory = isDir,
                    sizeBytes = size,
                    deletedAt = deletedAt,
                    trashEntryDir = entryDir,
                    payloadFile = payload
                )
            } catch (e: Exception) {
                null
            }
        }.sortedByDescending { it.deletedAt }
    }

    fun restore(item: TrashItem): Result<File> {
        return try {
            if (!item.payloadFile.exists()) {
                return Result.failure(IllegalStateException("Trashed payload is missing for '${item.originalName}'"))
            }
            val originalFile = File(item.originalPath)
            val parentDir = originalFile.parentFile
                ?: return Result.failure(IllegalStateException("Invalid original parent path"))
            if (!parentDir.exists()) {
                parentDir.mkdirs()
            }

            val destination = LocalFilesRepositoryImpl.getUniqueDestination(parentDir, item.originalName)
            val restored = item.payloadFile.renameTo(destination)
            if (!restored) {
                copyRecursivelySafe(item.payloadFile, destination)
                deleteRecursivelySafe(item.payloadFile)
            }
            deleteRecursivelySafe(item.trashEntryDir)
            Result.success(destination)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deletePermanently(item: TrashItem): Boolean = deleteRecursivelySafe(item.trashEntryDir)

    fun emptyTrash(trashRoot: File = defaultTrashRoot()): Int {
        val items = listTrash(trashRoot)
        var removed = 0
        for (item in items) {
            if (deletePermanently(item)) removed++
        }
        return removed
    }

    private fun computeSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        val children = file.listFiles() ?: return 0L
        return children.sumOf { computeSize(it) }
    }

    private fun copyRecursivelySafe(src: File, dest: File) {
        if (src.isDirectory) {
            if (!dest.mkdirs() && !dest.exists()) {
                throw IllegalStateException("Could not create directory: ${dest.path}")
            }
            val children = src.listFiles() ?: return
            for (child in children) {
                copyRecursivelySafe(child, File(dest, child.name))
            }
        } else {
            FileInputStream(src).use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    output.flush()
                }
            }
        }
    }

    private fun deleteRecursivelySafe(file: File): Boolean {
        if (!file.exists()) return true
        if (file.isDirectory) {
            val children = file.listFiles() ?: emptyArray()
            for (child in children) {
                if (!deleteRecursivelySafe(child)) return false
            }
        }
        return file.delete()
    }

    companion object {
        const val TRASH_DIR_NAME = ".aefiles_trash"
        private const val PAYLOAD_NAME = "payload"
        private const val META_FILE_NAME = "meta.properties"
        private const val PROP_ORIGINAL_PATH = "originalPath"
        private const val PROP_ORIGINAL_NAME = "originalName"
        private const val PROP_IS_DIR = "isDirectory"
        private const val PROP_SIZE = "sizeBytes"
        private const val PROP_DELETED_AT = "deletedAt"
    }
}
