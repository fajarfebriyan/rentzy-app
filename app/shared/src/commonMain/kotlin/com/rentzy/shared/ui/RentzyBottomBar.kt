package com.rentzy.shared.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.rentzy.design.component.RentzyIcons
import com.rentzy.shared.navigation.RentzyDestination

private fun RentzyDestination.icon(): ImageVector = when (this) {
    RentzyDestination.BERANDA -> RentzyIcons.Home
    RentzyDestination.PROPERTI -> RentzyIcons.Building
    RentzyDestination.TAGIHAN -> RentzyIcons.Receipt
    RentzyDestination.KEUANGAN -> RentzyIcons.Wallet
    RentzyDestination.LAINNYA -> RentzyIcons.More
}

@Composable
fun RentzyBottomBar(
    strings: ShellStrings,
    isSelected: (RentzyDestination) -> Boolean,
    onSelect: (RentzyDestination) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        RentzyDestination.topLevel.forEach { destination ->
            val label = strings.tabLabel(destination)
            NavigationBarItem(
                selected = isSelected(destination),
                onClick = { onSelect(destination) },
                icon = { Icon(destination.icon(), contentDescription = label) },
                label = { Text(label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            )
        }
    }
}
