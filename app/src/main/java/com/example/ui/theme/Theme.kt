package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.UiThemeMode

private val LightColorScheme = lightColorScheme(
    primary = StudioNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = StudioNavy,
    secondary = StudioBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = StudioCyan,
    onTertiary = Color.White,
    background = StudioCanvasBg,
    onBackground = StudioOnSurfaceLight,
    surface = StudioSurfaceLight,
    onSurface = StudioOnSurfaceLight,
    surfaceVariant = StudioSurfaceVariantLight,
    onSurfaceVariant = StudioMutedLight,
    outline = StudioOutlineLight,
    error = DangerRed,
    onError = Color.White
)

private val IndigoColorScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF3730A3),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF0B1F3A),
    secondaryContainer = Color(0xFF312E81),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFFF472B6),
    onTertiary = Color(0xFF1E1B4B),
    background = Color(0xFF1E1B4B),
    onBackground = Color(0xFFEEF2FF),
    surface = Color(0xFF312E81),
    onSurface = Color(0xFFEEF2FF),
    surfaceVariant = Color(0xFF3730A3),
    onSurfaceVariant = Color(0xFFC7D2FE),
    outline = Color(0xFF4F46E5),
    error = Color(0xFFF87171),
    onError = Color(0xFF1E1B4B)
)

private val CharcoalColorScheme = darkColorScheme(
    primary = StudioCyanBright,
    onPrimary = StudioNavyDeep,
    primaryContainer = Color(0xFF164E63),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = Color(0xFF60A5FA),
    onSecondary = StudioNavyDeep,
    secondaryContainer = Color(0xFF27272A),
    onSecondaryContainer = Color(0xFFFAFAFA),
    tertiary = StudioCyan,
    onTertiary = StudioNavyDeep,
    background = Color(0xFF18181B),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF27272A),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF3F3F46),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF52525B),
    error = Color(0xFFF87171),
    onError = StudioNavyDeep
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun CvStudioTheme(
    uiThemeMode: UiThemeMode = UiThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val scheme = when (uiThemeMode) {
        UiThemeMode.LIGHT -> LightColorScheme
        UiThemeMode.INDIGO -> IndigoColorScheme
        UiThemeMode.CHARCOAL -> CharcoalColorScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
