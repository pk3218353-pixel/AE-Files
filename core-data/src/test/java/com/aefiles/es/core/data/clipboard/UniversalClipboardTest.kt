package com.aefiles.es.core.data.clipboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversalClipboardTest {

    @Test
    fun `copy persists across clearIfCut while cut clears`() {
        val clipboard = UniversalClipboard()
        val local = ClipboardEntry.LocalEntry("notes.txt", "/sdcard/notes.txt", false, 128L)

        clipboard.copy(listOf(local))
        val copyState = clipboard.state.value!!
        assertFalse(copyState.isCut)
        assertTrue(copyState.hasLocalEntries)
        assertFalse(copyState.hasRemoteEntries)
        assertEquals("Copy notes.txt • from Local Storage", copyState.summaryText)

        clipboard.clearIfCut()
        assertTrue(clipboard.state.value != null)

        clipboard.cut(listOf(local))
        assertTrue(clipboard.state.value!!.isCut)
        clipboard.clearIfCut()
        assertNull(clipboard.state.value)
    }

    @Test
    fun `remote summary shows server name and plural count`() {
        val clipboard = UniversalClipboard()
        val r1 = ClipboardEntry.RemoteEntry(
            name = "a.mp4",
            path = "/share/a.mp4",
            isDirectory = false,
            size = 1000L,
            serverId = "s1",
            serverName = "Office PC",
            serverHost = "192.168.1.5",
            serverPort = 445,
            serverProtocol = "SMB",
            shareName = "",
            basePath = "",
            username = "",
            password = "",
            anonymous = true,
            isSecured = false
        )
        val r2 = r1.copy(name = "b.mp4", path = "/share/b.mp4")

        clipboard.cut(listOf(r1, r2))
        val state = clipboard.state.value!!
        assertTrue(state.hasRemoteEntries)
        assertFalse(state.hasLocalEntries)
        assertEquals("Move 2 items • from Office PC", state.summaryText)
    }
}
