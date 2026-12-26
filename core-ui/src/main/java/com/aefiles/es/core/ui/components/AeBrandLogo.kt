package com.aefiles.es.core.ui.components

import com.aefiles.es.core.ui.theme.LocalAeGlassTokens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AeBrandLogo(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAeGlassTokens.current.isDark
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    if (isDark) listOf(Color(0xFF0A1324), Color(0xFF070F1E))
                    else listOf(Color(0xFFE0F2FE), Color(0xFFBAE6FD))
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color(0xFF00E5FF).copy(alpha = 0.5f), Color(0xFF00FFA3).copy(alpha = 0.3f))
                ),
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Æ",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (size.value * 0.55f).sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = (-0.5).sp
                ),
                color = if (isDark) Color(0xFF00E5FF) else Color(0xFF0284C7)
            )
        }
    }
}
