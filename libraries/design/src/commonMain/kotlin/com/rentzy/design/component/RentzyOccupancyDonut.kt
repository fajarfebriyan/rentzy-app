package com.rentzy.design.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.rentzy.design.theme.RentzyTheme

/**
 * Ring gauge showing an occupancy [ratio] in 0f..1f. Draws a full track and a
 * foreground arc; the percentage is rendered in the middle.
 */
@Composable
fun RentzyOccupancyDonut(
    ratio: Float,
    modifier: Modifier = Modifier.size(56.dp),
) {
    val clamped = ratio.coerceIn(0f, 1f)
    val ring = MaterialTheme.colorScheme.primary
    val track = RentzyTheme.tokens.brandContainer
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(56.dp)) {
            val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            drawArc(color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
            drawArc(color = ring, startAngle = -90f, sweepAngle = 360f * clamped, useCenter = false, style = stroke)
        }
        Text(
            "${(clamped * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}
