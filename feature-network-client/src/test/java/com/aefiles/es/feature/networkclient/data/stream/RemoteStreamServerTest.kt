package com.aefiles.es.feature.networkclient.data.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteStreamServerTest {

    @Test
    fun `resolveByteRange handles full, bounded, open, and suffix ranges`() {
        val full = RemoteStreamServer.resolveByteRange(null, 100L)!!
        assertEquals(0L, full.start)
        assertEquals(99L, full.endInclusive)
        assertFalse(full.isPartial)
        assertEquals(100L, full.contentLength)

        val bounded = RemoteStreamServer.resolveByteRange("bytes=10-19", 100L)!!
        assertEquals(10L, bounded.start)
        assertEquals(19L, bounded.endInclusive)
        assertTrue(bounded.isPartial)
        assertEquals(10L, bounded.contentLength)

        val open = RemoteStreamServer.resolveByteRange("bytes=50-", 100L)!!
        assertEquals(50L, open.start)
        assertEquals(99L, open.endInclusive)
        assertTrue(open.isPartial)

        val clamped = RemoteStreamServer.resolveByteRange("bytes=80-999", 100L)!!
        assertEquals(80L, clamped.start)
        assertEquals(99L, clamped.endInclusive)

        val suffix = RemoteStreamServer.resolveByteRange("bytes=-25", 100L)!!
        assertEquals(75L, suffix.start)
        assertEquals(99L, suffix.endInclusive)
        assertEquals(25L, suffix.contentLength)
    }

    @Test
    fun `resolveByteRange rejects unsatisfiable or malformed ranges`() {
        assertNull(RemoteStreamServer.resolveByteRange("bytes=100-150", 100L))
        assertNull(RemoteStreamServer.resolveByteRange("bytes=50-10", 100L))
        assertNull(RemoteStreamServer.resolveByteRange("bytes=-0", 100L))
        assertNull(RemoteStreamServer.resolveByteRange("bytes=abc", 100L))
        assertNull(RemoteStreamServer.resolveByteRange(null, 0L))
    }

    @Test
    fun `generateToken and extractTokenFromPath validate 32-hex session tokens`() {
        val t1 = RemoteStreamServer.generateToken()
        val t2 = RemoteStreamServer.generateToken()
        assertEquals(32, t1.length)
        assertNotEquals(t1, t2)

        assertEquals(t1, RemoteStreamServer.extractTokenFromPath("/$t1/movie.mp4"))
        assertEquals(t1, RemoteStreamServer.extractTokenFromPath("/$t1/movie.mp4?foo=bar"))
        assertNull(RemoteStreamServer.extractTokenFromPath("/short/movie.mp4"))
        assertNull(RemoteStreamServer.extractTokenFromPath("/ZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZZ/movie.mp4"))
    }

    @Test
    fun `guessMimeType resolves common media and text formats`() {
        assertEquals("video/mp4", RemoteStreamServer.guessMimeType("clip.MP4"))
        assertEquals("video/x-matroska", RemoteStreamServer.guessMimeType("movie.mkv"))
        assertEquals("audio/mpeg", RemoteStreamServer.guessMimeType("song.mp3"))
        assertEquals("image/jpeg", RemoteStreamServer.guessMimeType("photo.jpg"))
        assertEquals("text/plain; charset=utf-8", RemoteStreamServer.guessMimeType("notes.md"))
        assertEquals("application/octet-stream", RemoteStreamServer.guessMimeType("data.bin"))
    }
}
