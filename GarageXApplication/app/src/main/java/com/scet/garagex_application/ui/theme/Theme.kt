package com.scet.garagex_application.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalDarkTheme = compositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF6B1D2F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFADAE0),
    onPrimaryContainer = Color(0xFF3B0512),
    secondary = Color(0xFF607062),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE4EBE5),
    onSecondaryContainer = Color(0xFF1B281E),
    background = Color(0xFFFDFBF7),
    onBackground = Color(0xFF2B231E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF2B231E),
    surfaceVariant = Color(0xFFF4ECE4),
    onSurfaceVariant = Color(0xFF6E645D),
    outline = Color(0xFFD6CABA),
    error = Color(0xFFB3261E)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFC94463),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF3D1722),
    onPrimaryContainer = Color(0xFFFFD9E0),
    secondary = Color(0xFF8FB89E),
    onSecondary = Color(0xFF0E2016),
    secondaryContainer = Color(0xFF213629),
    onSecondaryContainer = Color(0xFFD5EADD),
    background = Color(0xFF121013),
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

    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
