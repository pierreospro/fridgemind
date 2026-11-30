package com.fridgemind.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val FridgeMindLightColors = lightColorScheme(
    primary = SageGreen,
    onPrimary = SoftCream,
    secondary = DeepSage,
    onSecondary = SoftCream,
    background = Cream,
    onBackground = Ink,
    surface = SoftCream,
    onSurface = Ink,
    surfaceVariant = PaleSage,
    onSurfaceVariant = MutedGreen
)

@Composable
fun FridgeMindTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FridgeMindLightColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
