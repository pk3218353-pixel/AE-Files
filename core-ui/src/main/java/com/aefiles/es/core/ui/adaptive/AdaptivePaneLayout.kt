package com.aefiles.es.core.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AdaptiveTwoPaneLayout(
    widthSizeClass: WindowWidthSizeClass,
    primaryPane: @Composable (Modifier) -> Unit,
    secondaryPane: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    primaryPaneWeight: Float = 1.1f,
    secondaryPaneWeight: Float = 0.9f
) {
    // Maintain the cohesive, unified stream layout matching the reference design across all devices
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 780.dp)
        ) {
            primaryPane(Modifier.fillMaxSize())
        }
    }
}
