package com.gardemanger.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.gardemanger.app.ui.theme.SageGreen
import com.gardemanger.app.ui.theme.DeepSage
import com.gardemanger.app.ui.theme.Cream
import com.gardemanger.app.ui.theme.SoftCream
import com.gardemanger.app.ui.theme.Ink
import com.gardemanger.app.ui.theme.MutedGreen
import com.gardemanger.app.ui.theme.PaleSage
import com.gardemanger.app.ui.theme.SoftGold
import com.gardemanger.app.ui.theme.Clay
import com.gardemanger.app.ui.theme.HeartRed
import com.gardemanger.app.ui.theme.OnAccent
import com.gardemanger.app.ui.theme.HeroEyebrow
import com.gardemanger.app.ui.theme.HeroBody

/**
 * Every colour the app paints with. Screens never pick a literal: they read one
 * of the accessors below, so light and dark stay in sync from a single place.
 *
 * [onAccent] is text drawn *on* [sageGreen]; in dark mode the accent is a light
 * sage, so that text has to go dark. [heroEyebrow] / [heroBody] are the muted
 * lines of the home hero card, which uses [sageGreen] as its background.
 */
internal data class AppPalette(
    val sageGreen: Color,
    val deepSage: Color,
    val cream: Color,
    val softCream: Color,
    val ink: Color,
    val mutedGreen: Color,
    val paleSage: Color,
    val softGold: Color,
    val clay: Color,
    val heart: Color,
    val onAccent: Color,
    val heroEyebrow: Color,
    val heroBody: Color,
)

internal val LightPalette = AppPalette(
    sageGreen = Color(0xFF58745E),
    deepSage = Color(0xFF344B3A),
    cream = Color(0xFFF7F5ED),
    // Card surface. Matches the pure white cards the screens painted before theming.
    softCream = Color(0xFFFFFFFF),
    ink = Color(0xFF243229),
    mutedGreen = Color(0xFF778078),
    paleSage = Color(0xFFE5EDE2),
    softGold = Color(0xFFF5E8C9),
    clay = Color(0xFF9A4E36),
    heart = Color(0xFFC45454),
    onAccent = Color(0xFFFFFEFA),
    heroEyebrow = Color(0xFFDCE8D8),
    heroBody = Color(0xFFEAF0E7),
)

internal val DarkPalette = AppPalette(
    // A light sage carries the accent on dark surfaces without glare.
    sageGreen = Color(0xFF8FBF9B),
    deepSage = Color(0xFF6E8F78),
    cream = Color(0xFF101312),
    softCream = Color(0xFF1A1F1C),
    ink = Color(0xFFECF1EA),
    mutedGreen = Color(0xFFA2AEA4),
    paleSage = Color(0xFF232B26),
    softGold = Color(0xFF3A3222),
    // Warm terracotta, lightened so it still reads on a near-black background.
    clay = Color(0xFFE59A78),
    heart = Color(0xFFE17E7E),
    // Text on the light sage accent.
    onAccent = Color(0xFF0E1B14),
    heroEyebrow = Color(0xFF2E4A38),
    heroBody = Color(0xFF1E3327),
)

internal val LocalAppPalette = compositionLocalOf { LightPalette }

/**
 * Palette accessors. They are composition-only values: read them inside a
 * @Composable function, never in a top-level val or in a plain helper.
 */
val SageGreen: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.sageGreen
val DeepSage: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.deepSage
val Cream: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.cream
val SoftCream: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.softCream
val Ink: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.ink
val MutedGreen: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.mutedGreen
val PaleSage: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.paleSage
val SoftGold: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.softGold
val Clay: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.clay
val HeartRed: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heart
val OnAccent: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.onAccent
val HeroEyebrow: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroEyebrow
val HeroBody: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.heroBody
