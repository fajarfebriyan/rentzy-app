package com.rentzy.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rentzy.design.theme.RentzyTheme

/** A small rounded status pill (e.g. Terisi / Kosong / Lunas). Colors are passed in
 *  so callers can map any domain status to the design's semantic palette. */
@Composable
fun RentzyStatusChip(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = contentColor,
        modifier = modifier
            .clip(RentzyTheme.tokens.pillShape)
            .background(containerColor)
            .padding(horizontal = 11.dp, vertical = 5.dp),
    )
}
