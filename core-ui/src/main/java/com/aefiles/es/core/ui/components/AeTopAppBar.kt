package com.aefiles.es.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens

@Composable
fun AeTopAppBar(
    title: String = "Ae File Explorer",
    eyebrow: String = "AEFILES PRO",
    onNavigateUp: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    onSearchClick: (() -> Unit)? = null,
    onStorageAnalyzerClick: (() -> Unit)? = null,
    onAppManagerClick: (() -> Unit)? = null,
    onFilterClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAeGlassTokens.current.isDark

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onNavigateUp != null) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Navigate Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = onNavigateUp
                )
                Spacer(modifier = Modifier.width(10.dp))
            } else {
                AeBrandLogo(size = 36.dp)
                Spacer(modifier = Modifier.width(10.dp))
            }

            Column {
                Text(
                    text = eyebrow.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (onToggleTheme != null) {
                GlassIconButton(
                    icon = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = if (isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = onToggleTheme
                )
            }

            if (onSearchClick != null) {
                GlassIconButton(
                    icon = Icons.Outlined.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = onSearchClick
                )
            }

            if (onStorageAnalyzerClick != null) {
                GlassIconButton(
                    icon = Icons.Outlined.PieChart,
                    contentDescription = "Storage Analyzer",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onStorageAnalyzerClick
                )
            }

            if (onAppManagerClick != null) {
                GlassIconButton(
                    icon = Icons.Outlined.Apps,
                    contentDescription = "App Manager",
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = onAppManagerClick
                )
            }

            if (onFilterClick != null) {
                GlassIconButton(
                    icon = Icons.Outlined.FilterList,
                    contentDescription = "Filter",
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = onFilterClick
                )
            }

            if (onMoreClick != null) {
                GlassIconButton(
                    icon = Icons.Outlined.MoreVert,
                    contentDescription = "More Options",
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = onMoreClick
                )
            }
        }
    }
}

@Composable
private fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    val tokens = LocalAeGlassTokens.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(shape)
            .background(tokens.glassBackground.copy(alpha = if (tokens.isDark) 0.65f else 0.85f))
            .border(0.8.dp, tokens.glassBorderBrush, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}
