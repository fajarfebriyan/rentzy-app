package com.rentzy.property_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.component.RentzySearchField
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.localstorage.SettingsStore
import com.rentzy.property_api.model.PropertyListItem
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PropertyListScreen(
    modifier: Modifier = Modifier,
    onOpenProperty: (Long) -> Unit = {},
    onAddProperty: () -> Unit = {},
    viewModel: PropertyListViewModel = koinViewModel(),
    settingsStore: SettingsStore = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = PropertyStrings(language)
    val tokens = RentzyTheme.tokens

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Header block (white)
        Column(
            Modifier
                .fillMaxWidth()
                .background(tokens.surfaceElevated)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 18.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    strings.propertiesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onAddProperty),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(RentzyIcons.Plus, contentDescription = strings.addProperty, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            RentzySearchField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = strings.searchPlaceholder,
            )
        }

        when (val items = state.items) {
            Resource.Uninitialized, Resource.Loading -> RentzyLoading(Modifier.fillMaxSize())
            Resource.Empty -> RentzyEmptyState(title = strings.emptyTitle, message = strings.emptyBody, modifier = Modifier.fillMaxSize())
            is Resource.Error -> RentzyEmptyState(title = strings.errorTitle, message = items.throwable.message, modifier = Modifier.fillMaxSize())
            is Resource.Success -> {
                val q = state.query.trim()
                val visible = if (q.isEmpty()) items.data else items.data.filter {
                    it.property.name.contains(q, ignoreCase = true) || it.property.address.contains(q, ignoreCase = true)
                }
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(visible, key = { it.property.id }) { item ->
                        PropertyCard(item, strings) { onOpenProperty(item.property.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertyCard(item: PropertyListItem, strings: PropertyStrings, onClick: () -> Unit) {
    val tokens = RentzyTheme.tokens
    Column(
        Modifier
            .fillMaxWidth()
            .clip(tokens.cardShape)
            .background(tokens.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(15.dp)).background(tokens.headerGradient),
                contentAlignment = Alignment.Center,
            ) {
                Icon(RentzyIcons.Building, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(item.property.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                if (item.property.address.isNotBlank()) {
                    Text(item.property.address, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                }
            }
            Icon(RentzyIcons.ChevronRight, contentDescription = null, tint = tokens.faintText, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(strings.unitsCount(item.unitCount), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = tokens.mutedText)
            Text(strings.occupiedOfTotal(item.occupiedCount, item.unitCount), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = tokens.success)
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(5.dp)).background(tokens.hairline)) {
            Box(Modifier.fillMaxWidth(item.occupancyRatio).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(tokens.success))
        }
    }
}
