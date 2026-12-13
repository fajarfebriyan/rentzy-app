package com.rentzy.property_impl.presentation

import com.rentzy.ads.AdBanner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyButton
import com.rentzy.design.component.RentzyFilterChips
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.component.RentzyStatusChip
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.localstorage.SettingsStore
import com.rentzy.property_api.model.UnitListItem
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun PropertyDetailScreen(
    propertyId: Long,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onEditProperty: (Long) -> Unit = {},
    onOpenUnit: (Long) -> Unit = {},
    onAddUnit: (Long) -> Unit = {},
    settingsStore: SettingsStore = koinInject(),
    viewModel: PropertyDetailViewModel = koinViewModel { parametersOf(propertyId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = PropertyStrings(language)
    val tokens = RentzyTheme.tokens

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Header (white)
        Column(
            Modifier.fillMaxWidth().background(tokens.surfaceElevated)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 8.dp, end = 22.dp, top = 6.dp, bottom = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(RentzyIcons.ChevronLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
                Column(Modifier.weight(1f)) {
                    Text(state.property?.name.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    val addr = state.property?.address.orEmpty()
                    if (addr.isNotBlank()) Text(addr, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                }
                IconButton(onClick = { onEditProperty(propertyId) }) {
                    Icon(RentzyIcons.Pencil, contentDescription = strings.editProperty, tint = tokens.faintText, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            val list = (state.units as? Resource.Success)?.data.orEmpty()
            val total = list.size
            val occ = list.count { it.unit.status == UnitStatus.OCCUPIED }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(strings.totalUnits, total.toString(), tokens.faintText, MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.background, Modifier.weight(1f))
                StatTile(strings.occupied, occ.toString(), tokens.success, tokens.success, tokens.successContainer, Modifier.weight(1f))
                StatTile(strings.vacant, (total - occ).toString(), tokens.mutedText, tokens.mutedText, tokens.hairline, Modifier.weight(1f))
            }
        }

        // Ad sits between the header and the list, well away from the pinned "add unit" button.
        AdBanner()

        // Filter chips
        val filters = listOf(strings.filterAll, strings.occupied, strings.vacant)
        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            RentzyFilterChips(
                options = filters,
                selectedIndex = state.filter.ordinal,
                onSelect = { viewModel.onFilterChange(UnitFilter.entries[it]) },
            )
        }

        // Units list + bottom action
        when (val units = state.units) {
            Resource.Uninitialized, Resource.Loading -> RentzyLoading(Modifier.weight(1f).fillMaxWidth())
            is Resource.Error -> Box(Modifier.weight(1f))
            Resource.Empty, is Resource.Success -> {
                val all = (units as? Resource.Success)?.data.orEmpty()
                val visible = when (state.filter) {
                    UnitFilter.ALL -> all
                    UnitFilter.OCCUPIED -> all.filter { it.unit.status == UnitStatus.OCCUPIED }
                    UnitFilter.VACANT -> all.filter { it.unit.status == UnitStatus.VACANT }
                }
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(visible, key = { it.unit.id }) { item ->
                        UnitRow(item, strings) { onOpenUnit(item.unit.id) }
                    }
                }
            }
        }
        RentzyButton(
            text = strings.addUnit,
            onClick = { onAddUnit(propertyId) },
            modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 18.dp, vertical = 16.dp),
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, labelColor: Color, valueColor: Color, bg: Color, modifier: Modifier) {
    Column(modifier.clip(RentzyTheme.tokens.tileShape).background(bg).padding(12.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = labelColor)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = valueColor)
    }
}

@Composable
private fun UnitRow(item: UnitListItem, strings: PropertyStrings, onClick: () -> Unit) {
    val tokens = RentzyTheme.tokens
    val occupied = item.unit.status == UnitStatus.OCCUPIED
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.surfaceElevated).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
            Text(strings.unitShortBadge(item.unit.label), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = tokens.mutedText)
        }
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
            Text(item.unit.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text(item.tenantName ?: strings.noTenant, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        }
        RentzyStatusChip(
            text = if (occupied) strings.occupied else strings.vacant,
            containerColor = if (occupied) tokens.successContainer else tokens.hairline,
            contentColor = if (occupied) tokens.success else tokens.mutedText,
        )
    }
}
