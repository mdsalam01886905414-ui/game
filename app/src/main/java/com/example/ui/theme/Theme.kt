package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val FarmLightColorScheme = lightColorScheme(
    primary = MeadowGreen,
    onPrimary = ParchmentCard,
    primaryContainer = MeadowGreenLight,
    onPrimaryContainer = WoodDark,
    secondary = CoinGold,
    onSecondary = WoodDark,
    secondaryContainer = ParchmentDeep,
    onSecondaryContainer = ParchmentInk,
    tertiary = WaterBlue,
    onTertiary = ParchmentCard,
    background = ParchmentBg,
    onBackground = ParchmentInk,
    surface = ParchmentCard,
    onSurface = ParchmentInk,
    surfaceVariant = ParchmentDeep,
    onSurfaceVariant = ParchmentMuted,
    error = BerryRed,
    onError = ParchmentCard,
    outline = WoodBorder,
)

@Composable
fun HDPixelFarmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FarmLightColorScheme,
        typography = Typography,
        content = content,
    )
}
