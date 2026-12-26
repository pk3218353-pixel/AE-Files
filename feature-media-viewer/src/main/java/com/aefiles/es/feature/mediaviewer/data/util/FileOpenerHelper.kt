package com.aefiles.es.feature.mediaviewer.data.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.aefiles.es.feature.mediaviewer.domain.model.MediaItem
import com.aefiles.es.feature.mediaviewer.domain.model.MediaType
import java.io.File

object FileOpenerHelper {

    private const val FILE_PROVIDER_AUTHORITY = "com.aefiles.es.app.fileprovider"

    fun getShareableUri(context: Context, file: File): Uri {
        return try {
            FileProvider.getUriForFile(context, FILE_PROVIDER_AUTHORITY, file)
        } catch (e: Exception) {
            Uri.fromFile(file)
        }
    }

    fun openWithChooser(context: Context, uri: Uri, mimeType: String? = null, title: String = "Open with") {
        val resolvedMime = mimeType ?: (uri.path?.let { MimeUtils.getMimeType(it) } ?: "*/*")
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, resolvedMime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooserIntent = Intent.createChooser(viewIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(chooserIntent)
        } catch (e: Exception) {
            Toast.makeText(context, "No application found to open this file", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWithChooser(context: Context, file: File, title: String = "Open with") {
        val uri = getShareableUri(context, file)
        val mime = MimeUtils.getMimeType(file.name)
        openWithChooser(context, uri, mime, title)
    }

    fun shareFile(context: Context, uri: Uri, mimeType: String? = null, filename: String = "Shared File") {
        val resolvedMime = mimeType ?: (uri.path?.let { MimeUtils.getMimeType(it) } ?: "*/*")
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = resolvedMime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, filename)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share $filename").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to share file", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareFile(context: Context, file: File) {
        val uri = getShareableUri(context, file)
        val mime = MimeUtils.getMimeType(file.name)
        shareFile(context, uri, mime, file.name)
    }

    fun createMediaItemFromFile(context: Context, file: File): MediaItem {
        val uri = getShareableUri(context, file)
        val mime = MimeUtils.getMimeType(file.name)
        val type = MimeUtils.getMediaType(mime, file.name)
        return MediaItem(
            uri = uri,
            name = file.name,
            path = file.absolutePath,
            mediaType = type,
            mimeType = mime,
            size = file.length(),
            lastModified = file.lastModified()
        )
    }

    fun createMediaItemFromUri(context: Context, uri: Uri, displayName: String? = null): MediaItem {
        val name = displayName ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Media File"
        val mime = context.contentResolver.getType(uri) ?: MimeUtils.getMimeType(name)
        val type = MimeUtils.getMediaType(mime, name)
        return MediaItem(
            uri = uri,
            name = name,
            path = uri.path,
            mediaType = type,
            mimeType = mime
        )
    }
}
