package com.otium.zoet.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Neutral Obsidian cinema palette — zero blue/purple cast on LCD or OLED.
val ZoetBackground = Color(0xFF050505)
val ZoetSurface = Color(0xFF0B0B0B)
val ZoetSurfaceElevated = Color(0xFF131313)
val ZoetSurfaceVariant = Color(0xFF1B1B1B)
val ZoetSurfaceHighlight = Color(0xFF242424)
val ZoetBorder = Color(0xFF242424)
val ZoetBorderStrong = Color(0xFF333333)
val ZoetPrimary = Color(0xFFF2F2F0)
val ZoetOnPrimary = Color(0xFF0A0A0A)
val ZoetTextPrimary = Color(0xFFF2F2F0)
val ZoetTextSecondary = Color(0xFF9A9A9A)
val ZoetTextTertiary = Color(0xFF6E6E6E)
val ZoetError = Color(0xFFF05B52)
val ZoetRatingStar = Color(0xFF5FA69B)
val ZoetAccentMist = Color(0xFFA8BFB8)

private val ZoetColorScheme = darkColorScheme(
    primary = ZoetPrimary,
    onPrimary = ZoetOnPrimary,
    secondary = ZoetPrimary,
    onSecondary = ZoetOnPrimary,
    secondaryContainer = ZoetSurfaceVariant,
    onSecondaryContainer = ZoetPrimary,
    background = ZoetBackground,
    onBackground = ZoetTextPrimary,
    surface = ZoetSurface,
    onSurface = ZoetTextPrimary,
    surfaceVariant = ZoetSurfaceVariant,
    onSurfaceVariant = ZoetTextSecondary,
    outline = ZoetBorder,
    outlineVariant = ZoetBorderStrong,
    error = ZoetError,
    onError = Color.White
)

private val ZoetTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 23.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp
    )
)

private val ZoetShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun ZoetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZoetColorScheme,
        typography = ZoetTypography,
        shapes = ZoetShapes
    ) {
        CompositionLocalProvider(LocalContentColor provides ZoetTextPrimary) {
            content()
        }
    }
}
