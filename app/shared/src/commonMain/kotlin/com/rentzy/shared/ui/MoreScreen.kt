package com.rentzy.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.database.SampleDataSeeder
import com.rentzy.design.component.RentzyButton
import com.rentzy.design.component.RentzyGradientHeader
import com.rentzy.design.component.RentzySecondaryButton
import com.rentzy.design.theme.RentzyTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/**
 * The "Lainnya" tab. For now a home for demo/data tools; settings and reports
 * screens land here later.
 */
@Composable
fun MoreScreen(
    strings: ShellStrings,
    modifier: Modifier = Modifier,
    seeder: SampleDataSeeder = koinInject(),
    dispatchers: CoroutineDispatchers = koinInject(),
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        RentzyGradientHeader {
            Text(
                strings.more,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
            )
        }
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                strings.sampleDataSection,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = RentzyTheme.tokens.faintText,
            )
            Text(
                strings.sampleDataHint,
                style = MaterialTheme.typography.bodyMedium,
                color = RentzyTheme.tokens.mutedText,
            )
            RentzyButton(
                text = strings.fillSampleData,
                onClick = {
                    if (!busy) scope.launch {
                        busy = true
                        withContext(dispatchers.io) { seeder.seed() }
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
            )
            RentzySecondaryButton(
                text = strings.clearAllData,
                onClick = {
                    if (!busy) scope.launch {
                        busy = true
                        withContext(dispatchers.io) { seeder.clear() }
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
            )
        }
    }
}
