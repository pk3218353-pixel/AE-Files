package com.aefiles.es.feature.networkclient.presentation.components

import com.aefiles.es.core.ui.theme.LocalAeGlassTokens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aefiles.es.core.ui.components.TechBadge
import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol
import com.aefiles.es.feature.networkclient.domain.model.ServerConnection

@Composable
fun ServerConnectionCard(
    server: ServerConnection,
    onConnect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAeGlassTokens.current.isDark
    var isMenuOpen by remember { mutableStateOf(false) }

    val protocolBg = when (server.protocol) {
        NetworkProtocol.SMB -> if (isDark) Color(0xFF0C4A6E) else Color(0xFFE0F2FE)
        NetworkProtocol.FTP -> if (isDark) Color(0xFF3B1D66) else Color(0xFFEDE9FE)
        NetworkProtocol.WEBDAV -> if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5)
        NetworkProtocol.SFTP -> if (isDark) Color(0xFF1E1B4B) else Color(0xFFE0E7FF)
    }

    val protocolTint = when (server.protocol) {
        NetworkProtocol.SMB -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
        NetworkProtocol.FTP -> if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
        NetworkProtocol.WEBDAV -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
        NetworkProtocol.SFTP -> if (isDark) Color(0xFFA5B4FC) else Color(0xFF4F46E5)
    }

    val protocolIcon = when (server.protocol) {
        NetworkProtocol.SMB -> Icons.Outlined.Folder
        NetworkProtocol.FTP -> Icons.Outlined.Terminal
        NetworkProtocol.WEBDAV -> Icons.Outlined.CloudQueue
        NetworkProtocol.SFTP -> Icons.Outlined.Terminal
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onConnect),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF131D2A).copy(alpha = 0.8f) else Color.White
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isDark) Color(0xFF1E2F45) else Color(0xFFE2ECF2)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Squircle Protocol Icon
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(protocolBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = protocolIcon,
                    contentDescription = null,
                    tint = protocolTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = server.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TechBadge(
                        text = server.protocol.name,
                        backgroundColor = protocolBg,
                        contentColor = protocolTint
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = server.displayUrl,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Quick Connect Button & Menu
            IconButton(onClick = onConnect, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = "Connect",
                    tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                    modifier = Modifier.size(20.dp)
                )
            }

            Box {
                IconButton(onClick = { isMenuOpen = true }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Edit Connection") },
                        onClick = {
                            isMenuOpen = false
                            onEdit()
                        },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            isMenuOpen = false
                            onDelete()
                        },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }
    }
}