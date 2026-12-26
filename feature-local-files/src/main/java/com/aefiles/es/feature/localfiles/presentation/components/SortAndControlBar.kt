package com.aefiles.es.feature.localfiles.presentation.components

import com.aefiles.es.core.ui.theme.LocalAeGlassTokens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.TableRows
import androidx.compose.material.icons.outlined.ViewAgenda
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class FileSortOrder(val label: String) {
    DATE_DESC("Date Modified ↓"),
    DATE_ASC("Date Modified ↑"),
    NAME_ASC("Name (A-Z)"),
    NAME_DESC("Name (Z-A)"),
    SIZE_DESC("Size (Largest)"),
    SIZE_ASC("Size (Smallest)")
}

enum class FileViewMode {
    LIST,
    GRID,
    COMPACT
}

@Composable
fun SortAndControlBar(
    sortOrder: FileSortOrder,
    viewMode: FileViewMode,
    isMultiSelectMode: Boolean,
    onSortChange: (FileSortOrder) -> Unit,
    onViewModeChange: (FileViewMode) -> Unit,
    onToggleMultiSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isSortMenuOpen by remember { mutableStateOf(false) }
    val isDark = LocalAeGlassTokens.current.isDark

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sort Pill Dropdown
            Box {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDark) Color(0xFF131D2A) else Color(0xFFE8EFF5))
                        .border(
                            1.dp,
                            if (isDark) Color(0xFF1E2F45) else Color(0xFFD6E4EE),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { isSortMenuOpen = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = sortOrder.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                DropdownMenu(
                    expanded = isSortMenuOpen,
                    onDismissRequest = { isSortMenuOpen = false }
                ) {
                    FileSortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = order.label,
                                    fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                onSortChange(order)
                                isSortMenuOpen = false
                            }
                        )
                    }
                }
            }

            // Select Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isMultiSelectMode) {
                            if (isDark) Color(0xFF0C4A6E) else Color(0xFFE0F2FE)
                        } else {
                            if (isDark) Color(0xFF131D2A) else Color(0xFFE8EFF5)
                        }
                    )
                    .border(
                        1.dp,
                        if (isMultiSelectMode) {
                            if (isDark) Color(0xFF0284C7) else Color(0xFFBAE6FD)
                        } else {
                            if (isDark) Color(0xFF1E2F45) else Color(0xFFD6E4EE)
                        }
                    )
                    .clickable(onClick = onToggleMultiSelect)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isMultiSelectMode) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isMultiSelectMode) {
                            if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Select",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isMultiSelectMode) {
                            if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }

        // Stitch-style Segmented View Mode Pill Control
        val trackBg = if (isDark) Color(0xFF141E30) else Color(0xFFE5ECF5)
        val activeSegBg = if (isDark) Color(0xFF23334F) else Color.White
        val activeTint = MaterialTheme.colorScheme.primary
        val inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(trackBg)
                .border(
                    0.8.dp,
                    if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFD5E0EE),
                    RoundedCornerShape(12.dp)
                )
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(
                Triple(FileViewMode.GRID, Icons.Outlined.GridView, "Grid View"),
                Triple(FileViewMode.LIST, Icons.Outlined.TableRows, "List View"),
                Triple(FileViewMode.COMPACT, Icons.Outlined.ViewAgenda, "Compact View")
            ).forEach { (mode, icon, desc) ->
                val active = viewMode == mode
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 26.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) activeSegBg else Color.Transparent)
                        .clickable { onViewModeChange(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = desc,
                        tint = if (active) activeTint else inactiveTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
