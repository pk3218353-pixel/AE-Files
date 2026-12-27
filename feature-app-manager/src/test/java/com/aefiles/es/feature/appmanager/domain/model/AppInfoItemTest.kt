package com.aefiles.es.feature.appmanager.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppInfoItemTest {

    private fun sampleItem(
        appName: String = "My App: Pro!",
        versionName: String = "1.2.3 (beta)",
        sizeBytes: Long = 10L * 1024 * 1024,
        installTime: Long = 0L
    ) = AppInfoItem(
        packageName = "com.example.app",
        appName = appName,
        versionName = versionName,
        versionCode = 12,
        apkSizeBytes = sizeBytes,
        installTimeMillis = installTime,
        lastUpdateTimeMillis = installTime,
        isSystemApp = false,
        targetSdkVersion = 35,
        minSdkVersion = 26,
        sourceDir = "/data/app/base.apk"
    )

    @Test
    fun `sanitizedExportFileName strips unsafe filename characters`() {
        assertEquals("My_App__Pro__v1.2.3__beta_.apk", sampleItem().sanitizedExportFileName)
    }

    @Test
    fun `formattedSize and unknown install date format properly`() {
        assertEquals("10.0 MB", sampleItem().formattedSize)
        assertEquals("0 B", sampleItem(sizeBytes = 0L).formattedSize)
        assertEquals("Unknown", sampleItem(installTime = 0L).formattedInstallDate)
    }

    @Test
    fun `ApkExportProgress tracks failed count and defaults safely`() {
        val initial = ApkExportProgress()
        assertEquals(0, initial.failedCount)
        assertEquals(0, initial.processedCount)
        assertEquals(false, initial.isCompleted)

        val partial = ApkExportProgress(
            processedCount = 3,
            totalCount = 3,
            failedCount = 1,
            isCompleted = true,
            error = "Demo: Cannot read APK file"
        )
        assertEquals(1, partial.failedCount)
        assertEquals("Demo: Cannot read APK file", partial.error)
    }
}
