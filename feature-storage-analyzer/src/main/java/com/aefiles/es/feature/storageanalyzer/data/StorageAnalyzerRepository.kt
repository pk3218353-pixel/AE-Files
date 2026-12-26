package com.aefiles.es.feature.storageanalyzer.data

import android.os.Environment
import android.os.StatFs
import com.aefiles.es.core.data.util.FileHashUtils
import com.aefiles.es.feature.storageanalyzer.domain.model.AnalyzedFileItem
import com.aefiles.es.feature.storageanalyzer.domain.model.CategoryStorageStats
import com.aefiles.es.feature.storageanalyzer.domain.model.DuplicateFileGroup
import com.aefiles.es.feature.storageanalyzer.domain.model.StorageAnalysisReport
import com.aefiles.es.feature.storageanalyzer.domain.model.StorageCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StorageAnalyzerRepository @Inject constructor() {

    fun scanStorage(): Flow<StorageAnalysisReport> = flow {
        val root = Environment.getExternalStorageDirectory()
        val stat = StatFs(root.path)
        val blockSize = stat.blockSizeLong
        val totalBlocks = stat.blockCountLong
        val availableBlocks = stat.availableBlocksLong

        val totalBytes = totalBlocks * blockSize
        val freeBytes = availableBlocks * blockSize
        val usedBytes = totalBytes - freeBytes
        val usedPercentage = if (totalBytes > 0) ((usedBytes.toDouble() / totalBytes.toDouble()) * 100).toInt() else 0

        val categoryBytesMap = mutableMapOf<StorageCategory, Long>()
        val categoryCountMap = mutableMapOf<StorageCategory, Int>()
        StorageCategory.entries.forEach {
            categoryBytesMap[it] = 0L
            categoryCountMap[it] = 0
        }

        val allFiles = mutableListOf<AnalyzedFileItem>()
        var emptyFoldersCount = 0
        var totalScanned = 0

        emit(
            StorageAnalysisReport(
                totalStorageBytes = totalBytes,
                usedStorageBytes = usedBytes,
                freeStorageBytes = freeBytes,
                usedPercentage = usedPercentage,
                isScanning = true,
                scannedFilesCount = 0
            )
        )

        fun scanDir(dir: File, depth: Int) {
            if (depth > 8) return
            val children = dir.listFiles() ?: return
            if (children.isEmpty()) {
                emptyFoldersCount++
                return
            }

            for (child in children) {
                if (child.name.startsWith(".")) continue
                if (child.isDirectory) {
                    scanDir(child, depth + 1)
                } else if (child.isFile) {
                    val length = child.length()
                    val ext = child.extension
                    val category = StorageCategory.fromExtension(ext)

                    categoryBytesMap[category] = (categoryBytesMap[category] ?: 0L) + length
                    categoryCountMap[category] = (categoryCountMap[category] ?: 0) + 1

                    allFiles.add(
                        AnalyzedFileItem(
                            file = child,
                            name = child.name,
                            path = child.absolutePath,
                            size = length,
                            lastModified = child.lastModified(),
                            category = category
                        )
                    )

                    totalScanned++
                }
            }
        }

        scanDir(root, 0)

        // Calculate Category Storage Stats
        val categoryStats = StorageCategory.entries.map { cat ->
            val bytes = categoryBytesMap[cat] ?: 0L
            val count = categoryCountMap[cat] ?: 0
            val pct = if (usedBytes > 0) (bytes.toFloat() / usedBytes.toFloat()) * 100f else 0f
            CategoryStorageStats(
                category = cat,
                totalBytes = bytes,
                fileCount = count,
                percentageOfUsed = pct
            )
        }.sortedByDescending { it.totalBytes }

        // Top Largest Files (> 20 MB or top 30)
        val largest = allFiles.sortedByDescending { it.size }.take(30)

        // 3-stage duplicate detection: exact size -> partial hash -> full SHA-256
        val duplicateGroups = findDuplicates(allFiles)
        val duplicateCount = duplicateGroups.sumOf { (it.files.size - 1).coerceAtLeast(0) }

        emit(
            StorageAnalysisReport(
                totalStorageBytes = totalBytes,
                usedStorageBytes = usedBytes,
                freeStorageBytes = freeBytes,
                usedPercentage = usedPercentage,
                categories = categoryStats,
                largestFiles = largest,
                emptyFoldersCount = emptyFoldersCount,
                duplicateFilesCount = duplicateCount,
                duplicateGroups = duplicateGroups,
                isScanning = false,
                scannedFilesCount = totalScanned
            )
        )
    }.flowOn(Dispatchers.IO)

    suspend fun getFilesForCategory(category: StorageCategory): List<AnalyzedFileItem> {
        val root = Environment.getExternalStorageDirectory()
        val results = mutableListOf<AnalyzedFileItem>()

        fun scanDir(dir: File, depth: Int) {
            if (depth > 8) return
            val children = dir.listFiles() ?: return
            for (child in children) {
                if (child.name.startsWith(".")) continue
                if (child.isDirectory) {
                    scanDir(child, depth + 1)
                } else if (child.isFile) {
                    val cat = StorageCategory.fromExtension(child.extension)
                    if (cat == category) {
                        results.add(
                            AnalyzedFileItem(
                                file = child,
                                name = child.name,
                                path = child.absolutePath,
                                size = child.length(),
                                lastModified = child.lastModified(),
                                category = cat
                            )
                        )
                    }
                }
            }
        }

        scanDir(root, 0)
        return results.sortedByDescending { it.size }
    }

    fun cleanEmptyFolders(): Int {
        val root = Environment.getExternalStorageDirectory()
        var deletedCount = 0

        fun cleanDir(dir: File, depth: Int) {
            if (depth > 8) return
            val children = dir.listFiles() ?: return
            for (child in children) {
                if (child.isDirectory && !child.name.startsWith(".")) {
                    cleanDir(child, depth + 1)
                    val sub = child.listFiles()
                    if (sub != null && sub.isEmpty()) {
                        if (child.delete()) {
                            deletedCount++
                        }
                    }
                }
            }
        }

        cleanDir(root, 0)
        return deletedCount
    }

    companion object {
        /**
         * Groups duplicate files using a 3-stage pipeline:
         * 1. Exact file size (skipping zero-byte files)
         * 2. Partial SHA-256 fingerprint (head + tail 64 KB)
         * 3. Full SHA-256 digest
         */
        fun findDuplicates(files: List<AnalyzedFileItem>): List<DuplicateFileGroup> {
            val candidatesBySize = files
                .filter { it.size > 0L && it.file.isFile && it.file.canRead() }
                .groupBy { it.size }
                .values
                .filter { it.size >= 2 }

            val results = mutableListOf<DuplicateFileGroup>()

            for (sizeGroup in candidatesBySize) {
                val byPartial = sizeGroup.groupBy { item ->
                    try {
                        FileHashUtils.computePartialHash(item.file)
                    } catch (e: Exception) {
                        null
                    }
                }.filterKeys { it != null }

                for ((_, partialGroup) in byPartial) {
                    if (partialGroup.size < 2) continue

                    val byFullHash = partialGroup.groupBy { item ->
                        try {
                            FileHashUtils.computeSha256(item.file)
                        } catch (e: Exception) {
                            null
                        }
                    }.filterKeys { it != null }

                    for ((hash, exactGroup) in byFullHash) {
                        if (exactGroup.size >= 2 && hash != null) {
                            results.add(
                                DuplicateFileGroup(
                                    sha256 = hash,
                                    sizeBytes = exactGroup.first().size,
                                    files = exactGroup.sortedBy { it.path }
                                )
                            )
                        }
                    }
                }
            }

            return results.sortedByDescending { it.reclaimableBytes }
        }
    }
}
