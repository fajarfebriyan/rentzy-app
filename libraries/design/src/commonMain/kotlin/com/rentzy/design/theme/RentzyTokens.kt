package com.rentzy.design.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Design values that have no natural Material color role. Access via [RentzyTheme.tokens]. */
data class RentzyTokens(
    val headerGradient: Brush,
    val success: Color,
    val successContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val accent: Color,
    val accentContainer: Color,
    val brandContainer: Color,
    val mutedText: Color,
    val faintText: Color,
    val navInactive: Color,
    val emptyIllustrationBg: Color,
    val emptyIllustrationFg: Color,
    val surfaceElevated: Color,
    val hairline: Color,
) {
    val cardShape = RoundedCornerShape(20.dp)
    val tileShape = RoundedCornerShape(16.dp)
    val pillShape = RoundedCornerShape(999.dp)
}

val LocalRentzyTokens = staticCompositionLocalOf<RentzyTokens> {
    error("RentzyTokens not provided — wrap content in RentzyTheme { }")
}

/** Convenience accessor mirroring MaterialTheme, e.g. `RentzyTheme.tokens.success`. */
object RentzyTheme {
    val tokens: RentzyTokens
        @Composable @ReadOnlyComposable get() = LocalRentzyTokens.current
}
