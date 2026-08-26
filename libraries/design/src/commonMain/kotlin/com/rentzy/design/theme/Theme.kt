package com.rentzy.design.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush

private val LightColors = lightColorScheme(
    primary = RentzyPink,
    onPrimary = RentzyCard,
    primaryContainer = RentzyPinkContainer,
    onPrimaryContainer = RentzyPinkDark,
    secondary = RentzyAccent,
    error = RentzyDanger,
    onError = RentzyCard,
    background = RentzySurface,
    onBackground = RentzyInk,
    surface = RentzyCard,
    onSurface = RentzyInk,
    surfaceVariant = RentzySurface,
    outlineVariant = RentzyHairline,
)

private val DarkColors = darkColorScheme(
    primary = RentzyPink,
    onPrimary = RentzyCard,
    primaryContainer = RentzyPinkDark,
    secondary = RentzyAccent,
    error = RentzyDanger,
    background = RentzySurfaceDark,
    onBackground = RentzyInkDark,
    surface = RentzyCardDark,
    onSurface = RentzyInkDark,
)

private fun lightTokens() = RentzyTokens(
    headerGradient = Brush.verticalGradient(listOf(RentzyGradientStart, RentzyGradientEnd)),
    success = RentzySuccess,
    successContainer = RentzySuccessContainer,
    danger = RentzyDanger,
    dangerContainer = RentzyDangerContainer,
    accent = RentzyAccent,
    accentContainer = RentzyAccentContainer,
    brandContainer = RentzyPinkContainer,
    mutedText = RentzyMuted,
    faintText = RentzyFaint,
    navInactive = RentzyNavInactive,
    emptyIllustrationBg = RentzyPinkTint,
    emptyIllustrationFg = RentzyPinkSoft,
    surfaceElevated = RentzyCard,
    hairline = RentzyHairline,
)

private fun darkTokens() = lightTokens().copy(
    surfaceElevated = RentzyCardDark,
    mutedText = RentzyFaint,
)

/**
 * Root theme for all Rentzy UI. Wrap the app content in this.
 *
 * The app is light-only by design: [darkTheme] defaults to `false` so we never
 * follow the OS dark-mode setting. The parameter is still accepted so previews
 * and tests can opt into the dark palette explicitly.
 */
@Composable
fun RentzyTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val tokens = if (darkTheme) darkTokens() else lightTokens()
    CompositionLocalProvider(LocalRentzyTokens provides tokens) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = rentzyTypography(),
            content = content,
        )
    }
}
