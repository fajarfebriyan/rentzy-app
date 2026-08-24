package com.rentzy.design.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rentzy.design.theme.RentzyTheme

/** Segmented pill filter row. Active pill is pink; others are white with a hairline border. */
@Composable
fun RentzyFilterChips(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = RentzyTheme.tokens
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val interaction = remember { MutableInteractionSource() }
            val base = Modifier
                .clip(tokens.pillShape)
                .clickable(interactionSource = interaction, indication = null) { onSelect(index) }
            val styled = if (selected) {
                base.background(MaterialTheme.colorScheme.primary)
            } else {
                base
                    .background(tokens.surfaceElevated)
                    .border(BorderStroke(1.dp, tokens.hairline), tokens.pillShape)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else tokens.mutedText,
                maxLines = 1,
                softWrap = false,
                modifier = styled.padding(horizontal = 15.dp, vertical = 8.dp),
            )
        }
    }
}
