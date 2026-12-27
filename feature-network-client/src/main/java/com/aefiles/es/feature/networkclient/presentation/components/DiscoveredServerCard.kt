package com.aefiles.es.feature.networkclient.presentation.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.Lan
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aefiles.es.core.ui.components.AeGlassCard
import com.aefiles.es.core.ui.components.TechBadge
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens
import com.aefiles.es.feature.networkclient.domain.model.DiscoveredServer
import com.aefiles.es.feature.networkclient.domain.model.NetworkProtocol

@Composable
fun DiscoveredServerCard(
    device: DiscoveredServer,
    onConnect: () -> Unit,
    onConfigure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAeGlassTokens.current.isDark

    val protocolBg = when (device.protocol) {
        NetworkProtocol.SMB -> if (isDark) Color(0xFF0C4A6E) else Color(0xFFE0F2FE)
        NetworkProtocol.FTP -> if (isDark) Color(0xFF064E3B) else Color(0xFFD1FAE5)
        NetworkProtocol.WEBDAV -> if (isDark) Color(0xFF451A03) else Color(0xFFFEF3C7)
        NetworkProtocol.SFTP -> if (isDark) Color(0xFF1E1B4B) else Color(0xFFE0E7FF)
    }

    val protocolTint = when (device.protocol) {
        NetworkProtocol.SMB -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
        NetworkProtocol.FTP -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
        NetworkProtocol.WEBDAV -> if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
        NetworkProtocol.SFTP -> if (isDark) Color(0xFFA5B4FC) else Color(0xFF4F46E5)
    }

    val protocolIcon = when (device.protocol) {
        NetworkProtocol.SMB -> Icons.Outlined.FolderShared
        NetworkProtocol.FTP -> Icons.Outlined.Dns
        NetworkProtocol.WEBDAV -> Icons.Outlined.Lan
        NetworkProtocol.SFTP -> Icons.Outlined.Terminal
    }

    AeGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(protocolBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = protocolIcon,
                        contentDescription = null,
                        tint = protocolTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = device.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        TechBadge(
                            text = device.protocol.name,
                            backgroundColor = protocolBg,
                            contentColor = protocolTint
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = device.host + ":" + device.port + " • " + device.serviceDescription,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onConfigure,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Configure",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Button(
                    onClick = onConnect,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0xFF0284C7) else Color(0xFF0284C7)
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = "Connect",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
