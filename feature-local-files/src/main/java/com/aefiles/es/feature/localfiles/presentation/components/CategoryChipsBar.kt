package com.aefiles.es.feature.localfiles.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PermMedia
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
import com.aefiles.es.core.data.model.FileCategory
import com.aefiles.es.core.data.model.StorageItem
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens

enum class LocalFileCategoryFilter(
    val label: String,
    val icon: ImageVector
) {
    ALL("All Items", Icons.Outlined.Folder) {
        override fun matches(item: StorageItem): Boolean = true
    },
    CODE("Code", Icons.Outlined.Code) {
        override fun matches(item: StorageItem): Boolean =
            !item.isDirectory && (item.category == FileCategory.CODE || item.extension.lowercase() in listOf(
                "kt", "java", "json", "xml", "html", "css", "js", "ts", "py", "c", "cpp", "h", "sh", "sql", "yaml", "yml", "toml", "md", "rs", "go", "php", "gradle"
            ))
    },
    DOCS("Docs", Icons.Outlined.Description) {
        override fun matches(item: StorageItem): Boolean =
            !item.isDirectory && (item.category == FileCategory.DOCUMENT || item.extension.lowercase() in listOf(
                "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "csv", "epub", "odt", "ods", "odp"
            ))
    },
    MEDIA("Media", Icons.Outlined.PermMedia) {
        override fun matches(item: StorageItem): Boolean =
            !item.isDirectory && (item.category == FileCategory.IMAGE || item.category == FileCategory.VIDEO || item.category == FileCategory.AUDIO || item.extension.lowercase() in listOf(
                "jpg", "jpeg", "png", "gif", "webp", "bmp", "svg", "heic", "mp4", "mkv", "avi", "mov", "flv", "webm", "mp3", "wav", "flac", "aac", "ogg", "m4a", "wma", "3gp", "ts"
            ))
    },
    ARCHIVES("Archives", Icons.Outlined.Archive) {
        override fun matches(item: StorageItem): Boolean =
            !item.isDirectory && (item.category == FileCategory.ARCHIVE || item.extension.lowercase() in listOf(
                "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso", "tar.gz", "tgz", "tbz2"
            ))
    },
    APKS("APKs", Icons.Outlined.Android) {
        override fun matches(item: StorageItem): Boolean =
            !item.isDirectory && (item.category == FileCategory.APK || item.extension.lowercase() in listOf(
                "apk", "apks", "xapk", "aab"
            ))
    };

    abstract fun matches(item: StorageItem): Boolean
}

@Composable
fun CategoryChipsBar(
    selectedFilter: LocalFileCategoryFilter,
    totalCount: Int,
    onFilterSelected: (LocalFileCategoryFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val isDark = LocalAeGlassTokens.current.isDark

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LocalFileCategoryFilter.entries.forEach { filter ->
            val isSelected = filter == selectedFilter

            if (isSelected) {
                // Active solid pill chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { onFilterSelected(filter) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = filter.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        if (filter == LocalFileCategoryFilter.ALL && totalCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$totalCount",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            } else {
                // Inactive translucent chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isDark) Color(0xFF131D2A) else Color(0xFFF1F6F9)
                        )
                        .border(
                            1.dp,
                            if (isDark) Color(0xFF1E2F45) else Color(0xFFE2ECF2),
                            RoundedCornerShape(20.dp)
                        )
                        .clickable { onFilterSelected(filter) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = filter.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
