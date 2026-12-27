package com.aefiles.es.feature.mediaviewer.presentation.text

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.WrapText
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens
import com.aefiles.es.feature.mediaviewer.data.util.FileOpenerHelper
import com.aefiles.es.feature.mediaviewer.data.util.TextFileHelper
import com.aefiles.es.feature.mediaviewer.domain.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorScreen(
    mediaItem: MediaItem,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalAeGlassTokens.current.isDark
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val filePath = mediaItem.path
    val targetFile = remember(filePath) { if (!filePath.isNullOrBlank()) File(filePath) else null }

    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var originalContent by remember { mutableStateOf("") }
    var editorContent by remember { mutableStateOf("") }
    var isTruncated by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var wordWrap by remember { mutableStateOf(true) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val isDirty = editorContent != originalContent
    val canEdit = targetFile != null && !isTruncated && targetFile.canWrite()
    val lineCount = remember(editorContent) {
        if (editorContent.isEmpty()) 1 else editorContent.count { it == '\n' } + 1
    }

    LaunchedEffect(mediaItem.uri, filePath) {
        isLoading = true
        loadError = null
        val result = withContext(Dispatchers.IO) {
            if (targetFile != null && targetFile.exists()) {
                TextFileHelper.readTextSafely(targetFile)
            } else {
                try {
                    val inputStream = if (mediaItem.uri.scheme == "http" || mediaItem.uri.scheme == "https") {
                        java.net.URL(mediaItem.uri.toString()).openStream()
                    } else {
                        context.contentResolver.openInputStream(mediaItem.uri)
                    }
                    val streamText = inputStream?.use { input ->
                        val max = TextFileHelper.MAX_EDITABLE_BYTES.toInt()
                        val buf = java.io.ByteArrayOutputStream()
                        val chunk = ByteArray(16 * 1024)
                        var total = 0
                        var truncated = false
                        while (true) {
                            val read = input.read(chunk)
                            if (read <= 0) break
                            val remaining = (max - total).coerceAtLeast(0)
                            if (read > remaining) {
                                if (remaining > 0) buf.write(chunk, 0, remaining)
                                total += read
                                truncated = true
                                break
                            } else {
                                buf.write(chunk, 0, read)
                                total += read
                            }
                        }
                        Triple(buf.toString(Charsets.UTF_8.name()), truncated, total.toLong())
                    } ?: return@withContext Result.failure(IllegalStateException("Cannot open file stream"))
                    val lines = if (streamText.first.isEmpty()) 1 else streamText.first.count { it == '\n' } + 1
                    Result.success(
                        com.aefiles.es.feature.mediaviewer.data.util.TextLoadResult(
                            content = streamText.first,
                            isTruncated = streamText.second,
                            totalBytes = streamText.third,
                            lineCount = lines
                        )
                    )
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
        }
        isLoading = false
        result.onSuccess { loaded ->
            originalContent = loaded.content
            editorContent = loaded.content
            isTruncated = loaded.isTruncated
        }.onFailure { err ->
            loadError = err.message ?: "Failed to read text file"
        }
    }

    val attemptExit: () -> Unit = {
        if (isDirty) showDiscardDialog = true else onBack()
    }

    BackHandler(enabled = true) { attemptExit() }

    val saveChanges: () -> Unit = {
        if (targetFile != null && !isSaving && canEdit) {
            isSaving = true
            val contentToSave = editorContent
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    TextFileHelper.saveTextAtomically(targetFile, contentToSave)
                }
                isSaving = false
                if (res.isSuccess) {
                    originalContent = contentToSave
                    snackbarHostState.showSnackbar("Saved ${mediaItem.name}")
                } else {
                    snackbarHostState.showSnackbar("Save failed: ${res.exceptionOrNull()?.message}")
                }
            }
        }
    }

    val surfaceBg = if (isDark) Color(0xFF0A0F18) else Color(0xFFF8FAFC)
    val textColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF0F172A)
    val gutterColor = if (isDark) Color(0xFF475569) else Color(0xFF94A3B8)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isDirty) "${mediaItem.name} •" else mediaItem.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$lineCount lines • ${mediaItem.formattedSize}" +
                                if (isTruncated) " • Preview only" else if (!isEditing) " • Read" else " • Edit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = attemptExit) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { wordWrap = !wordWrap }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.WrapText,
                            contentDescription = "Toggle word wrap",
                            tint = if (wordWrap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (canEdit) {
                        IconButton(onClick = { isEditing = !isEditing }) {
                            Icon(
                                imageVector = if (isEditing) Icons.Outlined.Visibility else Icons.Outlined.Edit,
                                contentDescription = if (isEditing) "Preview mode" else "Edit mode"
                            )
                        }
                    }
                    if (canEdit && isDirty) {
                        IconButton(onClick = saveChanges, enabled = !isSaving) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = "Save file",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (targetFile != null && targetFile.exists()) {
                                FileOpenerHelper.openWithChooser(context, targetFile)
                            } else {
                                FileOpenerHelper.openWithChooser(context, mediaItem.uri, mediaItem.mimeType)
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open with")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = surfaceBg)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = surfaceBg,
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isTruncated) {
                Surface(
                    color = Color(0xFFF59E0B).copy(alpha = 0.18f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "File exceeds 2 MB — showing read-only preview of the first 2 MB.",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                loadError != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = loadError ?: "Unable to read file",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                else -> {
                    val vScroll = rememberScrollState()
                    val hScroll = rememberScrollState()
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .background(surfaceBg)
                        .verticalScroll(vScroll)
                        .let { mod -> if (!wordWrap) mod.horizontalScroll(hScroll) else mod }
                        .padding(horizontal = 12.dp, vertical = 10.dp)

                    val codeStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = textColor
                    )

                    if (isEditing && canEdit) {
                        BasicTextField(
                            value = editorContent,
                            onValueChange = { editorContent = it },
                            textStyle = codeStyle,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = contentModifier
                        )
                    } else {
                        val lines = remember(editorContent) { editorContent.split('\n') }
                        Row(
                            modifier = contentModifier,
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Column(
                                modifier = Modifier.padding(end = 10.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                lines.forEachIndexed { idx, _ ->
                                    Text(
                                        text = "${idx + 1}",
                                        style = codeStyle.copy(color = gutterColor),
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = editorContent,
                                style = codeStyle,
                                softWrap = wordWrap
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved edits to '${mediaItem.name}'.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    }
                ) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep Editing")
                }
            }
        )
    }
}
