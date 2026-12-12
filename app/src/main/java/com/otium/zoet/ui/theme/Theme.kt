package com.otium.zoet.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ZoetBackground = Color(0xFF0D0F12)
val ZoetSurface = Color(0xFF161920)
val ZoetSurfaceVariant = Color(0xFF1E222B)
val ZoetPrimary = Color(0xFFE5A00D)
val ZoetOnPrimary = Color(0xFF0D0F12)
val ZoetTextPrimary = Color(0xFFF3F4F6)
val ZoetTextSecondary = Color(0xFF9CA3AF)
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
    error = ZoetError
)

@Composable
fun ZoetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZoetColorScheme,
        content = content
    )
}
