package com.scet.garagex_application.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

val DeepBurgundyPrimary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primary

val DeepBurgundyOnPrimary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onPrimary

val DeepBurgundyContainer: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primaryContainer

val DeepBurgundyOnContainer: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onPrimaryContainer

val WarmCreamBackground: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.background

val WarmCreamSurface: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface

val WarmCreamSurfaceVariant: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceVariant

val WarmCreamOutline: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outline

val MutedSageSecondary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.secondary

val MutedSageOnSecondary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSecondary

val MutedSageContainer: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.secondaryContainer

val MutedSageOnContainer: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSecondaryContainer

val TextPrimary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface

val TextSecondary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant

val StatusPendingAmber: Color
    @Composable @ReadOnlyComposable get() = if (LocalDarkTheme.current) Color(0xFFFBBF24) else Color(0xFFB45309)

val StatusCompletedGreen: Color
    @Composable @ReadOnlyComposable get() = if (LocalDarkTheme.current) Color(0xFF4ADE80) else Color(0xFF15803D)

val StatusErrorRed: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.error

val DeepBurgundy: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primary

val WarmCreamBeige: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.background

val MutedSageGrey: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.secondary

val StatusPending: Color
    @Composable @ReadOnlyComposable get() = StatusPendingAmber

val StatusCompleted: Color
    @Composable @ReadOnlyComposable get() = StatusCompletedGreen

val StatusInProgress = Color(0xFF1976D2)
val GarejXGold = Color(0xFFD4AF37)

val EmeraldBadgeGreen: Color
    @Composable @ReadOnlyComposable get() = if (LocalDarkTheme.current) Color(0xFF4ADE80) else Color(0xFF0F9D58)

val BadgeContainerGreen: Color
    @Composable @ReadOnlyComposable get() = if (LocalDarkTheme.current) Color(0xFF193524) else Color(0xFFE8F5E9)

val DarkBurgundyPrimary = Color(0xFFE28292)
val DarkBurgundyOnPrimary = Color(0xFF3D0814)
val DarkCreamBackground = Color(0xFF161412)
val DarkCreamSurface = Color(0xFF211E1B)
val DarkSageSecondary = Color(0xFFA3B4A5)
