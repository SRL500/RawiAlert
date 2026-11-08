package com.rawialert.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = RailAmber,
    secondary = RailOrange,
    tertiary = Navy700,
    background = SurfaceDark,
    surface = CardDark,
    onPrimary = Navy900,
    onSecondary = TextHigh,
    onBackground = TextHigh,
    onSurface = TextHigh
)

@Composable
fun RawiAlertTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
