package com.aefiles.es.feature.localfiles.presentation

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderTabTest {

    @Test
    fun `FolderTab derives readable label from path`() {
        assertEquals("Downloads", FolderTab(id = "1", path = "/storage/emulated/0/Downloads").label)
        assertEquals("Storage", FolderTab(id = "2", path = "/").label)
    }

    @Test
    fun `closeTabState preserves single remaining tab and shifts active on close`() {
        val t1 = FolderTab("1", "/a")
        val t2 = FolderTab("2", "/b")
        val t3 = FolderTab("3", "/c")

        // Cannot close the last tab
        val (singleRemaining, singleActive) = LocalFilesViewModel.closeTabState(listOf(t1), "1", "1")
        assertEquals(1, singleRemaining.size)
        assertEquals("1", singleActive.id)

        // Closing active middle tab activates neighbor
        val (afterClose2, activeAfter2) = LocalFilesViewModel.closeTabState(listOf(t1, t2, t3), "2", "2")
        assertEquals(listOf("1", "3"), afterClose2.map { it.id })
        assertEquals("3", activeAfter2.id)

        // Closing inactive tab keeps current active tab
        val (afterClose1, activeAfter1) = LocalFilesViewModel.closeTabState(listOf(t1, t2, t3), "3", "1")
        assertEquals(listOf("2", "3"), afterClose1.map { it.id })
        assertEquals("3", activeAfter1.id)
    }
}
