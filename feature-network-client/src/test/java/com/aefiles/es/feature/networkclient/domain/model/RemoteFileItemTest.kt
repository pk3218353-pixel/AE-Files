package com.aefiles.es.feature.networkclient.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteFileItemTest {

    @Test
    fun `formatFileSize formats bytes KB MB and GB`() {
        assertEquals("0 B", RemoteFileItem.formatFileSize(0L))
        assertEquals("500 B", RemoteFileItem.formatFileSize(500L))
        assertEquals("2.0 KB", RemoteFileItem.formatFileSize(2048L))
        assertEquals("3.0 MB", RemoteFileItem.formatFileSize(3L * 1024 * 1024))
        assertEquals("1.50 GB", RemoteFileItem.formatFileSize((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun `extension is empty for directories and parsed for files`() {
        val dir = RemoteFileItem(
            id = "1", name = "docs.v1", path = "/docs.v1",
            isDirectory = true, protocol = NetworkProtocol.SMB, serverId = "s"
        )
        val file = RemoteFileItem(
            id = "2", name = "movie.mkv", path = "/movie.mkv",
            isDirectory = false, protocol = NetworkProtocol.FTP, serverId = "s"
        )
        assertEquals("", dir.extension)
        assertEquals("mkv", file.extension)
    }
}
