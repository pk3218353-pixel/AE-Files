package com.aefiles.es.core.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import com.aefiles.es.core.data.preferences.AppAccentColor
import com.aefiles.es.core.data.preferences.AppThemeMode
import com.aefiles.es.core.data.preferences.UserPreferences

@Immutable
data class AeGlassTokens(
    val glassBackground: Color,
    val glassBackgroundBrush: Brush,
    val glassBorderBrush: Brush,
    val glassBorder: Color,
    val glassHighlight: Color,
    val blurRadius: Dp = 18.dp,
    val isGlassEnabled: Boolean = true,
    val isDark: Boolean = true
)

val LocalAeGlassTokens = staticCompositionLocalOf {
    AeGlassTokens(
        glassBackground = Color(0xFF0C1425).copy(alpha = 0.85f),
        glassBackgroundBrush = Brush.verticalGradient(
            listOf(Color(0xFF131F37).copy(alpha = 0.85f), Color(0xFF0C1425).copy(alpha = 0.75f))
        ),
        glassBorderBrush = Brush.linearGradient(
            listOf(Color(0xFF00E5FF).copy(alpha = 0.35f), Color(0xFF1E2F45).copy(alpha = 0.25f))
        ),
        glassBorder = Color(0xFF1E2F45).copy(alpha = 0.6f),
        glassHighlight = Color(0xFF00E5FF).copy(alpha = 0.2f),
        blurRadius = 18.dp,
        isGlassEnabled = true,
        isDark = true
    )
}

fun getAccentPrimaryColor(accent: AppAccentColor, isDark: Boolean = true): Color {
    return if (!isDark) {
        when (accent) {
            AppAccentColor.NEURAL_CYAN -> Color(0xFF0A66D8)
            AppAccentColor.ELECTRIC_GREEN -> Color(0xFF059669)
            AppAccentColor.AETHER_VIOLET -> Color(0xFF6D28D9)
            AppAccentColor.SUNSET_AMBER -> Color(0xFFD97706)
            AppAccentColor.CRIMSON_ROSE -> Color(0xFFE11D48)
        }
    } else {
        when (accent) {
            AppAccentColor.NEURAL_CYAN -> Color(0xFF4DA3FF)
            else -> Color(accent.hexCode)
        }
    }
}

fun getAccentSecondaryColor(accent: AppAccentColor, isDark: Boolean = true): Color {
    return if (!isDark) {
        when (accent) {
            AppAccentColor.NEURAL_CYAN -> Color(0xFF0D9488)
            AppAccentColor.ELECTRIC_GREEN -> Color(0xFF10B981)
            AppAccentColor.AETHER_VIOLET -> Color(0xFF9333EA)
            AppAccentColor.SUNSET_AMBER -> Color(0xFFEA580C)
            AppAccentColor.CRIMSON_ROSE -> Color(0xFFF43F5E)
        }
    } else {
        Color(accent.gradientEnd)
    }
}

@Composable
fun AeTheme(
    preferences: UserPreferences = UserPreferences(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (preferences.themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.DARK, AppThemeMode.AMOLED -> true
        AppThemeMode.LIGHT -> false
    }

    val isAmoled = preferences.themeMode == AppThemeMode.AMOLED

    val primaryColor = getAccentPrimaryColor(preferences.accentColor, isDark = isDark)
    val secondaryColor = getAccentSecondaryColor(preferences.accentColor, isDark = isDark)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = primaryColor,
            onPrimary = if (isAmoled) Color.Black else Color(0xFF031A24),
            primaryContainer = primaryColor.copy(alpha = 0.2f),
            onPrimaryContainer = Color(0xFFBAE6FD),
            secondary = secondaryColor,
            onSecondary = Color(0xFF042F2E),
            secondaryContainer = secondaryColor.copy(alpha = 0.2f),
            onSecondaryContainer = Color(0xFF99F6E4),
            background = if (isAmoled) Color(0xFF000000) else Color(0xFF080D16),
            onBackground = Color(0xFFF1F5F9),
            surface = if (isAmoled) Color(0xFF000000) else Color(0xFF101829),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = if (isAmoled) Color(0xFF0D121D) else Color(0xFF18243A),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = if (isAmoled) Color(0xFF1E293B) else Color(0xFF23334F),
            outlineVariant = primaryColor.copy(alpha = 0.28f)
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = Color.White,
            primaryContainer = primaryColor.copy(alpha = 0.11f),
            onPrimaryContainer = primaryColor,
            secondary = secondaryColor,
            onSecondary = Color.White,
            secondaryContainer = secondaryColor.copy(alpha = 0.11f),
            onSecondaryContainer = secondaryColor,
            background = Color(0xFFF2F5FA),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE8EEF6),
            onSurfaceVariant = Color(0xFF52637A),
            outline = Color(0xFFDCE5F2),
            outlineVariant = primaryColor.copy(alpha = 0.22f)
        )
    }

    val glassTokens = if (isDark) {
        if (preferences.glassBlurEnabled) {
            AeGlassTokens(
                glassBackground = if (isAmoled) Color(0xFF0A0E17).copy(alpha = 0.86f) else Color(0xFF131D31).copy(alpha = 0.78f),
                glassBackgroundBrush = Brush.verticalGradient(
                    if (isAmoled) listOf(Color(0xFF121826).copy(alpha = 0.88f), Color(0xFF05070B).copy(alpha = 0.84f))
                    else listOf(Color(0xFF1B2942).copy(alpha = 0.76f), Color(0xFF0F1728).copy(alpha = 0.68f))
                ),
                glassBorderBrush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.16f), Color(0xFF283A58).copy(alpha = 0.35f))
                ),
                glassBorder = Color.White.copy(alpha = 0.10f),
                glassHighlight = Color(0xFF000000).copy(alpha = 0.35f),
                blurRadius = 22.dp,
                isGlassEnabled = true,
                isDark = true
            )
        } else {
            val solidSurface = if (isAmoled) Color(0xFF090D16) else Color(0xFF101829)
            val solidBorder = Color(0xFF23334F)
            AeGlassTokens(
                glassBackground = solidSurface,
                glassBackgroundBrush = Brush.verticalGradient(listOf(solidSurface, solidSurface)),
                glassBorderBrush = Brush.linearGradient(listOf(solidBorder, solidBorder)),
                glassBorder = solidBorder,
                glassHighlight = Color.Transparent,
                blurRadius = 0.dp,
                isGlassEnabled = false,
                isDark = true
            )
        }
    } else {
        if (preferences.glassBlurEnabled) {
            AeGlassTokens(
                glassBackground = Color.White.copy(alpha = 0.90f),
                glassBackgroundBrush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.94f), Color(0xFFF6F9FE).copy(alpha = 0.82f))
                ),
                glassBorderBrush = Brush.linearGradient(
                    listOf(Color.White, Color(0xFFD3DFEE).copy(alpha = 0.85f))
                ),
                glassBorder = Color(0xFFDCE5F2),
                glassHighlight = Color(0x140F172A),
                blurRadius = 22.dp,
                isGlassEnabled = true,
                isDark = false
            )
        } else {
            val solidSurface = Color(0xFFFFFFFF)
            val solidBorder = Color(0xFFDCE5F2)
            AeGlassTokens(
                glassBackground = solidSurface,
                glassBackgroundBrush = Brush.verticalGradient(listOf(solidSurface, solidSurface)),
                glassBorderBrush = Brush.linearGradient(listOf(solidBorder, solidBorder)),
                glassBorder = solidBorder,
                glassHighlight = Color.Transparent,
                blurRadius = 0.dp,
                isGlassEnabled = false,
                isDark = false
            )
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowInsetsControllerCompat(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalAeGlassTokens provides glassTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
