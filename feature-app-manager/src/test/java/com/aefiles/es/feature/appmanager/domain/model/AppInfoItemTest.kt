package com.aefiles.es.feature.appmanager.domain.model

import com.aefiles.es.feature.appmanager.data.AppManagerRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipFile

class AppInfoItemTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sampleItem(
        appName: String = "My App: Pro!",
        versionName: String = "1.2.3 (beta)",
        sizeBytes: Long = 10L * 1024 * 1024,
        installTime: Long = 0L,
        splitSourceDirs: List<String> = emptyList()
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
        sourceDir = "/data/app/base.apk",
        splitSourceDirs = splitSourceDirs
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

    @Test
    fun `split app exports as apks extension and detects isSplitApp`() {
        val standalone = sampleItem()
        assertFalse(standalone.isSplitApp)
        assertTrue(standalone.sanitizedExportFileName.endsWith(".apk"))

        val split = sampleItem(splitSourceDirs = listOf("/data/app/split_config.arm64_v8a.apk"))
        assertTrue(split.isSplitApp)
        assertEquals("My_App__Pro__v1.2.3__beta_.apks", split.sanitizedExportFileName)
    }

    @Test
    fun `writeSplitBundle packages base and split apks and deduplicates names`() {
        val dir1 = tempFolder.newFolder("part1")
        val dir2 = tempFolder.newFolder("part2")
        val baseApk = File(dir1, "base.apk").apply { writeText("BASE_CONTENT") }
        val armSplit = File(dir1, "split_config.arm64_v8a.apk").apply { writeText("ARM_CONTENT") }
        val dupBaseSplit = File(dir2, "base.apk").apply { writeText("DUP_SPLIT_CONTENT") }
        val bundle = File(tempFolder.root, "Sample_v1.0.apks")

        AppManagerRepository.writeSplitBundle(
            baseApk = baseApk,
            splitApks = listOf(armSplit, dupBaseSplit),
            targetBundle = bundle
        )

        assertTrue(bundle.exists())
        ZipFile(bundle).use { zip ->
            val names = zip.entries().toList().map { it.name }
            assertEquals(listOf("base.apk", "split_config.arm64_v8a.apk", "base_1.apk"), names)
            assertEquals("BASE_CONTENT", zip.getInputStream(zip.getEntry("base.apk")).bufferedReader().readText())
            assertEquals("ARM_CONTENT", zip.getInputStream(zip.getEntry("split_config.arm64_v8a.apk")).bufferedReader().readText())
            assertEquals("DUP_SPLIT_CONTENT", zip.getInputStream(zip.getEntry("base_1.apk")).bufferedReader().readText())
        }
    }
}
