package com.aefiles.es.core.data.clipboard

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

sealed class ClipboardEntry {
    abstract val name: String
    abstract val path: String
    abstract val isDirectory: Boolean
    abstract val size: Long

    data class LocalEntry(
        override val name: String,
        override val path: String,
        override val isDirectory: Boolean,
        override val size: Long = 0L
    ) : ClipboardEntry()

    /**
     * In-memory only (never persisted to disk) so remote credentials stay ephemeral.
     */
    data class RemoteEntry(
        override val name: String,
        override val path: String,
        override val isDirectory: Boolean,
        override val size: Long = 0L,
        val serverId: String,
        val serverName: String,
        val serverHost: String,
        val serverPort: Int,
        val serverProtocol: String,
        val shareName: String,
        val basePath: String,
        val username: String,
        val password: String,
        val anonymous: Boolean,
        val isSecured: Boolean
    ) : ClipboardEntry()
}

data class UniversalClipboardState(
    val entries: List<ClipboardEntry>,
    val isCut: Boolean
) {
    val isEmpty: Boolean get() = entries.isEmpty()
    val hasLocalEntries: Boolean get() = entries.any { it is ClipboardEntry.LocalEntry }
    val hasRemoteEntries: Boolean get() = entries.any { it is ClipboardEntry.RemoteEntry }

    val sourceLabel: String
        get() = when (val first = entries.firstOrNull()) {
            is ClipboardEntry.LocalEntry -> "Local Storage"
            is ClipboardEntry.RemoteEntry -> first.serverName
            null -> ""
        }

    val summaryText: String
        get() {
            val verb = if (isCut) "Move" else "Copy"
            val itemLabel = if (entries.size == 1) {
                entries.first().name
            } else {
                "${entries.size} items"
            }
            val src = sourceLabel
            return if (src.isNotBlank()) "$verb $itemLabel • from $src" else "$verb $itemLabel"
        }
}

@Singleton
class UniversalClipboard @Inject constructor() {
    private val _state = MutableStateFlow<UniversalClipboardState?>(null)
    val state: StateFlow<UniversalClipboardState?> = _state.asStateFlow()

    fun copy(entries: List<ClipboardEntry>) {
        if (entries.isEmpty()) return
        _state.value = UniversalClipboardState(entries = entries, isCut = false)
    }

    fun cut(entries: List<ClipboardEntry>) {
        if (entries.isEmpty()) return
        _state.value = UniversalClipboardState(entries = entries, isCut = true)
    }

    fun clear() {
        _state.value = null
    }

    fun clearIfCut() {
        if (_state.value?.isCut == true) {
            _state.value = null
        }
    }
}
