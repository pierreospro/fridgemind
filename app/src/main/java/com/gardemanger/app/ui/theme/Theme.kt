package com.gardemanger.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun GardeMangerTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val palette = if (dark) DarkPalette else LightPalette
    androidx.compose.runtime.CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = if (dark) DarkColorScheme else LightColorScheme,
            typography = MaterialTheme.typography,
            content = content,
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
}

private val LightColorScheme = lightColorScheme(
    primary = LightPalette.sageGreen,
    onPrimary = LightPalette.onAccent,
    secondary = LightPalette.deepSage,
    onSecondary = LightPalette.onAccent,
    background = LightPalette.cream,
    onBackground = LightPalette.ink,
    surface = LightPalette.softCream,
    onSurface = LightPalette.ink,
    surfaceVariant = LightPalette.paleSage,
    onSurfaceVariant = LightPalette.mutedGreen,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPalette.sageGreen,
    onPrimary = DarkPalette.onAccent,
    secondary = DarkPalette.deepSage,
    onSecondary = DarkPalette.onAccent,
    background = DarkPalette.cream,
    onBackground = DarkPalette.ink,
    surface = DarkPalette.softCream,
    onSurface = DarkPalette.ink,
    surfaceVariant = DarkPalette.paleSage,
    onSurfaceVariant = DarkPalette.mutedGreen,
)
