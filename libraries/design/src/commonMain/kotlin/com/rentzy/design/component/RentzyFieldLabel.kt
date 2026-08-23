package com.rentzy.design.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rentzy.design.theme.RentzyTheme

/** Uppercase 12sp faint label shown above a form input row. */
@Composable
fun RentzyFieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        color = RentzyTheme.tokens.faintText,
        modifier = modifier.padding(bottom = 7.dp),
    )
}
