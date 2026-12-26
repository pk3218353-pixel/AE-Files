package com.aefiles.es.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aefiles.es.core.ui.theme.LocalAeGlassTokens

@Composable
fun AeGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    elevation: Dp = 6.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glassTokens = LocalAeGlassTokens.current
    val resolvedElevation = if (glassTokens.isDark) elevation else elevation * 0.55f

    Surface(
        modifier = modifier
            .shadow(
                elevation = resolvedElevation,
                shape = shape,
                ambientColor = glassTokens.glassHighlight,
                spotColor = glassTokens.glassHighlight
            )
            .clip(shape)
            .border(0.9.dp, glassTokens.glassBorderBrush, shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = shape,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .background(glassTokens.glassBackgroundBrush)
                .padding(16.dp),
            content = content
        )
    }
}
