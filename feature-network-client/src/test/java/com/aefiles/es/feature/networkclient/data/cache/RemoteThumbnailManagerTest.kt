package com.aefiles.es.feature.networkclient.data.cache

import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.RemoteFileItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class RemoteThumbnailManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sampleItem(
        name: String = "photo.jpg",
        isDir: Boolean = false,
        size: Long = 1024L * 100L
    ) = RemoteFileItem(
        id = "id_1",
        name = name,
        path = "/share/$name",
        isDirectory = isDir,
        size = size,
        lastModified = 123456L,
        protocol = NetworkProtocol.SMB,
        serverId = "srv_1"
    )

    @Test
    fun `isEligible rejects directories, videos, svg, and oversized images`() {
        assertTrue(RemoteThumbnailManager.isEligible(sampleItem(name = "pic.PNG", size = 500_000L)))
        assertFalse(RemoteThumbnailManager.isEligible(sampleItem(name = "folder", isDir = true)))
        assertFalse(RemoteThumbnailManager.isEligible(sampleItem(name = "video.mp4")))
        assertFalse(RemoteThumbnailManager.isEligible(sampleItem(name = "icon.svg")))
        assertFalse(RemoteThumbnailManager.isEligible(sampleItem(name = "huge.jpg", size = RemoteThumbnailManager.MAX_IMAGE_BYTES + 1)))
    }

    @Test
    fun `buildCacheKey changes when file metadata changes`() {
        val k1 = RemoteThumbnailManager.buildCacheKey("srv", "/a.jpg", 100, 1000)
        val k2 = RemoteThumbnailManager.buildCacheKey("srv", "/a.jpg", 100, 1000)
        val k3 = RemoteThumbnailManager.buildCacheKey("srv", "/a.jpg", 101, 1000)
        val k4 = RemoteThumbnailManager.buildCacheKey("srv", "/a.jpg", 100, 2000)

        assertEquals(k1, k2)
        assertNotEquals(k1, k3)
        assertNotEquals(k1, k4)
    }

    @Test
    fun `trimCacheIfNeeded removes oldest cached files first`() {
        val dir = tempFolder.newFolder("thumbs")
        val f1 = File(dir, "old.img").apply {
            writeBytes(ByteArray(100))
            setLastModified(1_000L)
        }
        val f2 = File(dir, "mid.img").apply {
            writeBytes(ByteArray(100))
            setLastModified(2_000L)
        }
        val f3 = File(dir, "new.img").apply {
            writeBytes(ByteArray(100))
            setLastModified(3_000L)
        }

        RemoteThumbnailManager.trimCacheIfNeeded(dir, maxBytes = 200L)

        assertFalse(f1.exists())
        assertTrue(f2.exists())
        assertTrue(f3.exists())
    }
}
