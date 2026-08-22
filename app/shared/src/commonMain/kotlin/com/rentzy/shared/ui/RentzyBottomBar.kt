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
import com.rentzy.shared.generated.resources.Res
import com.rentzy.shared.generated.resources.tab_beranda
import com.rentzy.shared.generated.resources.tab_keuangan
import com.rentzy.shared.generated.resources.tab_lainnya
import com.rentzy.shared.generated.resources.tab_properti
import com.rentzy.shared.generated.resources.tab_tagihan
import com.rentzy.shared.navigation.RentzyDestination
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private fun RentzyDestination.icon(): ImageVector = when (this) {
    RentzyDestination.BERANDA -> RentzyIcons.Home
    RentzyDestination.PROPERTI -> RentzyIcons.Building
    RentzyDestination.TAGIHAN -> RentzyIcons.Receipt
    RentzyDestination.KEUANGAN -> RentzyIcons.Wallet
    RentzyDestination.LAINNYA -> RentzyIcons.More
}

private fun RentzyDestination.labelRes(): StringResource = when (this) {
    RentzyDestination.BERANDA -> Res.string.tab_beranda
    RentzyDestination.PROPERTI -> Res.string.tab_properti
    RentzyDestination.TAGIHAN -> Res.string.tab_tagihan
    RentzyDestination.KEUANGAN -> Res.string.tab_keuangan
    RentzyDestination.LAINNYA -> Res.string.tab_lainnya
}

@Composable
fun RentzyBottomBar(
    isSelected: (RentzyDestination) -> Boolean,
    onSelect: (RentzyDestination) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        RentzyDestination.topLevel.forEach { destination ->
            val label = stringResource(destination.labelRes())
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
