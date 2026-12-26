package com.aefiles.es.core.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StorageItemTest {

    @Test
    fun `formattedSize formats directories by child count`() {
        val dir = StorageItem(
            id = "/dir",
            name = "dir",
            path = "/dir",
            isDirectory = true,
            childrenCount = 12
        )
        assertEquals("12 items", dir.formattedSize)
    }

    @Test
    fun `formattedSize formats file sizes across units`() {
        fun itemWithSize(bytes: Long) = StorageItem(
            id = "/f",
            name = "f",
            path = "/f",
            isDirectory = false,
            size = bytes
        )

        assertEquals("0 B", itemWithSize(0L).formattedSize)
        assertEquals("512.0 B", itemWithSize(512L).formattedSize)
        assertEquals("1.0 KB", itemWithSize(1024L).formattedSize)
        assertEquals("1.5 MB", itemWithSize((1.5 * 1024 * 1024).toLong()).formattedSize)
        assertEquals("2.0 GB", itemWithSize(2L * 1024 * 1024 * 1024).formattedSize)
    }

    @Test
    fun `badgeLabel prioritizes techTag and falls back to extension`() {
        val tagged = StorageItem(
            id = "/a",
            name = "a.bin",
            path = "/a",
            extension = "bin",
            techTag = "CUSTOM"
        )
        assertEquals("CUSTOM", tagged.badgeLabel)

        val archive = StorageItem(id = "/b", name = "b.zip", path = "/b", extension = "zip")
        assertEquals("ARCHIVE", archive.badgeLabel)

        val longExt = StorageItem(id = "/c", name = "c.longextension", path = "/c", extension = "longextension")
        assertNull(longExt.badgeLabel)
    }
}
