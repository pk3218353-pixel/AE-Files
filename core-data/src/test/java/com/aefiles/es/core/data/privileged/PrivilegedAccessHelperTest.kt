package com.aefiles.es.core.data.privileged

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivilegedAccessHelperTest {

    @Test
    fun `isRestrictedAndroidPath detects Android data and obb directories`() {
        assertTrue(PrivilegedAccessHelper.isRestrictedAndroidPath("/storage/emulated/0/Android/data"))
        assertTrue(PrivilegedAccessHelper.isRestrictedAndroidPath("/storage/emulated/0/Android/data/com.example/files"))
        assertTrue(PrivilegedAccessHelper.isRestrictedAndroidPath("/sdcard/android/obb/"))

        assertFalse(PrivilegedAccessHelper.isRestrictedAndroidPath("/storage/emulated/0/Downloads"))
        assertFalse(PrivilegedAccessHelper.isRestrictedAndroidPath("/storage/emulated/0/Android/media"))
    }

    @Test
    fun `quoteShellArg safely escapes single quotes and metacharacters`() {
        assertEquals("'/storage/emulated/0/My Folder'", PrivilegedAccessHelper.quoteShellArg("/storage/emulated/0/My Folder"))
        assertEquals("'/tmp/a'\\''b;rm -rf /'", PrivilegedAccessHelper.quoteShellArg("/tmp/a'b;rm -rf /"))
    }

    @Test
    fun `PrivilegedAccessStatus formats readable summaries`() {
        assertTrue(PrivilegedAccessStatus(true, true).summaryLabel.contains("Shizuku"))
        assertTrue(PrivilegedAccessStatus(true, false).summaryLabel.contains("Shizuku"))
        assertTrue(PrivilegedAccessStatus(false, true).summaryLabel.contains("Root"))
        assertTrue(PrivilegedAccessStatus(false, false).summaryLabel.contains("Standard"))
    }
}
