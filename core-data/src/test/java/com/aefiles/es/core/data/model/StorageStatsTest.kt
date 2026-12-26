package com.aefiles.es.core.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class StorageStatsTest {

    @Test
    fun `usedPercentage handles zero total safely`() {
        val stats = StorageStats(totalBytes = 0L, usedBytes = 500L)
        assertEquals(0, stats.usedPercentage)
    }

    @Test
    fun `usedPercentage and formatted gigabytes compute accurately`() {
        val gib = 1024L * 1024L * 1024L
        val stats = StorageStats(
            totalBytes = 100L * gib,
            usedBytes = 25L * gib,
            freeBytes = 75L * gib
        )
        assertEquals(25, stats.usedPercentage)
        assertEquals("100.0 GB", stats.formattedTotal)
        assertEquals("25.0 GB", stats.formattedUsed)
        assertEquals("75.0 GB", stats.formattedFree)
    }
}
