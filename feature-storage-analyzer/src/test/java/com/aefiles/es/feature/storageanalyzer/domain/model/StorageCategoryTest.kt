package com.aefiles.es.feature.storageanalyzer.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class StorageCategoryTest {

    @Test
    fun `fromExtension maps extensions with or without leading dot`() {
        assertEquals(StorageCategory.IMAGES, StorageCategory.fromExtension(".PNG"))
        assertEquals(StorageCategory.VIDEOS, StorageCategory.fromExtension("mp4"))
        assertEquals(StorageCategory.AUDIO, StorageCategory.fromExtension("opus"))
        assertEquals(StorageCategory.DOCUMENTS, StorageCategory.fromExtension(".md"))
        assertEquals(StorageCategory.APKS, StorageCategory.fromExtension("xapk"))
        assertEquals(StorageCategory.ARCHIVES, StorageCategory.fromExtension("tgz"))
        assertEquals(StorageCategory.OTHER, StorageCategory.fromExtension("xyz"))
    }

    @Test
    fun `CategoryStorageStats formats byte counts`() {
        val zero = CategoryStorageStats(StorageCategory.IMAGES, 0L, 0, 0f)
        assertEquals("0 B", zero.formattedBytes)

        val mb = CategoryStorageStats(StorageCategory.VIDEOS, 5L * 1024 * 1024, 1, 50f)
        assertEquals("5.0 MB", mb.formattedBytes)
    }
}
