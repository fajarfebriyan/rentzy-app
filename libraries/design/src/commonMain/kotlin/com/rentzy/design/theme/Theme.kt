package com.rentzy.design.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = RentzyGreen,
    onPrimary = RentzySurfaceLight,
    primaryContainer = RentzyGreenLight,
    secondary = RentzyAmber,
    error = RentzyRed,
    background = RentzySurfaceLight,
    surface = RentzySurfaceLight,
    onBackground = RentzyInk,
    onSurface = RentzyInk,
)

private val DarkColors = darkColorScheme(
    primary = RentzyGreenLight,
    onPrimary = RentzyInk,
    primaryContainer = RentzyGreenDark,
    secondary = RentzyAmber,
    error = RentzyRed,
    background = RentzySurfaceDark,
    surface = RentzySurfaceDark,
)

/** Root theme for all Rentzy UI. Wrap the app content in this. */
@Composable
fun RentzyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
