package com.billingpro.admin.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.billingpro.admin.core.ui.theme.AccentBlue
import com.billingpro.admin.core.ui.theme.AccentCyan
import com.billingpro.admin.core.ui.theme.AccentGreen
import com.billingpro.admin.core.ui.theme.AccentAmber
import com.billingpro.admin.core.ui.theme.AccentRose
import com.billingpro.admin.core.ui.theme.NavyBorderSubtle
import com.billingpro.admin.core.ui.theme.TextPrimary
import com.billingpro.admin.core.ui.theme.TextSecondary
import com.billingpro.admin.models.SalesChartPoint
import com.billingpro.admin.utils.CurrencyFormatter
import kotlin.math.abs

@Composable
fun InteractiveSalesAreaChart(
    points: List<SalesChartPoint>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        Text(
            text = "No sales data recorded yet for this period.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(vertical = 20.dp)
        )
        return
    }

    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val selected = points.getOrNull(selectedIndex) ?: points.last()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = selected.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = CurrencyFormatter.format(selected.amount, currencySymbol),
                    style = MaterialTheme.typography.titleLarge,
                    color = AccentCyan
                )
            }
            Text(
                text = "Tap chart to inspect",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.size == 1) {
                            selectedIndex = 0
                        } else {
                            val stepX = size.width.toFloat() / (points.size - 1).coerceAtLeast(1)
                            val closest = points.indices.minByOrNull { idx ->
                                abs(offset.x - idx * stepX)
                            } ?: 0
                            selectedIndex = closest
                        }
                    }
                }
        ) {
            val maxVal = (points.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(1.0)
            val width = size.width
            val height = size.height
            val padTop = 14f
            val padBottom = 18f
            val usableHeight = (height - padTop - padBottom).coerceAtLeast(1f)

            // Grid lines
            for (i in 0..3) {
                val y = padTop + (usableHeight * i / 3f)
                drawLine(
                    color = NavyBorderSubtle,
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = 1f
                )
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) width / 2f else (idx.toFloat() / (points.size - 1)) * width
                val ratio = (pt.amount / maxVal).toFloat().coerceIn(0f, 1f)
                val y = padTop + usableHeight * (1f - ratio)
                Offset(x, y)
            }

            if (coords.size > 1) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        lineTo(coords[i].x, coords[i].y)
                    }
                }
                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, height - padBottom)
                    lineTo(coords.first().x, height - padBottom)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(AccentCyan.copy(alpha = 0.35f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = AccentCyan,
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }

            coords.forEachIndexed { idx, offset ->
                val isSelected = idx == selectedIndex
                if (isSelected) {
                    drawLine(
                        color = AccentBlue.copy(alpha = 0.5f),
                        start = Offset(offset.x, padTop),
                        end = Offset(offset.x, height - padBottom),
                        strokeWidth = 2f
                    )
                }
                drawCircle(
                    color = if (isSelected) AccentBlue else AccentCyan,
                    radius = if (isSelected) 9f else 5f,
                    center = offset
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            if (points.size > 2) {
                Text(points[points.size / 2].label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Text(points.last().label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
fun UserStatusDonutChart(
    approved: Int,
    pending: Int,
    blocked: Int,
    modifier: Modifier = Modifier
) {
    val total = (approved + pending + blocked).coerceAtLeast(1)
    val slices = listOf(
        Triple("Approved", approved, AccentGreen),
        Triple("Pending", pending, AccentAmber),
        Triple("Blocked", blocked, AccentRose)
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Canvas(modifier = Modifier.size(110.dp)) {
            var startAngle = -90f
            val stroke = Stroke(width = 20f, cap = StrokeCap.Butt)
            slices.forEach { (_, count, color) ->
                if (count > 0) {
                    val sweep = (count.toFloat() / total) * 360f
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        size = Size(size.width, size.height),
                        style = stroke
                    )
                    startAngle += sweep
                }
            }
            if (approved + pending + blocked == 0) {
                drawArc(
                    color = NavyBorderSubtle,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    size = Size(size.width, size.height),
                    style = stroke
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            slices.forEach { (label, count, color) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(modifier = Modifier.size(10.dp)) {
                        drawCircle(color = color)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$label: $count",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}
