package com.aefiles.es.feature.localfiles.presentation.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.aefiles.es.core.data.model.StorageItem

@Composable
fun DeleteConfirmDialog(
    items: List<StorageItem>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val message = if (items.size == 1) {
        "Are you sure you want to delete '${items.first().name}'? This action cannot be undone."
    } else {
        "Are you sure you want to delete ${items.size} selected items? This action cannot be undone."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Confirm Delete") },
        text = { Text(text = message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Delete", color = MaterialTheme.colorScheme.onError)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}