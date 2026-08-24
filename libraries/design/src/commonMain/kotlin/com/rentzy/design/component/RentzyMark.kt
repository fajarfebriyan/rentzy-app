package com.rentzy.design.component

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import org.jetbrains.compose.resources.painterResource
import rentzy.libraries.design.generated.resources.Res
import rentzy.libraries.design.generated.resources.rentzy_mark

/** The Rentzy monogram. White by default; pass [tint] to recolor (e.g. brand pink on white). */
@Composable
fun RentzyMark(
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    Image(
        painter = painterResource(Res.drawable.rentzy_mark),
        contentDescription = "Rentzy",
        modifier = modifier,
        colorFilter = tint?.let { ColorFilter.tint(it) },
    )
}
