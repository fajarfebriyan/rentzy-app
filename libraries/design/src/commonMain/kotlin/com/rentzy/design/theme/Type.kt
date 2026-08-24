package com.rentzy.design.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.Font
import rentzy.libraries.design.generated.resources.Res
import rentzy.libraries.design.generated.resources.plus_jakarta_sans_bold
import rentzy.libraries.design.generated.resources.plus_jakarta_sans_extrabold
import rentzy.libraries.design.generated.resources.plus_jakarta_sans_medium
import rentzy.libraries.design.generated.resources.plus_jakarta_sans_regular
import rentzy.libraries.design.generated.resources.plus_jakarta_sans_semibold

/**
 * Plus Jakarta Sans, loaded identically on every platform from Compose Multiplatform
 * resources (`commonMain/composeResources/font`). Android and iOS render the same face.
 */
@Composable
fun rentzyFontFamily(): FontFamily = FontFamily(
    Font(Res.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(Res.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(Res.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(Res.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(Res.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

/** Material3 type scale using [rentzyFontFamily]. */
@Composable
fun rentzyTypography(): Typography {
    val family = rentzyFontFamily()
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family, fontWeight = FontWeight.ExtraBold),
        displaySmall = base.displaySmall.copy(fontFamily = family, fontWeight = FontWeight.ExtraBold),
        headlineSmall = base.headlineSmall.copy(fontFamily = family, fontWeight = FontWeight.ExtraBold),
        titleLarge = base.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
    )
}
