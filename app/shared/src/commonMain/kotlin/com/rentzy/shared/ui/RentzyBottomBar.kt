package com.rentzy.shared.ui

import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.rentzy.shared.navigation.RentzyDestination

@Composable
fun RentzyBottomBar(
    isSelected: (RentzyDestination) -> Boolean,
    onSelect: (RentzyDestination) -> Unit,
) {
    NavigationBar {
        RentzyDestination.topLevel.forEach { destination ->
            NavigationBarItem(
                selected = isSelected(destination),
                onClick = { onSelect(destination) },
                icon = { Text(destination.label.take(1)) },
                label = { Text(destination.label) },
            )
        }
    }
}
