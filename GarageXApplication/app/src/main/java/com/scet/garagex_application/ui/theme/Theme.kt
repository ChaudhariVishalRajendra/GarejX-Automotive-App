package com.scet.garagex_application.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = DeepBurgundyPrimary,
    onPrimary = DeepBurgundyOnPrimary,
    primaryContainer = DeepBurgundyContainer,
    onPrimaryContainer = DeepBurgundyOnContainer,

    secondary = MutedSageSecondary,
    onSecondary = MutedSageOnSecondary,
    secondaryContainer = MutedSageContainer,
    onSecondaryContainer = MutedSageOnContainer,

    background = WarmCreamBackground,
    onBackground = TextPrimary,
    surface = WarmCreamSurface,
    onSurface = TextPrimary,
    surfaceVariant = WarmCreamSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = WarmCreamOutline,
    error = StatusErrorRed
)

private val DarkColorScheme = lightColorScheme(
    primary = DeepBurgundyPrimary,
    onPrimary = DeepBurgundyOnPrimary,
    secondary = MutedSageSecondary,
    onSecondary = MutedSageOnSecondary,
    background = WarmCreamBackground,
    onBackground = TextPrimary,
    surface = WarmCreamSurface,
    onSurface = TextPrimary,
    surfaceVariant = WarmCreamSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = WarmCreamOutline,
    error = StatusErrorRed
)

@Composable
fun GarejXTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
