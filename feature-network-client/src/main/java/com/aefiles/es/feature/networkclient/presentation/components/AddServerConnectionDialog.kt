package com.aefiles.es.feature.networkclient.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens
import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection
import java.util.UUID

@Composable
fun AddServerConnectionDialog(
    initialConnection: ServerConnection? = null,
    isTesting: Boolean = false,
    testResult: Pair<Boolean, String>? = null,
    onTest: (ServerConnection) -> Unit,
    onSave: (ServerConnection) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalAeGlassTokens.current.isDark

    var protocol by remember { mutableStateOf(initialConnection?.protocol ?: NetworkProtocol.SMB) }
    var name by remember { mutableStateOf(initialConnection?.name ?: "") }
    var host by remember { mutableStateOf(initialConnection?.host ?: "") }
    var portText by remember {
        mutableStateOf(
            initialConnection?.port?.toString() ?: when (protocol) {
                NetworkProtocol.SMB -> "445"
                NetworkProtocol.FTP -> "21"
                NetworkProtocol.WEBDAV -> "80"
                NetworkProtocol.SFTP -> "22"
            }
        )
    }
    var shareName by remember { mutableStateOf(initialConnection?.shareName ?: "") }
    var basePath by remember { mutableStateOf(initialConnection?.basePath ?: "") }
    var anonymous by remember { mutableStateOf(initialConnection?.anonymous ?: true) }
    var username by remember { mutableStateOf(initialConnection?.username ?: "") }
    var password by remember { mutableStateOf(initialConnection?.password ?: "") }

    val currentConnection = ServerConnection(
        id = initialConnection?.id ?: UUID.randomUUID().toString(),
        name = name.ifBlank { protocol.name + " - " + host },
        host = host.trim(),
        port = portText.toIntOrNull() ?: when (protocol) {
            NetworkProtocol.SMB -> 445
            NetworkProtocol.FTP -> 21
            NetworkProtocol.WEBDAV -> 80
            NetworkProtocol.SFTP -> 22
        },
        protocol = protocol,
        shareName = shareName.trim(),
        basePath = basePath.trim(),
        username = if (anonymous) "" else username.trim(),
        password = if (anonymous) "" else password,
        anonymous = anonymous
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialConnection == null) "Add Remote Server" else "Edit Server",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Protocol Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NetworkProtocol.values().forEach { p ->
                        val isSelected = protocol == p
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable {
                                    protocol = p
                                    portText = when (p) {
                                        NetworkProtocol.SMB -> "445"
                                        NetworkProtocol.FTP -> "21"
                                        NetworkProtocol.WEBDAV -> "80"
                                        NetworkProtocol.SFTP -> "22"
                                    }
                                    if (p == NetworkProtocol.SFTP) anonymous = false
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = p.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                ),
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name (e.g. Home NAS)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Host / IP Address") },
                        placeholder = { Text("192.168.1.100") },
                        singleLine = true,
                        modifier = Modifier.weight(2f),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    OutlinedTextField(
                        value = portText,
                        onValueChange = { portText = it },
                        label = { Text("Port") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                if (protocol == NetworkProtocol.SMB) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = shareName,
                        onValueChange = { shareName = it },
                        label = { Text("Share Name (e.g. data or public)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                if (protocol == NetworkProtocol.WEBDAV || protocol == NetworkProtocol.SFTP) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = basePath,
                        onValueChange = { basePath = it },
                        label = { Text(if (protocol == NetworkProtocol.SFTP) "Base Path (e.g. /home/user)" else "Base Path (e.g. /remote.php/dav/files/user)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Anonymous Checkbox
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { anonymous = !anonymous }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(checked = anonymous, onCheckedChange = { anonymous = it })
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Anonymous / Guest Access", fontSize = 13.sp)
                }

                if (!anonymous) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // Test Connection Feedback
                if (testResult != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val (success, msg) = testResult
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (success) {
                                    if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5)
                                } else {
                                    if (isDark) Color(0xFF4C0519) else Color(0xFFFFE4E6)
                                }
                            )
                            .padding(10.dp)
                    ) {
                        Icon(
                            imageVector = if (success) Icons.Outlined.Check else Icons.Outlined.Error,
                            contentDescription = null,
                            tint = if (success) Color(0xFF10B981) else Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = if (success) Color(0xFF10B981) else Color(0xFFEF4444)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onTest(currentConnection) },
                        enabled = host.isNotBlank() && !isTesting,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Test", fontSize = 13.sp)
                        }
                    }

                    Button(
                        onClick = { onSave(currentConnection) },
                        enabled = host.isNotBlank(),
                        modifier = Modifier.weight(1.4f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) Color(0xFF0284C7) else Color(0xFF134E5E)
                        )
                    ) {
                        Text("Save & Connect", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
