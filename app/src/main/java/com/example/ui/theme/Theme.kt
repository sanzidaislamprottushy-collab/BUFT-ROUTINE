package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldLight,
    onPrimaryContainer = EmeraldOnLight,
    secondary = SaffronGold,
    onSecondary = Color.White,
    secondaryContainer = SaffronSoft,
    onSecondaryContainer = Color(0xFF3E2900),
    tertiary = SlateTeal,
    onTertiary = Color.White,
    tertiaryContainer = SlateTealContainer,
    onTertiaryContainer = Color(0xFF0A2835),
    background = IvoryBackground,
    onBackground = CharcoalInk,
    surface = IvorySurface,
    onSurface = CharcoalInk,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = MutedInk,
    outline = HairlineOutline,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410002),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7DD9B8),
    onPrimary = Color(0xFF003828),
    primaryContainer = EmeraldVibrant,
    onPrimaryContainer = Color(0xFFD6EDE3),
    secondary = SaffronDark,
    onSecondary = Color(0xFF3D2900),
    secondaryContainer = Color(0xFF5A3F05),
    onSecondaryContainer = SaffronSoft,
    tertiary = Color(0xFF8FD0E6),
    onTertiary = Color(0xFF003544),
    tertiaryContainer = SlateTeal,
    onTertiaryContainer = SlateTealContainer,
    background = ForestDarkBackground,
    onBackground = CreamInk,
    surface = ForestDarkSurface,
    onSurface = CreamInk,
    surfaceVariant = ForestDarkSurfaceVariant,
    onSurfaceVariant = MutedCreamInk,
    outline = DarkOutline,
    error = ErrorCoral,
    onError = Color(0xFF690005),
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorContainerLight,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BuftrRoutineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}
