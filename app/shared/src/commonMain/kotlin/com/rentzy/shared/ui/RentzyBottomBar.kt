package com.rentzy.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.shared.navigation.RentzyDestination

private fun RentzyDestination.icon(): ImageVector = when (this) {
    RentzyDestination.BERANDA -> RentzyIcons.Home
    RentzyDestination.PROPERTI -> RentzyIcons.Building
    RentzyDestination.TAGIHAN -> RentzyIcons.Receipt
    RentzyDestination.KEUANGAN -> RentzyIcons.Chart
    RentzyDestination.LAINNYA -> RentzyIcons.More
}

/** Flat bottom navigation matching the prototype: icon + label, pink when active,
 *  grey when inactive, no Material selection pill. */
@Composable
fun RentzyBottomBar(
    strings: ShellStrings,
    isSelected: (RentzyDestination) -> Boolean,
    onSelect: (RentzyDestination) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        RentzyDestination.topLevel.forEach { destination ->
            val selected = isSelected(destination)
            val color = if (selected) MaterialTheme.colorScheme.primary else RentzyTheme.tokens.navInactive
            val interaction = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(interactionSource = interaction, indication = null) { onSelect(destination) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    destination.icon(),
                    contentDescription = strings.tabLabel(destination),
                    tint = color,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    strings.tabLabel(destination),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                )
            }
        }
    }
}
