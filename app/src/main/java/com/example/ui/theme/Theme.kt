package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TalkingMiloColorScheme = lightColorScheme(
    primary = MiloCoral,
    onPrimary = Color.White,
    primaryContainer = MiloCoralLight,
    onPrimaryContainer = MiloCoralDark,
    secondary = SkyBlue,
    onSecondary = Color.White,
    secondaryContainer = SkyBlueLight,
    onSecondaryContainer = InkDark,
    tertiary = SunnyGold,
    onTertiary = InkDark,
    tertiaryContainer = SunnyCream,
    onTertiaryContainer = InkDark,
    background = WarmIvory,
    onBackground = InkDark,
    surface = WarmSurface,
    onSurface = InkDark,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkMuted,
    error = StatLowAlertColor,
    onError = Color.White
)

private val TalkingMiloShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun TalkingMiloTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TalkingMiloColorScheme,
        typography = AppTypography,
        shapes = TalkingMiloShapes,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) = TalkingMiloTheme(content = content)
