package com.otium.zoet.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// True AMOLED monochrome cinema palette — zero neon slop.
val ZoetBackground = Color(0xFF000000)
val ZoetSurface = Color(0xFF0B0B0D)
val ZoetSurfaceElevated = Color(0xFF131316)
val ZoetSurfaceVariant = Color(0xFF1A1A1F)
val ZoetSurfaceHighlight = Color(0xFF25252C)
val ZoetBorder = Color(0xFF232329)
val ZoetBorderStrong = Color(0xFF34343D)
val ZoetPrimary = Color(0xFFFFFFFF)
val ZoetOnPrimary = Color(0xFF000000)
val ZoetTextPrimary = Color(0xFFF5F5F7)
val ZoetTextSecondary = Color(0xFF9898A1)
val ZoetTextTertiary = Color(0xFF63636C)
val ZoetError = Color(0xFFFF453A)
val ZoetRatingStar = Color(0xFFE8B94A)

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
        shapes = ZoetShapes,
        content = content
    )
}
