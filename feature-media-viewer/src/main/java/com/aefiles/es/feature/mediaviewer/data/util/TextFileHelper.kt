package com.aefiles.es.feature.mediaviewer.data.util

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale

data class TextLoadResult(
    val content: String,
    val isTruncated: Boolean,
    val totalBytes: Long,
    val lineCount: Int
)

object TextFileHelper {

    const val MAX_EDITABLE_BYTES: Long = 2L * 1024 * 1024

    val TEXT_EXTENSIONS: Set<String> = setOf(
        "txt", "md", "markdown", "log", "csv", "tsv", "rtf",
        "json", "xml", "yaml", "yml", "toml", "ini", "cfg", "conf", "properties", "env",
        "kt", "kts", "java", "py", "js", "jsx", "mjs", "cjs", "tsx", "mts", "cts",
        "html", "htm", "css", "scss", "sql", "sh", "bash", "bat", "ps1",
        "c", "h", "cpp", "hpp", "rs", "go", "rb", "php", "swift",
        "gradle", "pro", "gitignore", "diff", "patch"
    )

    val TEXT_FILENAMES: Set<String> = setOf(
        "readme", "license", "makefile", "dockerfile", "changelog", "contributing",
        ".gitignore", ".env", ".editorconfig", "gradlew"
    )

    fun isTextFile(fileName: String): Boolean {
        val lower = fileName.lowercase(Locale.US)
        if (lower in TEXT_FILENAMES) return true
        val ext = lower.substringAfterLast('.', "")
        return ext.isNotEmpty() && ext in TEXT_EXTENSIONS
    }

    fun readTextSafely(file: File, maxBytes: Long = MAX_EDITABLE_BYTES): Result<TextLoadResult> {
        return try {
            if (!file.exists() || !file.canRead()) {
                return Result.failure(IllegalStateException("File does not exist or cannot be read"))
            }
            val totalBytes = file.length()
            val bytesToRead = minOf(totalBytes, maxBytes).toInt()
            val isTruncated = totalBytes > maxBytes
            val buffer = ByteArray(bytesToRead)

            FileInputStream(file).use { input ->
                var offset = 0
                while (offset < bytesToRead) {
                    val read = input.read(buffer, offset, bytesToRead - offset)
                    if (read == -1) break
                    offset += read
                }
                val content = String(buffer, 0, offset, StandardCharsets.UTF_8)
                val lineCount = if (content.isEmpty()) 1 else content.count { it == '\n' } + 1
                Result.success(
                    TextLoadResult(
                        content = content,
                        isTruncated = isTruncated,
                        totalBytes = totalBytes,
                        lineCount = lineCount
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun saveTextAtomically(file: File, content: String): Result<Unit> {
        return try {
            val parent = file.parentFile ?: return Result.failure(IllegalStateException("Invalid parent directory"))
            if (!parent.exists()) parent.mkdirs()

            val bytes = content.toByteArray(StandardCharsets.UTF_8)
            val tempFile = File(parent, ".${file.name}.${System.nanoTime()}.tmp")
            FileOutputStream(tempFile).use { out ->
                out.write(bytes)
                out.flush()
            }

            if (file.exists()) {
                // Attempt atomic rename first; fall back to direct overwrite if filesystem rejects it
                if (!tempFile.renameTo(file)) {
                    FileOutputStream(file).use { out ->
                        out.write(bytes)
                        out.flush()
                    }
                    tempFile.delete()
                }
            } else {
                if (!tempFile.renameTo(file)) {
                    tempFile.delete()
                    FileOutputStream(file).use { out ->
                        out.write(bytes)
                        out.flush()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
