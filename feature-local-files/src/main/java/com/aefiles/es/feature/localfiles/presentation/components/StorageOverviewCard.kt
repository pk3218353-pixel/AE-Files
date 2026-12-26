package com.aefiles.es.feature.localfiles.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aefiles.es.core.data.model.StorageStats
import com.aefiles.es.core.ui.components.AeGlassCard
import com.aefiles.es.core.ui.components.TechBadge
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens
import com.aefiles.es.core.ui.theme.StorageBarApps
import com.aefiles.es.core.ui.theme.StorageBarFreeDark
import com.aefiles.es.core.ui.theme.StorageBarFreeLight
import com.aefiles.es.core.ui.theme.StorageBarMedia
import com.aefiles.es.core.ui.theme.StorageBarSystem

@Composable
fun StorageOverviewCard(
    stats: StorageStats,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val isDark = LocalAeGlassTokens.current.isDark

    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(stats) {
        animatedProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800)
        )
    }

    AeGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else Modifier
            ),
        shape = RoundedCornerShape(22.dp),
        elevation = if (isDark) 4.dp else 2.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Top Section: Icon, Title, Used Size, and Right Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Icon + Labels
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isDark) Color(0xFF0C4A6E) else Color(0xFFE0F2FE)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = "Storage",
                            tint = if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stats.storageTypeLabel,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (onClick != null) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForwardIos,
                                    contentDescription = "Open Storage Analyzer",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${stats.formattedUsed} of ${stats.formattedTotal} used (${stats.usedPercentage}%)",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Right Section: UFS Badge + Free Capacity
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TechBadge(
                        text = stats.storageTechnology,
                        backgroundColor = if (isDark) Color(0xFF164E63) else Color(0xFFE0F2FE),
                        contentColor = if (isDark) Color(0xFF67E8F9) else Color(0xFF0369A1)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stats.formattedFree,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Free",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Segmented Progress Bar
            val total = stats.totalBytes.toFloat().coerceAtLeast(1f)
            val appsRatio = ((stats.appsBytes.toFloat() / total) * animatedProgress.value).coerceIn(0f, 1f)
            val mediaRatio = ((stats.mediaBytes.toFloat() / total) * animatedProgress.value).coerceIn(0f, 1f)
            val systemRatio = ((stats.systemBytes.toFloat() / total) * animatedProgress.value).coerceIn(0f, 1f)
            val freeRatio = (1f - (appsRatio + mediaRatio + systemRatio)).coerceAtLeast(0.01f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            ) {
                if (appsRatio > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(appsRatio)
                            .height(8.dp)
                            .background(StorageBarApps)
                    )
                }
                if (mediaRatio > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(mediaRatio)
                            .height(8.dp)
                            .background(StorageBarMedia)
                    )
                }
                if (systemRatio > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(systemRatio)
                            .height(8.dp)
                            .background(StorageBarSystem)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(freeRatio)
                        .height(8.dp)
                        .background(if (isDark) StorageBarFreeDark else StorageBarFreeLight)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Breakdown Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StorageLegendItem(
                    dotColor = StorageBarApps,
                    label = "Apps",
                    value = stats.formattedApps
                )
                StorageLegendItem(
                    dotColor = StorageBarMedia,
                    label = "Media",
                    value = stats.formattedMedia
                )
                StorageLegendItem(
                    dotColor = StorageBarSystem,
                    label = "System",
                    value = stats.formattedSystem
                )
                StorageLegendItem(
                    dotColor = if (isDark) Color(0xFF64748B) else Color(0xFF94A3B8),
                    label = "Free",
                    value = stats.formattedFree
                )
            }
        }
    }
}

@Composable
private fun StorageLegendItem(
    dotColor: Color,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
