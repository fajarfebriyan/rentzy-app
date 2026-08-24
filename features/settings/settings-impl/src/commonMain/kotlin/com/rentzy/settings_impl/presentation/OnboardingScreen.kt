package com.rentzy.settings_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.design.component.RentzyButton
import com.rentzy.design.component.RentzyGradientHeader
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.design.component.RentzyMark
import com.rentzy.design.theme.RentzyTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = SettingsStrings(state.language)

    LaunchedEffect(state.finished) { if (state.finished) onFinished() }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (state.step) {
            0 -> StepLanguage(state, strings, viewModel)
            1 -> StepProfile(state, strings, viewModel)
            else -> StepProperty(state, strings, viewModel)
        }
    }
}

@Composable
private fun Dots(active: Int) {
    val tokens = RentzyTheme.tokens
    Row(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        repeat(3) { i ->
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .height(7.dp)
                    .width(if (i == active) 22.dp else 7.dp)
                    .clip(tokens.pillShape)
                    .background(if (i == active) MaterialTheme.colorScheme.primary else tokens.hairline),
            )
        }
    }
}

@Composable
private fun StepLanguage(state: OnboardingState, s: SettingsStrings, vm: OnboardingViewModel) {
    RentzyGradientHeader {
        RentzyMark(Modifier.size(44.dp))
        Spacer(Modifier.height(16.dp))
        Text(s.welcomeTitle, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text(s.welcomeSubtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White)
    }
    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(s.languageLabel, style = MaterialTheme.typography.labelMedium, color = RentzyTheme.tokens.faintText, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LangChip("🇬🇧 English", state.language == AppLanguage.EN, Modifier.weight(1f)) { vm.selectLanguage(AppLanguage.EN) }
            LangChip("🇮🇩 Indonesia", state.language == AppLanguage.ID, Modifier.weight(1f)) { vm.selectLanguage(AppLanguage.ID) }
        }
        Spacer(Modifier.height(4.dp))
        Text(s.currencyLabel, style = MaterialTheme.typography.labelMedium, color = RentzyTheme.tokens.faintText, fontWeight = FontWeight.Bold)
        CurrencyCard(s.currencyRupiah, state.currencyCode)
        Spacer(Modifier.height(8.dp))
        Dots(0)
        RentzyButton(text = s.next, onClick = { vm.next() })
    }
}

@Composable
private fun StepProfile(state: OnboardingState, s: SettingsStrings, vm: OnboardingViewModel) {
    StepScaffold(step = 2, s = s, onBack = { vm.back() }) {
        Text(s.nameTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Text(s.nameSubtitle, style = MaterialTheme.typography.bodyMedium, color = RentzyTheme.tokens.mutedText)
        Spacer(Modifier.height(8.dp))
        RentzyLabeledField(s.fullNameLabel, state.ownerName, vm::onName, placeholder = s.fullNamePlaceholder)
        RentzyLabeledField(s.whatsappOptionalLabel, state.ownerPhone, vm::onPhone, placeholder = s.phonePlaceholder, keyboardType = KeyboardType.Phone)
        InfoNote(s.nameHint)
        Spacer(Modifier.height(4.dp))
        Dots(1)
        RentzyButton(text = s.next, onClick = { vm.next() }, enabled = state.canAdvanceFromProfile)
    }
}

@Composable
private fun StepProperty(state: OnboardingState, s: SettingsStrings, vm: OnboardingViewModel) {
    StepScaffold(step = 3, s = s, onBack = { vm.back() }) {
        Text(s.firstPropertyTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Text(s.firstPropertySubtitle, style = MaterialTheme.typography.bodyMedium, color = RentzyTheme.tokens.mutedText)
        Spacer(Modifier.height(8.dp))
        RentzyLabeledField(s.propertyNameLabel, state.propertyName, vm::onPropertyName, placeholder = s.propertyNamePlaceholder)
        RentzyLabeledField(s.addressLabel, state.propertyAddress, vm::onPropertyAddress, placeholder = s.addressPlaceholder)
        Spacer(Modifier.height(4.dp))
        Dots(2)
        RentzyButton(text = s.finish, onClick = { vm.finish() }, enabled = state.canFinish)
    }
}

@Composable
private fun StepScaffold(step: Int, s: SettingsStrings, onBack: () -> Unit, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 52.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(s.back, color = RentzyTheme.tokens.mutedText, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onBack() })
        Text(s.stepOf(step), color = RentzyTheme.tokens.faintText, fontWeight = FontWeight.SemiBold)
    }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

@Composable
private fun LangChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tokens = RentzyTheme.tokens
    Box(
        modifier
            .height(56.dp)
            .clip(tokens.tileShape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else tokens.surfaceElevated)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontWeight = FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.primary else tokens.mutedText)
    }
}

@Composable
private fun CurrencyCard(name: String, code: String) {
    val tokens = RentzyTheme.tokens
    Row(
        Modifier.fillMaxWidth().clip(tokens.tileShape).background(tokens.surfaceElevated).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Text("Rp", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
        }
        Column(Modifier.weight(1f)) {
            Text(name, fontWeight = FontWeight.Bold)
            Text("$code · Rp 1.000.000", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        }
    }
}

@Composable
private fun InfoNote(text: String) {
    val tokens = RentzyTheme.tokens
    Box(Modifier.fillMaxWidth().clip(tokens.tileShape).background(MaterialTheme.colorScheme.primaryContainer).padding(14.dp)) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
}
