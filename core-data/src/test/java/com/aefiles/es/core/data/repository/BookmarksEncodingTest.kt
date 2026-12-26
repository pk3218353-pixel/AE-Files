package com.aefiles.es.core.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarksEncodingTest {

    @Test
    fun `encodeBookmarks and decodeBookmarks round-trip special characters`() {
        val originals = listOf(
            BookmarkItem(
                path = "/storage/emulated/0/My\tFolder",
                label = "Work\nNotes\\1",
                isDirectory = true,
                addedAt = 123456789L
            ),
            BookmarkItem(
                path = "/storage/emulated/0/Downloads",
                label = "Downloads",
                isDirectory = true,
                addedAt = 987654321L
            )
        )

        val encoded = BookmarksRepository.encodeBookmarks(originals)
        val decoded = BookmarksRepository.decodeBookmarks(encoded)

        assertEquals(originals, decoded)
    }

    @Test
    fun `decodeBookmarks handles empty and malformed input safely`() {
        assertTrue(BookmarksRepository.decodeBookmarks("").isEmpty())
        assertTrue(BookmarksRepository.decodeBookmarks("bad-line-without-tabs").isEmpty())
    }
}
