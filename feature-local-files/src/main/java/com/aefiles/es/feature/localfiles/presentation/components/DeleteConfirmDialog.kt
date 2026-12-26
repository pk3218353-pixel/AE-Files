package com.aefiles.es.feature.localfiles.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aefiles.es.core.data.model.StorageItem

@Composable
fun DeleteConfirmDialog(
    items: List<StorageItem>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    allowMoveToTrash: Boolean = false,
    onConfirmWithTrashOption: ((moveToTrash: Boolean) -> Unit)? = null
) {
    var moveToTrash by remember { mutableStateOf(allowMoveToTrash) }

    val message = when {
        items.size == 1 && moveToTrash -> "Move '${items.first().name}' to the Recycle Bin? You can restore it later."
        items.size == 1 -> "Are you sure you want to permanently delete '${items.first().name}'? This action cannot be undone."
        moveToTrash -> "Move ${items.size} selected items to the Recycle Bin? You can restore them later."
        else -> "Are you sure you want to permanently delete ${items.size} selected items? This action cannot be undone."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = if (moveToTrash) "Move to Recycle Bin" else "Confirm Delete") },
        text = {
            Column {
                Text(text = message)
                if (allowMoveToTrash) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { moveToTrash = !moveToTrash }
                    ) {
                        Checkbox(
                            checked = moveToTrash,
                            onCheckedChange = { moveToTrash = it }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Move to Recycle Bin (recoverable)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onConfirmWithTrashOption != null) {
                        onConfirmWithTrashOption(moveToTrash)
                    } else {
                        onConfirm()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (moveToTrash) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            ) {
                Text(
                    text = if (moveToTrash) "Move to Trash" else "Delete",
                    color = if (moveToTrash) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}