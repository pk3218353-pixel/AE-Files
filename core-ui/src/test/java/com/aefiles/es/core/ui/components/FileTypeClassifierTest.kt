package com.aefiles.es.core.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileTypeClassifierTest {

    @Test
    fun `detects uppercase and fallback extensions accurately`() {
        assertTrue(FileTypeClassifier.isImage("JPG"))
        assertTrue(FileTypeClassifier.isVideo("", "holiday_clip.MP4"))
        assertTrue(FileTypeClassifier.isAudio("flac"))
        assertTrue(FileTypeClassifier.isArchive("tar.gz"))
        assertTrue(FileTypeClassifier.isApk("apks"))
    }

    @Test
    fun `thumbnail eligibility matches local and remote capabilities`() {
        assertTrue(FileTypeClassifier.supportsLocalThumbnail(false, "mp4"))
        assertTrue(FileTypeClassifier.supportsLocalThumbnail(false, "jpg"))
        assertFalse(FileTypeClassifier.supportsLocalThumbnail(true, "jpg"))

        assertTrue(FileTypeClassifier.supportsRemoteImageThumbnail(false, "webp"))
        assertFalse(FileTypeClassifier.supportsRemoteImageThumbnail(false, "svg"))
        assertFalse(FileTypeClassifier.supportsRemoteImageThumbnail(false, "mp4"))
    }

    @Test
    fun `badgeLabel hides directories and overly long extensions`() {
        assertNull(FileTypeClassifier.badgeLabel(true, "jpg"))
        assertNull(FileTypeClassifier.badgeLabel(false, "superlongext"))
        assertEquals("PDF", FileTypeClassifier.badgeLabel(false, "pdf"))
        assertEquals("MKV", FileTypeClassifier.badgeLabel(false, "", "movie.mkv"))
    }
}
