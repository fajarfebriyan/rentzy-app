package com.rentzy.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rentzy.design.theme.RentzyTheme

/** A single upcoming/due bill row: urgency bar + tenant/unit + amount/due. */
@Composable
fun RentzyBillRow(
    tenant: String,
    unit: String,
    amount: String,
    due: String,
    accent: Color,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: (() -> Unit)? = null,
) {
    Card(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RentzyTheme.tokens.surfaceElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.width(8.dp).height(38.dp).clip(RoundedCornerShape(5.dp)).background(accent))
            Column(Modifier.weight(1f)) {
                Text(tenant, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(unit, style = MaterialTheme.typography.bodyMedium, color = RentzyTheme.tokens.mutedText)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(amount, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.ExtraBold)
                Text(due, style = MaterialTheme.typography.labelMedium, color = accent, textAlign = TextAlign.End)
            }
        }
    }
}
