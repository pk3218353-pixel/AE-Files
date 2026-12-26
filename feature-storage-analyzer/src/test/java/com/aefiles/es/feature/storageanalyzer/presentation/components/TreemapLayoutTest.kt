package com.aefiles.es.feature.storageanalyzer.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TreemapLayoutTest {

    @Test
    fun `computeTreemapRects handles empty zero and invalid dimensions`() {
        val sample = listOf(TreemapInput("a", "A", "0 B", 0L, 0xFF000000))
        assertTrue(computeTreemapRects(emptyList(), 200f, 100f).isEmpty())
        assertTrue(computeTreemapRects(sample, 200f, 100f).isEmpty())
        assertTrue(computeTreemapRects(listOf(TreemapInput("b", "B", "10 B", 10L, 0xFF000000)), 0f, 100f).isEmpty())
    }

    @Test
    fun `computeTreemapRects preserves total area and keeps all tiles in bounds`() {
        val inputs = listOf(
            TreemapInput("v", "Videos", "50 B", 50L, 0xFFA855F7),
            TreemapInput("i", "Images", "30 B", 30L, 0xFF00E5FF),
            TreemapInput("a", "Audio", "20 B", 20L, 0xFF10B981)
        )
        val width = 400f
        val height = 200f
        val rects = computeTreemapRects(inputs, width, height)

        assertEquals(3, rects.size)
        val totalArea = rects.sumOf { (it.width * it.height).toDouble() }
        assertEquals((width * height).toDouble(), totalArea, 0.5)

        rects.forEach { rect ->
            assertTrue(rect.left >= -0.01f)
            assertTrue(rect.top >= -0.01f)
            assertTrue(rect.left + rect.width <= width + 0.01f)
            assertTrue(rect.top + rect.height <= height + 0.01f)
            assertTrue(rect.contains(rect.left + rect.width / 2f, rect.top + rect.height / 2f))
        }
        // Video (50%) should have half the total area
        val videoArea = rects.first { it.input.id == "v" }.let { it.width * it.height }
        assertEquals(width * height * 0.5f, videoArea, 1.0f)
        assertFalse(rects.first().contains(-5f, -5f))
    }
}
