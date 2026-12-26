package com.aefiles.es.core.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.aefiles.es.core.data.di.IoDispatcher
import com.aefiles.es.core.data.model.FileCategory
import com.aefiles.es.core.data.model.FileOperationProgress
import com.aefiles.es.core.data.model.OperationType
import com.aefiles.es.core.data.model.Resource
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.data.model.StorageStats
import com.aefiles.es.core.data.model.StorageType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

@Singleton
class LocalFilesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : LocalFilesRepository {

    override suspend fun getFiles(directoryPath: String): Resource<List<StorageItem>> =
        withContext(ioDispatcher) {
            try {
                if (directoryPath.startsWith("content://")) {
                    return@withContext getSafFiles(directoryPath)
                }

                val dir = if (directoryPath.isBlank() || directoryPath == "root") {
                    Environment.getExternalStorageDirectory()
                } else {
                    File(directoryPath)
                }

                if (!dir.exists()) {
                    return@withContext Resource.Error("Directory does not exist: $directoryPath")
                }

                if (!dir.canRead()) {
                    return@withContext Resource.Error("Permission denied or directory cannot be read")
                }

                val rawFiles = dir.listFiles() ?: emptyArray()
                val files = rawFiles.map { file ->
                    val isDir = file.isDirectory
                    val ext = if (isDir) "" else file.extension
                    val category = if (isDir) {
                        FileCategory.DIRECTORY
                    } else {
                        FileCategory.fromExtension(ext)
                    }

                    val permissions = if (isDir) {
                        "drwxr-xr-x"
                    } else {
                        if (file.canExecute()) "-rwxr-xr-x" else "-rw-r--r--"
                    }

                    val techTag = when (ext.lowercase()) {
                        "tar.gz", "tgz", "gz", "tar", "zip", "7z", "rar" -> "ARCHIVE"
                        "kdbx", "key", "pem", "keystore" -> "AES-256"
                        "patch", "diff" -> "PATCH"
                        "svg", "ai" -> "VECTOR"
                        "sqlite", "db", "realm" -> "SQLITE"
                        "json", "yaml", "yml", "toml", "xml" -> "CONFIG"
                        "kt", "java", "py", "rs", "cpp", "c", "go", "js", "ts" -> "CODE"
                        "pdf" -> "PDF"
                        "apk", "apks" -> "APK"
                        else -> null
                    }

                    // Do not fabricate SHA-256 checksums from Object.hashCode()
                    val hashBadge: String? = null

                    StorageItem(
                        id = file.absolutePath,
                        name = file.name,
                        path = file.absolutePath,
                        size = if (isDir) 0L else file.length(),
                        lastModified = file.lastModified(),
                        isDirectory = isDir,
                        category = category,
                        storageType = StorageType.LOCAL,
                        childrenCount = if (isDir) file.listFiles()?.size ?: 0 else null,
                        isReadable = file.canRead(),
                        isWritable = file.canWrite(),
                        extension = ext,
                        permissions = permissions,
                        techTag = techTag,
                        hashBadge = hashBadge
                    )
                }.toMutableList()

                val sortedFiles = files.sortedWith(
                    compareByDescending<StorageItem> { it.isDirectory }
                        .thenBy { it.name.lowercase() }
                )

                Resource.Success(sortedFiles)
            } catch (e: Exception) {
                Resource.Error(e.message ?: "Failed to list files", e)
            }
        }

    override fun observeFiles(directoryPath: String): Flow<Resource<List<StorageItem>>> = flow {
        emit(Resource.Loading)
        emit(getFiles(directoryPath))
    }.flowOn(ioDispatcher)

    override suspend fun getRootDirectories(): List<StorageItem> = withContext(ioDispatcher) {
        val roots = mutableListOf<StorageItem>()

        val primaryStorage = Environment.getExternalStorageDirectory()
        if (primaryStorage != null && primaryStorage.exists()) {
            roots.add(
                StorageItem(
                    id = primaryStorage.absolutePath,
                    name = "Internal Storage",
                    path = primaryStorage.absolutePath,
                    isDirectory = true,
                    category = FileCategory.DIRECTORY,
                    storageType = StorageType.LOCAL,
                    childrenCount = primaryStorage.listFiles()?.size ?: 0
                )
            )
        }

        val standardFolders = listOf(
            Environment.DIRECTORY_DOWNLOADS to "Downloads",
            Environment.DIRECTORY_DOCUMENTS to "Documents",
            Environment.DIRECTORY_DCIM to "DCIM / Camera",
            Environment.DIRECTORY_PICTURES to "Pictures",
            Environment.DIRECTORY_MUSIC to "Music",
            Environment.DIRECTORY_MOVIES to "Movies"
        )

        for ((folderType, label) in standardFolders) {
            val publicDir = Environment.getExternalStoragePublicDirectory(folderType)
            if (publicDir != null && publicDir.exists()) {
                roots.add(
                    StorageItem(
                        id = publicDir.absolutePath,
                        name = label,
                        path = publicDir.absolutePath,
                        isDirectory = true,
                        category = FileCategory.DIRECTORY,
                        storageType = StorageType.LOCAL,
                        childrenCount = publicDir.listFiles()?.size ?: 0
                    )
                )
            }
        }

        val externalFilesDirs = context.getExternalFilesDirs(null)
        for (f in externalFilesDirs) {
            if (f != null && primaryStorage != null && !f.absolutePath.startsWith(primaryStorage.absolutePath)) {
                val sdRoot = f.absolutePath.substringBefore("/Android")
                if (File(sdRoot).exists() && roots.none { it.path == sdRoot }) {
                    roots.add(
                        StorageItem(
                            id = sdRoot,
                            name = "SD Card (${File(sdRoot).name})",
                            path = sdRoot,
                            isDirectory = true,
                            category = FileCategory.DIRECTORY,
                            storageType = StorageType.LOCAL,
                            childrenCount = File(sdRoot).listFiles()?.size ?: 0
                        )
                    )
                }
            }
        }

        roots
    }

    override suspend fun getStorageStats(path: String?): StorageStats = withContext(ioDispatcher) {
        try {
            val targetPath = if (path.isNullOrBlank() || path == "root" || path.startsWith("content://")) {
                Environment.getExternalStorageDirectory().absolutePath
            } else {
                path
            }

            val stat = StatFs(targetPath)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val availableBlocks = stat.availableBlocksLong

            val totalBytes = (totalBlocks * blockSize).coerceAtLeast(0L)
            val freeBytes = (availableBlocks * blockSize).coerceAtLeast(0L)
            val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)

            StorageStats(
                totalBytes = totalBytes,
                freeBytes = freeBytes,
                usedBytes = usedBytes,
                appsBytes = 0L,
                mediaBytes = 0L,
                systemBytes = 0L,
                storageTypeLabel = "Internal Storage",
                storageTechnology = "Local",
                filesystemType = "POSIX",
                mountMode = if (File(targetPath).canWrite()) "RW" else "RO",
                nodeName = File(targetPath).name.ifBlank { "storage" }
            )
        } catch (e: Exception) {
            StorageStats(
                totalBytes = 0L,
                freeBytes = 0L,
                usedBytes = 0L,
                appsBytes = 0L,
                mediaBytes = 0L,
                systemBytes = 0L,
                storageTypeLabel = "Internal Storage",
                storageTechnology = "Local",
                filesystemType = "Unknown",
                mountMode = "Unknown",
                nodeName = "storage"
            )
        }
    }

    override suspend fun getMediaStoreFiles(category: FileCategory): Resource<List<StorageItem>> =
        withContext(ioDispatcher) {
            try {
                val collectionUri = when (category) {
                    FileCategory.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    FileCategory.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    FileCategory.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    FileCategory.DOCUMENT, FileCategory.ARCHIVE, FileCategory.APK -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
                        } else {
                            MediaStore.Files.getContentUri("external")
                        }
                    }
                    else -> MediaStore.Files.getContentUri("external")
                }

                val projection = arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.DATA,
                    MediaStore.MediaColumns.SIZE,
                    MediaStore.MediaColumns.DATE_MODIFIED,
                    MediaStore.MediaColumns.MIME_TYPE
                )

                val items = mutableListOf<StorageItem>()
                val cursor = context.contentResolver.query(
                    collectionUri,
                    projection,
                    null,
                    null,
                    "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
                )

                cursor?.use {
                    val idCol = it.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameCol = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val dataCol = it.getColumnIndex(MediaStore.MediaColumns.DATA)
                    val sizeCol = it.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                    val dateCol = it.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                    val mimeCol = it.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)

                    while (it.moveToNext()) {
                        val id = it.getLong(idCol)
                        val name = it.getString(nameCol) ?: "Unknown"
                        val path = if (dataCol != -1) it.getString(dataCol) ?: "" else ""
                        val size = it.getLong(sizeCol)
                        val dateModified = it.getLong(dateCol) * 1000L
                        val mimeType = if (mimeCol != -1) it.getString(mimeCol) else null
                        val itemUri = ContentUris.withAppendedId(collectionUri, id)
                        val ext = name.substringAfterLast('.', "")
                        val cat = FileCategory.fromExtension(ext)

                        items.add(
                            StorageItem(
                                id = itemUri.toString(),
                                name = name,
                                path = path.ifBlank { itemUri.toString() },
                                uriString = itemUri.toString(),
                                size = size,
                                lastModified = dateModified,
                                isDirectory = false,
                                mimeType = mimeType,
                                category = cat,
                                storageType = StorageType.LOCAL,
                                extension = ext,
                                permissions = "-rw-r--r--",
                                techTag = cat.name
                            )
                        )
                    }
                }

                Resource.Success(items)
            } catch (e: Exception) {
                Resource.Error(e.message ?: "Failed to query MediaStore", e)
            }
        }

    override suspend fun getSafFiles(treeUriString: String): Resource<List<StorageItem>> =
        withContext(ioDispatcher) {
            try {
                val uri = Uri.parse(treeUriString)
                val documentFile = DocumentFile.fromTreeUri(context, uri)
                    ?: DocumentFile.fromSingleUri(context, uri)
                    ?: return@withContext Resource.Error("Cannot resolve document from URI: $treeUriString")

                if (!documentFile.exists() || !documentFile.canRead()) {
                    return@withContext Resource.Error("SAF Document does not exist or permission revoked")
                }

                val items = documentFile.listFiles().map { doc ->
                    val isDir = doc.isDirectory
                    val name = doc.name ?: "Unknown"
                    val ext = if (isDir) "" else name.substringAfterLast('.', "")
                    val category = if (isDir) FileCategory.DIRECTORY else FileCategory.fromExtension(ext)

                    StorageItem(
                        id = doc.uri.toString(),
                        name = name,
                        path = doc.uri.toString(),
                        uriString = doc.uri.toString(),
                        size = if (isDir) 0L else doc.length(),
                        lastModified = doc.lastModified(),
                        isDirectory = isDir,
                        mimeType = doc.type,
                        category = category,
                        storageType = StorageType.LOCAL,
                        childrenCount = if (isDir) 0 else null,
                        isReadable = doc.canRead(),
                        isWritable = doc.canWrite(),
                        extension = ext,
                        isSaf = true,
                        permissions = if (isDir) "drwxr-xr-x" else "-rw-r--r--"
                    )
                }.sortedWith(
                    compareByDescending<StorageItem> { it.isDirectory }
                        .thenBy { it.name.lowercase() }
                )

                Resource.Success(items)
            } catch (e: Exception) {
                Resource.Error(e.message ?: "Failed to read SAF files", e)
            }
        }

    override fun copyItems(
        sources: List<StorageItem>,
        targetDirectoryPath: String
    ): Flow<FileOperationProgress> = flow {
        if (sources.isEmpty()) {
            emit(FileOperationProgress.Completed(type = OperationType.COPY, affectedCount = 0, message = "No items selected"))
            return@flow
        }

        val totalCount = countTotalItems(sources)
        emit(
            FileOperationProgress.InProgress(
                type = OperationType.COPY,
                currentFileName = sources.first().name,
                completedCount = 0,
                totalCount = totalCount
            )
        )

        try {
            val targetDir = File(targetDirectoryPath)
            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }

            var processed = 0
            for (source in sources) {
                coroutineContext.ensureActive()
                val srcFile = File(source.path)
                if (!srcFile.exists()) continue

                copyFileOrDirectory(srcFile, targetDir) { currentName ->
                    processed++
                    emit(
                        FileOperationProgress.InProgress(
                            type = OperationType.COPY,
                            currentFileName = currentName,
                            completedCount = processed,
                            totalCount = totalCount
                        )
                    )
                }
            }

            emit(FileOperationProgress.Completed(type = OperationType.COPY, affectedCount = processed, message = "Successfully copied $processed items"))
        } catch (e: Exception) {
            emit(
                FileOperationProgress.Failed(
                    type = OperationType.COPY,
                    message = e.message ?: "Copy operation failed",
                    cause = e
                )
            )
        }
    }.flowOn(ioDispatcher)

    override fun moveItems(
        sources: List<StorageItem>,
        targetDirectoryPath: String
    ): Flow<FileOperationProgress> = flow {
        if (sources.isEmpty()) {
            emit(FileOperationProgress.Completed(type = OperationType.MOVE, affectedCount = 0, message = "No items selected"))
            return@flow
        }

        val totalCount = countTotalItems(sources)
        emit(
            FileOperationProgress.InProgress(
                type = OperationType.MOVE,
                currentFileName = sources.first().name,
                completedCount = 0,
                totalCount = totalCount
            )
        )

        try {
            val targetDir = File(targetDirectoryPath)
            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }

            var processed = 0
            for (source in sources) {
                coroutineContext.ensureActive()
                val srcFile = File(source.path)
                if (!srcFile.exists()) continue

                val destFile = getUniqueDestination(targetDir, srcFile.name)
                val moved = srcFile.renameTo(destFile)

                if (moved) {
                    processed++
                    emit(
                        FileOperationProgress.InProgress(
                            type = OperationType.MOVE,
                            currentFileName = srcFile.name,
                            completedCount = processed,
                            totalCount = totalCount
                        )
                    )
                } else {
                    copyFileOrDirectory(srcFile, targetDir) { currentName ->
                        processed++
                        emit(
                            FileOperationProgress.InProgress(
                                type = OperationType.MOVE,
                                currentFileName = currentName,
                                completedCount = processed,
                                totalCount = totalCount
                            )
                        )
                    }
                    deleteRecursively(srcFile)
                }
            }

            emit(FileOperationProgress.Completed(type = OperationType.MOVE, affectedCount = processed, message = "Successfully moved $processed items"))
        } catch (e: Exception) {
            emit(
                FileOperationProgress.Failed(
                    type = OperationType.MOVE,
                    message = e.message ?: "Move operation failed",
                    cause = e
                )
            )
        }
    }.flowOn(ioDispatcher)

    override fun deleteItems(items: List<StorageItem>): Flow<FileOperationProgress> = flow {
        if (items.isEmpty()) {
            emit(FileOperationProgress.Completed(type = OperationType.DELETE, affectedCount = 0, message = "No items selected"))
            return@flow
        }

        val totalCount = countTotalItems(items)
        emit(
            FileOperationProgress.InProgress(
                type = OperationType.DELETE,
                currentFileName = items.first().name,
                completedCount = 0,
                totalCount = totalCount
            )
        )

        try {
            var processed = 0
            val failedItems = mutableListOf<String>()
            for (item in items) {
                coroutineContext.ensureActive()
                if (item.isSaf && item.uriString != null) {
                    val uri = Uri.parse(item.uriString)
                    val doc = DocumentFile.fromSingleUri(context, uri)
                        ?: DocumentFile.fromTreeUri(context, uri)
                    if (doc?.delete() == true) {
                        processed++
                    } else {
                        failedItems.add(item.name)
                    }
                } else {
                    val file = File(item.path)
                    if (file.exists()) {
                        deleteWithProgress(
                            file = file,
                            failedItems = failedItems
                        ) { name ->
                            processed++
                            emit(
                                FileOperationProgress.InProgress(
                                    type = OperationType.DELETE,
                                    currentFileName = name,
                                    completedCount = processed,
                                    totalCount = totalCount
                                )
                            )
                        }
                    }
                }
            }

            if (failedItems.isNotEmpty()) {
                emit(
                    FileOperationProgress.Failed(
                        type = OperationType.DELETE,
                        message = "Failed to delete ${failedItems.size} item(s): ${failedItems.take(3).joinToString()}"
                    )
                )
            } else {
                emit(FileOperationProgress.Completed(type = OperationType.DELETE, affectedCount = processed, message = "Successfully deleted $processed items"))
            }
        } catch (e: Exception) {
            emit(
                FileOperationProgress.Failed(
                    type = OperationType.DELETE,
                    message = e.message ?: "Delete operation failed",
                    cause = e
                )
            )
        }
    }.flowOn(ioDispatcher)

    override suspend fun renameItem(item: StorageItem, newName: String): Resource<StorageItem> =
        withContext(ioDispatcher) {
            try {
                val nameError = validateSingleName(newName)
                if (nameError != null) {
                    return@withContext Resource.Error(nameError)
                }

                if (item.isSaf && item.uriString != null) {
                    val uri = Uri.parse(item.uriString)
                    val doc = DocumentFile.fromSingleUri(context, uri)
                        ?: DocumentFile.fromTreeUri(context, uri)
                        ?: return@withContext Resource.Error("Cannot access SAF document to rename")

                    val success = doc.renameTo(newName)
                    if (success) {
                        val ext = if (item.isDirectory) "" else newName.substringAfterLast('.', "")
                        val updated = item.copy(
                            name = newName,
                            extension = ext,
                            category = if (item.isDirectory) FileCategory.DIRECTORY else FileCategory.fromExtension(ext)
                        )
                        Resource.Success(updated)
                    } else {
                        Resource.Error("Failed to rename file via SAF")
                    }
                } else {
                    val currentFile = File(item.path)
                    if (!currentFile.exists()) {
                        return@withContext Resource.Error("File does not exist: ${item.path}")
                    }

                    val targetFile = File(currentFile.parentFile, newName)
                    if (targetFile.exists()) {
                        return@withContext Resource.Error("A file with name '$newName' already exists")
                    }

                    val renamed = currentFile.renameTo(targetFile)
                    if (renamed) {
                        val isDir = targetFile.isDirectory
                        val ext = if (isDir) "" else targetFile.extension
                        val updated = item.copy(
                            id = targetFile.absolutePath,
                            name = targetFile.name,
                            path = targetFile.absolutePath,
                            extension = ext,
                            category = if (isDir) FileCategory.DIRECTORY else FileCategory.fromExtension(ext)
                        )
                        Resource.Success(updated)
                    } else {
                        Resource.Error("Failed to rename file '${item.name}' to '$newName'")
                    }
                }
            } catch (e: Exception) {
                Resource.Error(e.message ?: "Failed to rename file", e)
            }
        }

    override suspend fun createDirectory(parentPath: String, name: String): Resource<StorageItem> =
        withContext(ioDispatcher) {
            try {
                val nameError = validateSingleName(name, emptyLabel = "Folder name")
                if (nameError != null) {
                    return@withContext Resource.Error(nameError)
                }

                if (parentPath.startsWith("content://")) {
                    val uri = Uri.parse(parentPath)
                    val parentDoc = DocumentFile.fromTreeUri(context, uri)
                        ?: DocumentFile.fromSingleUri(context, uri)
                        ?: return@withContext Resource.Error("Unable to access parent SAF directory")

                    val newDir = parentDoc.createDirectory(name)
                        ?: return@withContext Resource.Error("Failed to create directory via SAF")

                    val item = StorageItem(
                        id = newDir.uri.toString(),
                        name = name,
                        path = newDir.uri.toString(),
                        uriString = newDir.uri.toString(),
                        isDirectory = true,
                        category = FileCategory.DIRECTORY,
                        storageType = StorageType.LOCAL,
                        childrenCount = 0,
                        isSaf = true,
                        permissions = "drwxr-xr-x"
                    )
                    Resource.Success(item)
                } else {
                    val parentDir = if (parentPath.isBlank() || parentPath == "root") {
                        Environment.getExternalStorageDirectory()
                    } else {
                        File(parentPath)
                    }

                    val newFolder = File(parentDir, name)
                    if (newFolder.exists()) {
                        return@withContext Resource.Error("Folder '$name' already exists")
                    }

                    val success = newFolder.mkdirs()
                    if (success || newFolder.exists()) {
                        val item = StorageItem(
                            id = newFolder.absolutePath,
                            name = newFolder.name,
                            path = newFolder.absolutePath,
                            isDirectory = true,
                            category = FileCategory.DIRECTORY,
                            storageType = StorageType.LOCAL,
                            childrenCount = 0,
                            lastModified = newFolder.lastModified(),
                            permissions = "drwxr-xr-x"
                        )
                        Resource.Success(item)
                    } else {
                        Resource.Error("Failed to create folder '$name'")
                    }
                }
            } catch (e: Exception) {
                Resource.Error(e.message ?: "Failed to create folder", e)
            }
        }

    override fun searchFiles(rootPath: String, query: String): Flow<Resource<List<StorageItem>>> = flow {
        emit(Resource.Loading)
        try {
            val root = if (rootPath.isBlank() || rootPath == "root") {
                Environment.getExternalStorageDirectory()
            } else {
                File(rootPath)
            }

            val matchingItems = mutableListOf<StorageItem>()
            searchRecursively(root, query.trim().lowercase(), matchingItems, maxResults = 200)

            emit(Resource.Success(matchingItems))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Search failed", e))
        }
    }.flowOn(ioDispatcher)

    // ==========================================
    // Helper Methods
    // ==========================================

    private suspend fun searchRecursively(
        dir: File,
        lowerQuery: String,
        results: MutableList<StorageItem>,
        maxResults: Int
    ) {
        if (!dir.exists() || !dir.canRead() || results.size >= maxResults) return
        coroutineContext.ensureActive()

        val files = dir.listFiles() ?: return
        for (file in files) {
            coroutineContext.ensureActive()
            if (results.size >= maxResults) break

            if (file.name.lowercase().contains(lowerQuery)) {
                val isDir = file.isDirectory
                val ext = if (isDir) "" else file.extension
                results.add(
                    StorageItem(
                        id = file.absolutePath,
                        name = file.name,
                        path = file.absolutePath,
                        size = if (isDir) 0L else file.length(),
                        lastModified = file.lastModified(),
                        isDirectory = isDir,
                        category = if (isDir) FileCategory.DIRECTORY else FileCategory.fromExtension(ext),
                        storageType = StorageType.LOCAL,
                        childrenCount = if (isDir) file.listFiles()?.size ?: 0 else null,
                        extension = ext,
                        permissions = if (isDir) "drwxr-xr-x" else "-rw-r--r--"
                    )
                )
            }

            if (file.isDirectory) {
                searchRecursively(file, lowerQuery, results, maxResults)
            }
        }
    }

    private fun countTotalItems(items: List<StorageItem>): Int {
        var count = 0
        for (item in items) {
            count++
            val file = File(item.path)
            if (file.isDirectory) {
                count += countDirectoryChildren(file)
            }
        }
        return count
    }

    private fun countDirectoryChildren(dir: File): Int {
        var count = 0
        val list = dir.listFiles() ?: return 0
        for (f in list) {
            count++
            if (f.isDirectory) {
                count += countDirectoryChildren(f)
            }
        }
        return count
    }

    private suspend fun copyFileOrDirectory(
        src: File,
        targetDir: File,
        onProgress: suspend (String) -> Unit
    ) {
        coroutineContext.ensureActive()
        val dest = getUniqueDestination(targetDir, src.name)

        if (src.isDirectory) {
            dest.mkdirs()
            onProgress(src.name)
            val children = src.listFiles() ?: return
            for (child in children) {
                copyFileOrDirectory(child, dest, onProgress)
            }
        } else {
            copySingleFile(src, dest)
            onProgress(src.name)
        }
    }

    private suspend fun copySingleFile(src: File, dest: File) {
        FileInputStream(src).use { input ->
            FileOutputStream(dest).use { output ->
                val buffer = ByteArray(64 * 1024)
                var bytesRead: Int
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    coroutineContext.ensureActive()
                    output.write(buffer, 0, bytesRead)
                }
                output.flush()
            }
        }
    }

    private suspend fun deleteWithProgress(
        file: File,
        failedItems: MutableList<String>,
        onProgress: suspend (String) -> Unit
    ) {
        coroutineContext.ensureActive()
        if (file.isDirectory) {
            val children = file.listFiles() ?: emptyArray()
            for (child in children) {
                deleteWithProgress(child, failedItems, onProgress)
            }
        }
        if (file.delete() || !file.exists()) {
            onProgress(file.name)
        } else {
            failedItems.add(file.name)
        }
    }

    private fun deleteRecursively(file: File) {
        if (file.isDirectory) {
            val list = file.listFiles() ?: emptyArray()
            for (c in list) {
                deleteRecursively(c)
            }
        }
        file.delete()
    }

    companion object {
        internal fun validateSingleName(name: String, emptyLabel: String = "New name"): String? {
            if (name.isBlank()) return "$emptyLabel cannot be empty"
            if (name == "." || name == "..") return "Invalid name: '$name'"
            if (name.contains('/') || name.contains('\\') || name.contains('\u0000')) {
                return "Name cannot contain path separators or null characters"
            }
            return null
        }

        internal fun getUniqueDestination(targetDir: File, fileName: String): File {
            var targetFile = File(targetDir, fileName)
            if (!targetFile.exists()) return targetFile

            val nameWithoutExt = fileName.substringBeforeLast('.')
            val ext = if (fileName.contains('.')) "." + fileName.substringAfterLast('.') else ""

            var counter = 1
            while (targetFile.exists()) {
                targetFile = File(targetDir, "$nameWithoutExt ($counter)$ext")
                counter++
            }
            return targetFile
        }
    }
}
