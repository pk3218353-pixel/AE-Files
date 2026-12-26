package com.aefiles.es.core.data.repository

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class BookmarkItem(
    val path: String,
    val label: String,
    val isDirectory: Boolean = true,
    val addedAt: Long = System.currentTimeMillis()
)

@Singleton
class BookmarksRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _bookmarks = MutableStateFlow(decodeBookmarks(prefs.getString(KEY_BOOKMARKS, "") ?: ""))
    val bookmarks: StateFlow<List<BookmarkItem>> = _bookmarks.asStateFlow()

    fun isBookmarked(path: String): Boolean {
        val normalized = path.trimEnd('/')
        return _bookmarks.value.any { it.path.trimEnd('/') == normalized }
    }

    fun toggleBookmark(path: String, label: String, isDirectory: Boolean = true): Boolean {
        val normalized = path.trimEnd('/')
        val current = _bookmarks.value
        return if (current.any { it.path.trimEnd('/') == normalized }) {
            persist(current.filterNot { it.path.trimEnd('/') == normalized })
            false
        } else {
            val cleanLabel = label.ifBlank { normalized.substringAfterLast('/').ifBlank { "Storage" } }
            val added = BookmarkItem(
                path = path,
                label = cleanLabel,
                isDirectory = isDirectory,
                addedAt = System.currentTimeMillis()
            )
            persist(listOf(added) + current)
            true
        }
    }

    fun removeBookmark(path: String) {
        val normalized = path.trimEnd('/')
        persist(_bookmarks.value.filterNot { it.path.trimEnd('/') == normalized })
    }

    private fun persist(items: List<BookmarkItem>) {
        prefs.edit().putString(KEY_BOOKMARKS, encodeBookmarks(items)).apply()
        _bookmarks.value = items
    }

    companion object {
        private const val PREFS_NAME = "aefiles_bookmarks"
        private const val KEY_BOOKMARKS = "entries"

        internal fun encodeBookmarks(items: List<BookmarkItem>): String {
            return items.joinToString("\n") { item ->
                listOf(
                    escape(item.path),
                    escape(item.label),
                    if (item.isDirectory) "1" else "0",
                    item.addedAt.toString()
                ).joinToString("\t")
            }
        }

        internal fun decodeBookmarks(raw: String): List<BookmarkItem> {
            if (raw.isBlank()) return emptyList()
            return raw.lineSequence()
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val parts = line.split("\t")
                    if (parts.size < 4) return@mapNotNull null
                    val path = unescape(parts[0])
                    val label = unescape(parts[1])
                    val isDir = parts[2] == "1"
                    val addedAt = parts[3].toLongOrNull() ?: 0L
                    if (path.isBlank()) null else BookmarkItem(path, label, isDir, addedAt)
                }
                .toList()
        }

        private fun escape(value: String): String =
            value.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")

        private fun unescape(value: String): String {
            val sb = StringBuilder(value.length)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '\\' && i + 1 < value.length) {
                    when (value[i + 1]) {
                        '\\' -> sb.append('\\')
                        't' -> sb.append('\t')
                        'n' -> sb.append('\n')
                        else -> sb.append(value[i + 1])
                    }
                    i += 2
                } else {
                    sb.append(c)
                    i++
                }
            }
            return sb.toString()
        }
    }
}
