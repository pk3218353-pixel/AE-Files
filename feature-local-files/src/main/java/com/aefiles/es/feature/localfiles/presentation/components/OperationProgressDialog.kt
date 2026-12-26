package com.aefiles.es.feature.localfiles.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aefiles.es.core.data.model.FileOperationProgress
import com.aefiles.es.core.data.model.OperationType

@Composable
fun OperationProgressDialog(
    progress: FileOperationProgress.InProgress,
    onCancel: () -> Unit
) {
    val title = when (progress.type) {
        OperationType.COPY -> "Copying Files..."
        OperationType.MOVE -> "Moving Files..."
        OperationType.DELETE -> "Deleting Files..."
        OperationType.RENAME -> "Renaming..."
        OperationType.CREATE_FOLDER -> "Creating Folder..."
        OperationType.SEARCH -> "Searching..."
    }

    AlertDialog(
        onDismissRequest = { /* Modal during file operation */ },
        title = { Text(text = title) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (progress.totalCount > 0) {
                    LinearProgressIndicator(
                        progress = { progress.percentage },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${progress.completedCount} of ${progress.totalCount} items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = progress.currentFileName,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Cancel")
            }
        }
    )
}