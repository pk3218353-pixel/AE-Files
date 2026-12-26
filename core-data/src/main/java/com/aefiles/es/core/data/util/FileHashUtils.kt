package com.aefiles.es.core.data.util

import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.security.MessageDigest

/**
 * Real streaming cryptographic checksum utilities (SHA-256 / MD5) and a fast
 * partial-content fingerprint used by the 3-stage duplicate file finder.
 */
object FileHashUtils {

    private const val STREAM_BUFFER_SIZE = 64 * 1024
    const val DEFAULT_PARTIAL_SAMPLE_BYTES = 64 * 1024

    fun computeSha256(file: File): String = computeHash(file, "SHA-256")

    fun computeMd5(file: File): String = computeHash(file, "MD5")

    fun computeHash(file: File, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm)
        FileInputStream(file).use { input ->
            val buffer = ByteArray(STREAM_BUFFER_SIZE)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().toHexString()
    }

    /**
     * Computes a fast SHA-256 fingerprint over file length plus the first and last
     * [sampleBytes] of the file (or the entire file if it is <= 2 * [sampleBytes]).
     */
    fun computePartialHash(
        file: File,
        sampleBytes: Int = DEFAULT_PARTIAL_SAMPLE_BYTES
    ): String {
        val fileLength = file.length()
        if (fileLength <= sampleBytes.toLong() * 2L) {
            return computeSha256(file)
        }

        val digest = MessageDigest.getInstance("SHA-256")
        // Include exact size to separate files with identical head/tail but different lengths
        val lenBytes = ByteArray(8)
        for (i in 0..7) {
            lenBytes[i] = (fileLength ushr (56 - i * 8)).toByte()
        }
        digest.update(lenBytes)

        RandomAccessFile(file, "r").use { raf ->
            val headBuffer = ByteArray(sampleBytes)
            raf.readFully(headBuffer)
            digest.update(headBuffer)

            val tailBuffer = ByteArray(sampleBytes)
            raf.seek(fileLength - sampleBytes.toLong())
            raf.readFully(tailBuffer)
            digest.update(tailBuffer)
        }
        return digest.digest().toHexString()
    }

    private fun ByteArray.toHexString(): String {
        val chars = CharArray(size * 2)
        val hex = "0123456789abcdef"
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            chars[i * 2] = hex[v ushr 4]
            chars[i * 2 + 1] = hex[v and 0x0F]
        }
        return String(chars)
    }
}
