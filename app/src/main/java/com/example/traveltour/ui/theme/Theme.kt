package com.example.traveltour.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = PrimaryColor,
    onPrimary = Color.White,
    secondary = AccentColor,
    onSecondary = Color.Black,
    background = BackgroundColor,
    surface = SurfaceColor,
    onSurface = TextPrimary
)

@Composable
fun TravelTourTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
