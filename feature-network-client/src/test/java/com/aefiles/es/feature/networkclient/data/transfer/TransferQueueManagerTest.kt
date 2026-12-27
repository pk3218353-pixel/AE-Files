package com.aefiles.es.feature.networkclient.data.transfer

import org.junit.Assert.assertEquals
import org.junit.Test

class TransferQueueManagerTest {

    @Test
    fun `joinRemotePath normalizes slashes cleanly`() {
        assertEquals("/photo.jpg", TransferQueueManager.joinRemotePath("/", "photo.jpg"))
        assertEquals("/photo.jpg", TransferQueueManager.joinRemotePath("", "/photo.jpg"))
        assertEquals("/share/docs/a.pdf", TransferQueueManager.joinRemotePath("/share/docs/", "a.pdf"))
        assertEquals("/share/docs/a.pdf", TransferQueueManager.joinRemotePath("/share/docs", "/a.pdf"))
    }
}
