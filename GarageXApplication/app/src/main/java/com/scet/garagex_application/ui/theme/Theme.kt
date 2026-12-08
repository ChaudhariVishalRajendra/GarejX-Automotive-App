package com.scet.garagex_application.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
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

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFD65A74),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A1320),
    onPrimaryContainer = Color(0xFFFFD9E0),
    secondary = Color(0xFF8FB89E),
    onSecondary = Color(0xFF0E2016),
    secondaryContainer = Color(0xFF213629),
    onSecondaryContainer = Color(0xFFD5EADD),
    background = Color(0xFF141215),
    onBackground = Color(0xFFF3ECEE),
    surface = Color(0xFF1E1A1E),
    onSurface = Color(0xFFF3ECEE),
    surfaceVariant = Color(0xFF2C262B),
    onSurfaceVariant = Color(0xFFC8BDC0),
    outline = Color(0xFF4A4145),
    error = Color(0xFFEF5350)
)

@Composable
fun GarejXTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
