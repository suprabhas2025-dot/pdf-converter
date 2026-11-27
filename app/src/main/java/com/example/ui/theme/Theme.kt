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
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SunlitAmber,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    tertiary = MeadowGreen,
    onTertiary = Color.White,
    tertiaryContainer = MeadowContainer,
    onTertiaryContainer = OnMeadowContainer,
    background = WarmCream,
    onBackground = EspressoInk,
    surface = WarmCream,
    onSurface = EspressoInk,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = WarmSlate,
    surfaceContainerLow = WarmParchment,
    surfaceContainer = WarmParchment,
    surfaceContainerHigh = WarmSurfaceVariant,
    outline = WarmOutline,
    outlineVariant = WarmOutline.copy(alpha = 0.6f)
)

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaLight,
    onPrimary = Color(0xFF5D1603),
    primaryContainer = TerracottaDark,
    onPrimaryContainer = TerracottaContainer,
    secondary = Color(0xFFFFC966),
    onSecondary = Color(0xFF3E2600),
    secondaryContainer = Color(0xFF5B3B00),
    onSecondaryContainer = AmberContainer,
    tertiary = Color(0xFF81D89F),
    onTertiary = Color(0xFF00391B),
    tertiaryContainer = Color(0xFF14522E),
    onTertiaryContainer = MeadowContainer,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkCard,
    onSurface = DarkInk,
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLow = DarkCard,
    surfaceContainer = DarkCardElevated,
    surfaceContainerHigh = Color(0xFF3E332D),
    outline = DarkOutline,
    outlineVariant = DarkOutline.copy(alpha = 0.5f)
)

val SnapShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun SnapPdfTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = SnapShapes,
        content = content
    )
}
