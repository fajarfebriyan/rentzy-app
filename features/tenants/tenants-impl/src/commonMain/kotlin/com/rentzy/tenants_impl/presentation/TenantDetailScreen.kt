package com.rentzy.tenants_impl.presentation

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import com.rentzy.ads.AdBanner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.component.RentzyWhatsAppButton
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.ktutil.share.WhatsAppLink
import com.rentzy.localstorage.SettingsStore
import com.rentzy.tenants_impl.data.TenantMapper
import com.rentzy.tenants_impl.domain.TenantDetail
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun TenantDetailScreen(
    tenantId: Long,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    settingsStore: SettingsStore = koinInject(),
    viewModel: TenantDetailViewModel = koinViewModel { parametersOf(tenantId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()
    val strings = TenantsStrings(language)

    // Reload when this screen is revealed again so edits made elsewhere show on return.
    LaunchedEffect(Unit) { viewModel.load() }

    var showEdit by remember { mutableStateOf(false) }
    // Bumped on every "edit" tap so TenantFormSheet's koinViewModel gets a fresh instance
    // instead of a Koin/ViewModelStore-cached one carrying a stale savedTenantId.
    var editNonce by remember { mutableStateOf(0) }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(start = 8.dp, end = 20.dp, top = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(RentzyIcons.ChevronLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface) }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { editNonce++; showEdit = true }, enabled = state.detail is Resource.Success) {
                Icon(RentzyIcons.Pencil, contentDescription = strings.editTenant, tint = RentzyTheme.tokens.mutedText)
            }
        }
        when (val d = state.detail) {
            Resource.Uninitialized, Resource.Loading -> RentzyLoading(Modifier.fillMaxSize())
            is Resource.Error -> RentzyEmptyState(title = strings.errorTitle, modifier = Modifier.fillMaxSize())
            Resource.Empty -> RentzyEmptyState(title = strings.errorTitle, modifier = Modifier.fillMaxSize())
            is Resource.Success -> TenantDetailBody(d.data, currency, strings, Modifier.weight(1f))
        }
        // No bottom actions on this page, so the banner is pinned at the bottom like on the tabs.
        AdBanner(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
    }

    if (showEdit) {
        TenantFormSheet(
            tenantId = tenantId,
            openKey = editNonce,
            onDismiss = { showEdit = false },
            onSaved = { showEdit = false; viewModel.load() },
        )
    }
}

@Composable
private fun TenantDetailBody(detail: TenantDetail, currency: String, strings: TenantsStrings, modifier: Modifier) {
    val tokens = RentzyTheme.tokens
    val uriHandler = LocalUriHandler.current
    val t = detail.tenant
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {

        // avatar + name + subtitle
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(82.dp).clip(RoundedCornerShape(26.dp)).background(tokens.accentContainer), contentAlignment = Alignment.Center) {
                Text(TenantMapper.initials(t.name), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = tokens.accent)
            }
            Text(t.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
            detail.unitSubtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText) }
        }

        if (t.phone.isNotBlank()) {
            RentzyWhatsAppButton(onClick = { uriHandler.openUri(WhatsAppLink.build(t.phone, "")) }, modifier = Modifier.fillMaxWidth())
        }

        // contact card
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tokens.surfaceElevated).padding(horizontal = 16.dp, vertical = 4.dp)) {
            InfoRow(strings.phoneLabel, t.phone.ifBlank { "—" }, divider = t.emergencyContact != null || t.idNumber != null)
            t.emergencyContact?.let { InfoRow(strings.emergencyLabel, it, divider = t.idNumber != null) }
            t.idNumber?.let { InfoRow(strings.idLabel, maskId(it), divider = false) }
        }

        // active lease(s) — a tenant may rent several units at once
        if (detail.activeLeases.isNotEmpty()) {
            SectionLabel(strings.activeLeaseSection)
            detail.activeLeases.forEach { lease ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.surfaceElevated).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(8.dp).height(36.dp).clip(RoundedCornerShape(5.dp)).background(tokens.success))
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("${lease.unitLabel} · ${formatCurrency(lease.rentAmount, currency)}${strings.rentSuffix(lease.billingPeriod)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text("${strings.shortDate(lease.startDate)} – ${strings.now}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                    }
                }
            }
        }

        // notes
        t.notes?.takeIf { it.isNotBlank() }?.let { notes ->
            SectionLabel(strings.notesSection)
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.surfaceElevated).padding(14.dp)) {
                Text(notes, style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText)
            }
        }
    }
}

@Composable private fun SectionLabel(text: String) =
    Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = RentzyTheme.tokens.faintText)

@Composable
private fun InfoRow(label: String, value: String, divider: Boolean) {
    val tokens = RentzyTheme.tokens
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.hairline))
    }
}

/** Show first 4 + last 4, mask the middle (design: 3273••••••••0004). */
private fun maskId(id: String): String {
    val digits = id.filter { it.isLetterOrDigit() }
    if (digits.length <= 8) return id
    return digits.take(4) + "•".repeat(8) + digits.takeLast(4)
}
