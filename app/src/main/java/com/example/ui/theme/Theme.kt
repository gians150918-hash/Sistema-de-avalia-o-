package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TaffDarkColorScheme = darkColorScheme(
    primary = RedPrimary,
    onPrimary = TextMain,
    primaryContainer = RedHover,
    onPrimaryContainer = TextMain,
    secondary = AmberWarn,
    onSecondary = BgMain,
    tertiary = GreenOk,
    onTertiary = BgMain,
    background = BgMain,
    onBackground = TextMain,
    surface = BgCard,
    onSurface = TextMain,
    surfaceVariant = BgElevated,
    onSurfaceVariant = TextMuted,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = RedPrimary,
    onError = TextMain,
)

private val TaffShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = CutCornerShape(topEnd = 14.dp),
    large = CutCornerShape(topEnd = 16.dp),
    extraLarge = RoundedCornerShape(4.dp),
)

@Composable
fun TaffOperacionalTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = TaffDarkColorScheme,
        typography = TaffTypography,
        shapes = TaffShapes,
        content = content,
    )
}
