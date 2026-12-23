package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HangoutLightColorScheme = lightColorScheme(
    primary = HangoutViolet,
    onPrimary = HangoutWhite,
    primaryContainer = HangoutVioletSoft,
    onPrimaryContainer = HangoutVioletDeep,
    secondary = HangoutCoral,
    onSecondary = HangoutWhite,
    secondaryContainer = HangoutCoralSoft,
    onSecondaryContainer = HangoutCoralDeep,
    tertiary = HangoutAmber,
    onTertiary = HangoutInk,
    tertiaryContainer = HangoutAmberSoft,
    onTertiaryContainer = HangoutInk,
    background = HangoutWhite,
    onBackground = HangoutInk,
    surface = HangoutWhite,
    onSurface = HangoutInk,
    surfaceVariant = HangoutSurfaceSoft,
    onSurfaceVariant = HangoutInkMuted,
    surfaceContainerLow = HangoutSurfaceSoft,
    surfaceContainer = HangoutSurfaceSoft,
    surfaceContainerHigh = HangoutSurfaceMuted,
    outline = HangoutOutline,
    outlineVariant = HangoutOutline,
)

private val HangoutShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun HangoutTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = HangoutLightColorScheme,
        typography = HangoutTypography,
        shapes = HangoutShapes,
        content = content,
    )
}
