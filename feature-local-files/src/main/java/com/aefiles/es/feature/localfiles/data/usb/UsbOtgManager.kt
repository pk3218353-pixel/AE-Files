package com.aefiles.es.feature.localfiles.data.usb

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import com.aefiles.es.core.data.repository.LocalFilesRepositoryImpl
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.jahnen.libaums.core.UsbMassStorageDevice
import me.jahnen.libaums.core.fs.FileSystem
import me.jahnen.libaums.core.fs.UsbFile
import me.jahnen.libaums.core.fs.UsbFileInputStream
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class UsbDriveInfo(
    val deviceId: Int,
    val label: String,
    val hasPermission: Boolean,
    val capacityBytes: Long = 0L,
    val freeBytes: Long = 0L
)

data class UsbFileEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long
)

@Singleton
class UsbOtgManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val usbManager: UsbManager? =
        context.getSystemService(Context.USB_SERVICE) as? UsbManager

    private var activeDevice: UsbMassStorageDevice? = null
    private var activeFs: FileSystem? = null
    private var activeDeviceId: Int? = null

    fun listConnectedDrives(): List<UsbDriveInfo> {
        val manager = usbManager ?: return emptyList()
        return try {
            UsbMassStorageDevice.getMassStorageDevices(context).map { massDevice ->
                val usb = massDevice.usbDevice
                val label = usb.productName?.takeIf { it.isNotBlank() }
                    ?: usb.manufacturerName?.takeIf { it.isNotBlank() }
                    ?: "USB Drive (${usb.deviceId})"
                val isActive = activeDeviceId == usb.deviceId && activeFs != null
                UsbDriveInfo(
                    deviceId = usb.deviceId,
                    label = label,
                    hasPermission = manager.hasPermission(usb),
                    capacityBytes = if (isActive) activeFs?.capacity ?: 0L else 0L,
                    freeBytes = if (isActive) activeFs?.freeSpace ?: 0L else 0L
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun requestPermission(deviceId: Int, onResult: (granted: Boolean) -> Unit) {
        val manager = usbManager ?: run {
            onResult(false)
            return
        }
        val massDevice = UsbMassStorageDevice.getMassStorageDevices(context)
            .firstOrNull { it.usbDevice.deviceId == deviceId }
        if (massDevice == null) {
            onResult(false)
            return
        }
        val usbDevice = massDevice.usbDevice
        if (manager.hasPermission(usbDevice)) {
            onResult(true)
            return
        }

        val action = "${context.packageName}.USB_PERMISSION"
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                if (intent.action == action) {
                    try {
                        ctx.unregisterReceiver(this)
                    } catch (_: Exception) {}
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    onResult(granted)
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(action),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val permissionIntent = PendingIntent.getBroadcast(
            context,
            deviceId,
            Intent(action).setPackage(context.packageName),
            flags
        )
        manager.requestPermission(usbDevice, permissionIntent)
    }

    suspend fun mountDrive(deviceId: Int): Result<UsbDriveInfo> = withContext(Dispatchers.IO) {
        try {
            val manager = usbManager ?: return@withContext Result.failure(IllegalStateException("USB service unavailable"))
            val massDevice = UsbMassStorageDevice.getMassStorageDevices(context)
                .firstOrNull { it.usbDevice.deviceId == deviceId }
                ?: return@withContext Result.failure(IllegalStateException("USB drive no longer connected"))

            if (!manager.hasPermission(massDevice.usbDevice)) {
                return@withContext Result.failure(SecurityException("USB permission not granted"))
            }

            if (activeDeviceId != deviceId || activeFs == null) {
                closeActiveDrive()
                massDevice.init()
                val partition = massDevice.partitions.firstOrNull()
                    ?: return@withContext Result.failure(IllegalStateException("No readable partition found on USB drive"))
                val fs = partition.fileSystem
                activeDevice = massDevice
                activeFs = fs
                activeDeviceId = deviceId
            }

            val fs = activeFs!!
            val label = fs.volumeLabel.takeIf { !it.isNullOrBlank() }
                ?: massDevice.usbDevice.productName?.takeIf { it.isNotBlank() }
                ?: "USB Drive"

            Result.success(
                UsbDriveInfo(
                    deviceId = deviceId,
                    label = label,
                    hasPermission = true,
                    capacityBytes = fs.capacity,
                    freeBytes = fs.freeSpace
                )
            )
        } catch (e: Exception) {
            closeActiveDrive()
            Result.failure(e)
        }
    }

    suspend fun listDirectory(path: String): Result<List<UsbFileEntry>> = withContext(Dispatchers.IO) {
        try {
            val dir = resolveUsbFile(path)
                ?: return@withContext Result.failure(IllegalStateException("USB directory not found: $path"))
            val normalized = normalizeUsbPath(path)
            val entries = dir.listFiles().map { file ->
                val childPath = if (normalized == "/") "/${file.name}" else "$normalized/${file.name}"
                UsbFileEntry(
                    name = file.name,
                    path = childPath,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) 0L else file.length,
                    lastModified = file.lastModified()
                )
            }.sortedWith(compareByDescending<UsbFileEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
            Result.success(entries)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun copyToDownloads(entry: UsbFileEntry): Result<File> = withContext(Dispatchers.IO) {
        try {
            if (entry.isDirectory) {
                return@withContext Result.failure(IllegalArgumentException("Select a file to copy to Downloads"))
            }
            val usbFile = resolveUsbFile(entry.path)
                ?: return@withContext Result.failure(IllegalStateException("File not found on USB drive"))
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) downloadsDir.mkdirs()

            val target = LocalFilesRepositoryImpl.getUniqueDestination(downloadsDir, entry.name)
            UsbFileInputStream(usbFile).use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            Result.success(target)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteEntry(entry: UsbFileEntry): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val usbFile = resolveUsbFile(entry.path)
                ?: return@withContext Result.failure(IllegalStateException("Item not found on USB drive"))
            usbFile.delete()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun closeActiveDrive() {
        try {
            activeDevice?.close()
        } catch (_: Exception) {}
        activeDevice = null
        activeFs = null
        activeDeviceId = null
    }

    private fun resolveUsbFile(path: String): UsbFile? {
        val fs = activeFs ?: return null
        val normalized = normalizeUsbPath(path)
        if (normalized == "/") return fs.rootDirectory
        var current: UsbFile = fs.rootDirectory
        for (segment in normalized.trimStart('/').split('/')) {
            if (segment.isBlank()) continue
            current = current.listFiles().firstOrNull { it.name == segment } ?: return null
        }
        return current
    }

    companion object {
        internal fun normalizeUsbPath(path: String): String {
            val segments = path.replace('\\', '/')
                .split('/')
                .filter { it.isNotBlank() && it != "." && it != ".." }
            return if (segments.isEmpty()) "/" else "/" + segments.joinToString("/")
        }

        internal fun parentUsbPath(path: String): String? {
            val normalized = normalizeUsbPath(path)
            if (normalized == "/") return null
            val idx = normalized.lastIndexOf('/')
            return if (idx <= 0) "/" else normalized.substring(0, idx)
        }
    }
}
