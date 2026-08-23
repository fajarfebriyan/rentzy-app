package com.rentzy.design.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rentzy.design.theme.RentzyTheme

/** A bordered 52dp field that opens a dropdown menu. [extraActionLabel], when set, appends a
 *  pink action row at the bottom of the menu (e.g. "+ Add type"). */
@Composable
fun RentzyDropdownField(
    label: String,
    selectedText: String,
    options: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    placeholder: String = "",
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null,
) {
    val tokens = RentzyTheme.tokens
    var expanded by remember { mutableStateOf(false) }
    Column(modifier) {
        RentzyFieldLabel(label)
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(tokens.tileShape)
                    .border(BorderStroke(1.5.dp, tokens.hairline), tokens.tileShape)
                    .background(tokens.surfaceElevated)
                    .clickable { expanded = true }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedText.ifEmpty { placeholder },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selectedText.isEmpty()) FontWeight.Medium else FontWeight.Bold,
                    color = if (selectedText.isEmpty()) tokens.faintText else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(RentzyIcons.ChevronRight, contentDescription = null, tint = tokens.faintText)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEachIndexed { index, option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = { expanded = false; onSelect(index) },
                    )
                }
                if (extraActionLabel != null && onExtraAction != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                extraActionLabel,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        onClick = { expanded = false; onExtraAction() },
                    )
                }
            }
        }
    }
}
