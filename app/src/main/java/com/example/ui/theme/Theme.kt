package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.model.AppThemeOption

@Composable
fun SpinGharMobileTheme(
    selectedTheme: AppThemeOption = AppThemeOption.BENTO_ELECTRIC_BLUE,
    darkTheme: Boolean = true, // Default to Bento Midnight Dark
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = selectedTheme.primary,
            onPrimary = Color.White,
            primaryContainer = selectedTheme.secondary,
            onPrimaryContainer = Color.White,
            secondary = selectedTheme.secondary,
            onSecondary = Color.White,
            tertiary = selectedTheme.tertiary,
            onTertiary = Color.Black,
            background = selectedTheme.surfaceGradientStart,
            surface = selectedTheme.surfaceGradientEnd,
            onBackground = BentoDarkOnBackground,
            onSurface = BentoDarkOnSurface,
            surfaceVariant = selectedTheme.surfaceGradientEnd.copy(alpha = 0.85f),
            onSurfaceVariant = BentoDarkTextMuted,
            outline = selectedTheme.primary.copy(alpha = 0.35f),
            outlineVariant = Color(0x1AFFFFFF)
        )
    } else {
        lightColorScheme(
            primary = selectedTheme.primary,
            onPrimary = Color.White,
            primaryContainer = selectedTheme.primary.copy(alpha = 0.15f),
            onPrimaryContainer = selectedTheme.primary,
            secondary = selectedTheme.secondary,
            onSecondary = Color.White,
            tertiary = selectedTheme.tertiary,
            onTertiary = Color.Black,
            background = BentoLightBackground,
            surface = BentoLightSurface,
            onBackground = BentoLightOnBackground,
            onSurface = BentoLightOnSurface,
            surfaceVariant = BentoLightSurfaceCard,
            onSurfaceVariant = BentoLightTextMuted,
            outline = selectedTheme.primary.copy(alpha = 0.25f),
            outlineVariant = Color(0x1F000000)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

