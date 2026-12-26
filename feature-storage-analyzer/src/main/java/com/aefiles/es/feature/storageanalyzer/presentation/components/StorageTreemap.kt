package com.aefiles.es.feature.storageanalyzer.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aefiles.es.feature.storageanalyzer.domain.model.CategoryStorageStats
import com.aefiles.es.feature.storageanalyzer.domain.model.StorageCategory

data class TreemapInput(
    val id: String,
    val label: String,
    val subtitle: String,
    val bytes: Long,
    val colorHex: Long
)

data class TreemapRect(
    val input: TreemapInput,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
) {
    fun contains(x: Float, y: Float): Boolean =
        x >= left && x <= left + width && y >= top && y <= top + height
}

/**
 * Recursive slice-and-dice treemap layout that splits along the longer axis
 * proportionally to byte weight so tile area accurately reflects disk usage.
 */
fun computeTreemapRects(
    items: List<TreemapInput>,
    totalWidth: Float,
    totalHeight: Float
): List<TreemapRect> {
    if (totalWidth <= 0f || totalHeight <= 0f) return emptyList()
    val positive = items.filter { it.bytes > 0L }.sortedByDescending { it.bytes }
    if (positive.isEmpty()) return emptyList()

    val result = mutableListOf<TreemapRect>()

    fun split(slice: List<TreemapInput>, x: Float, y: Float, w: Float, h: Float) {
        if (slice.isEmpty() || w <= 0f || h <= 0f) return
        if (slice.size == 1) {
            result.add(TreemapRect(slice.first(), x, y, w, h))
            return
        }

        val totalBytes = slice.sumOf { it.bytes }.toDouble()
        if (totalBytes <= 0.0) return

        // Partition into two balanced halves by byte weight
        var acc = 0.0
        var splitIndex = 1
        for (i in 0 until slice.lastIndex) {
            acc += slice[i].bytes
            splitIndex = i + 1
            if (acc >= totalBytes / 2.0) break
        }

        val firstGroup = slice.subList(0, splitIndex)
        val secondGroup = slice.subList(splitIndex, slice.size)
        val ratio = (firstGroup.sumOf { it.bytes }.toDouble() / totalBytes).toFloat().coerceIn(0.01f, 0.99f)

        if (w >= h) {
            val firstW = w * ratio
            split(firstGroup, x, y, firstW, h)
            split(secondGroup, x + firstW, y, w - firstW, h)
        } else {
            val firstH = h * ratio
            split(firstGroup, x, y, w, firstH)
            split(secondGroup, x, y + firstH, w, h - firstH)
        }
    }

    split(positive, 0f, 0f, totalWidth, totalHeight)
    return result
}

@Composable
fun StorageTreemapCard(
    categories: List<CategoryStorageStats>,
    onCategoryClick: (StorageCategory) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val inputs = remember(categories) {
        categories.filter { it.totalBytes > 0L }.map { stats ->
            TreemapInput(
                id = stats.category.name,
                label = stats.category.title,
                subtitle = stats.formattedBytes,
                bytes = stats.totalBytes,
                colorHex = stats.category.colorHex
            )
        }
    }

    if (inputs.isEmpty()) return

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val rects = remember(inputs, canvasSize) {
        computeTreemapRects(inputs, canvasSize.width.toFloat(), canvasSize.height.toFloat())
    }
    val textMeasurer = rememberTextMeasurer()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF131D2A) else Color(0xFFFFFFFF)
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isDark) Color(0xFF1E2F45) else Color(0xFFE2ECF2)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Storage Treemap",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Tap a tile to inspect",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(rects) {
                        detectTapGestures { tapOffset ->
                            val hit = rects.firstOrNull { it.contains(tapOffset.x, tapOffset.y) }
                            if (hit != null) {
                                val category = StorageCategory.entries.firstOrNull { it.name == hit.input.id }
                                if (category != null) onCategoryClick(category)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gap = 3.dp.toPx()
                    val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    rects.forEach { rect ->
                        val drawW = (rect.width - gap).coerceAtLeast(1f)
                        val drawH = (rect.height - gap).coerceAtLeast(1f)
                        val topLeft = Offset(rect.left + gap / 2f, rect.top + gap / 2f)
                        val tileColor = Color(rect.input.colorHex)

                        drawRoundRect(
                            color = tileColor.copy(alpha = if (isDark) 0.78f else 0.85f),
                            topLeft = topLeft,
                            size = Size(drawW, drawH),
                            cornerRadius = corner
                        )

                        if (drawW > 95f && drawH > 52f) {
                            val labelResult = textMeasurer.measure(
                                text = rect.input.label,
                                style = TextStyle(
                                    color = Color(0xFF0A1118),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            val subResult = textMeasurer.measure(
                                text = rect.input.subtitle,
                                style = TextStyle(
                                    color = Color(0xFF0F172A).copy(alpha = 0.8f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            val textX = topLeft.x + 8.dp.toPx()
                            val textY = topLeft.y + 6.dp.toPx()
                            if (labelResult.size.width < drawW - 14.dp.toPx()) {
                                drawText(labelResult, topLeft = Offset(textX, textY))
                                if (drawH > 72f && subResult.size.width < drawW - 14.dp.toPx()) {
                                    drawText(
                                        subResult,
                                        topLeft = Offset(textX, textY + labelResult.size.height + 2f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
