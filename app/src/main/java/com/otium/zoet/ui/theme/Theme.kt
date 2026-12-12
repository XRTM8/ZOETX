package com.otium.zoet.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ZoetBackground = Color(0xFF000000)
val ZoetSurface = Color(0xFF0A0A0A)
val ZoetSurfaceVariant = Color(0xFF141414)
val ZoetBorder = Color(0xFF1F1F1F)
val ZoetPrimary = Color(0xFFE5A00D)
val ZoetOnPrimary = Color(0xFF000000)
val ZoetTextPrimary = Color(0xFFF5F5F5)
val ZoetTextSecondary = Color(0xFF9E9E9E)
val ZoetError = Color(0xFFEF4444)

private val ZoetColorScheme = darkColorScheme(
    primary = ZoetPrimary,
    onPrimary = ZoetOnPrimary,
    background = ZoetBackground,
    onBackground = ZoetTextPrimary,
    surface = ZoetSurface,
    onSurface = ZoetTextPrimary,
    surfaceVariant = ZoetSurfaceVariant,
    onSurfaceVariant = ZoetTextSecondary,
    outline = ZoetBorder,
    error = ZoetError
)

@Composable
fun ZoetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZoetColorScheme,
        content = content
    )
}
