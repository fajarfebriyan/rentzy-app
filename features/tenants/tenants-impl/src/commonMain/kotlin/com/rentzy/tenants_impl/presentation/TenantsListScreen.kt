package com.rentzy.tenants_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.component.RentzySearchField
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.localstorage.SettingsStore
import com.rentzy.tenants_impl.domain.TenantListItem
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** How many rows from the end trigger loading the next page. */
private const val LOAD_MORE_THRESHOLD = 5

@Composable
fun TenantsListScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onOpenTenant: (Long) -> Unit = {},
    onNewLease: () -> Unit = {},
    settingsStore: SettingsStore = koinInject(),
    viewModel: TenantsListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = TenantsStrings(language)
    val tokens = RentzyTheme.tokens

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.background(MaterialTheme.colorScheme.surface).windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(RentzyIcons.ChevronLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
                Text(strings.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tokens.accent).clickable { onNewLease() }, contentAlignment = Alignment.Center) {
                    Icon(RentzyIcons.Plus, contentDescription = strings.newLeaseTitle, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
            RentzySearchField(state.query, viewModel::onQueryChange, strings.searchHint)
        }
        when (val items = state.items) {
            Resource.Uninitialized, Resource.Loading -> RentzyLoading(Modifier.fillMaxSize())
            Resource.Empty -> RentzyEmptyState(title = strings.emptyTitle, message = strings.emptyBody, modifier = Modifier.fillMaxSize())
            is Resource.Error -> RentzyEmptyState(title = strings.errorTitle, modifier = Modifier.fillMaxSize())
            is Resource.Success -> {
                val listState = rememberLazyListState()
                // Widen the window as the user nears the end of the loaded rows.
                LaunchedEffect(listState, items.data.size, state.hasMore) {
                    snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
                        .collect { lastVisible ->
                            if (state.hasMore && lastVisible >= items.data.size - LOAD_MORE_THRESHOLD) {
                                viewModel.loadMore()
                            }
                        }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items.data, key = { it.tenantId }) { item ->
                        TenantCard(item, strings, onClick = { onOpenTenant(item.tenantId) })
                    }
                    if (state.appending) {
                        item(key = "loading-more") {
                            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.5.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TenantCard(item: TenantListItem, strings: TenantsStrings, onClick: () -> Unit) {
    val tokens = RentzyTheme.tokens
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.surfaceElevated).clickable { onClick() }.padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(tokens.accentContainer), contentAlignment = Alignment.Center) {
            Text(item.initials, fontWeight = FontWeight.ExtraBold, color = tokens.accent, style = MaterialTheme.typography.titleMedium)
        }
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
            Text(item.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            Text(item.unitLabel ?: strings.noActiveLease, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        }
        val label = strings.paymentStatusLabel(item.paymentStatus)
        if (label != null) {
            val dot = statusDotColor(item.paymentStatus!!, tokens)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = dot)
            }
        }
    }
}

// PARTIAL/UNPAID have no dedicated token; design amber #B45309.
private fun statusDotColor(status: BillStatus, tokens: com.rentzy.design.theme.RentzyTokens): Color = when (status) {
    BillStatus.PAID -> tokens.success
    BillStatus.LATE -> tokens.danger
    BillStatus.PARTIAL, BillStatus.UNPAID -> Color(0xFFB45309)
}
