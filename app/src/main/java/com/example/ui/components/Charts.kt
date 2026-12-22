package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.model.AssetCategory
import com.example.data.model.CurrencyOption
import com.example.data.util.Formatters

@Composable
fun CategoryBreakdownBar(
    categoryTotals: Map<AssetCategory, Double>,
    currency: CurrencyOption,
    modifier: Modifier = Modifier
) {
    val total = categoryTotals.values.sum().coerceAtLeast(0.01)
    val entries = categoryTotals.entries.filter { it.value > 0.0 }.sortedByDescending { it.value }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (entries.isEmpty()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            ) {
                drawRoundRect(
                    color = Color.Gray.copy(alpha = 0.2f),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
        } else {
            val trackBg = MaterialTheme.colorScheme.surfaceVariant
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
            ) {
                val gap = 4.dp.toPx()
                val usableWidth = (size.width - gap * (entries.size - 1)).coerceAtLeast(1f)
                drawRoundRect(
                    color = trackBg,
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                var x = 0f
                entries.forEachIndexed { idx, (cat, value) ->
                    val frac = (value / total).toFloat()
                    val segWidth = if (idx == entries.lastIndex) {
                        (size.width - x).coerceAtLeast(2f)
                    } else {
                        (usableWidth * frac).coerceAtLeast(4f)
                    }
                    drawRoundRect(
                        color = categoryColor(cat),
                        topLeft = Offset(x, 0f),
                        size = Size(segWidth.coerceAtMost(size.width - x), size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                    x += segWidth + gap
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                entries.take(5).forEach { (cat, value) ->
                    val pct = (value / total) * 100.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InlineStatusDot(color = categoryColor(cat), size = 9.dp)
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = Formatters.formatPercent(pct),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        MonoValueText(
                            text = Formatters.formatMoneyCompact(value, currency),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

data class ValueTrendPoint(
    val label: String,
    val value: Double
)

@Composable
fun ValueTrendLineChart(
    points: List<ValueTrendPoint>,
    currency: CurrencyOption,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    val minVal = points.minOf { it.value }
    val maxVal = points.maxOf { it.value }
    val range = (maxVal - minVal).takeIf { it > 0.01 } ?: maxOf(maxVal * 0.2, 10.0)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MonoValueText(
                text = Formatters.formatMoneyCompact(maxVal, currency),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${points.size} snapshot${if (points.size == 1) "" else "s"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            val hPad = 12.dp.toPx()
            val vPad = 14.dp.toPx()
            val drawW = (size.width - hPad * 2f).coerceAtLeast(1f)
            val drawH = (size.height - vPad * 2f).coerceAtLeast(1f)

            // Horizontal guide lines
            for (i in 0..2) {
                val y = vPad + (drawH * i / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val coords = if (points.size == 1) {
                val y = vPad + drawH * 0.5f
                listOf(Offset(hPad, y), Offset(size.width - hPad, y))
            } else {
                points.mapIndexed { idx, pt ->
                    val x = hPad + (drawW * idx / (points.size - 1).toFloat())
                    val norm = ((pt.value - minVal) / range).toFloat().coerceIn(0f, 1f)
                    val y = vPad + drawH * (1f - norm)
                    Offset(x, y)
                }
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, size.height - 2.dp.toPx())
                lineTo(coords.first().x, size.height - 2.dp.toPx())
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                    startY = vPad,
                    endY = size.height
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            coords.forEachIndexed { idx, pt ->
                val radius = if (idx == coords.lastIndex) 5.5.dp.toPx() else 3.dp.toPx()
                drawCircle(color = Color.White, radius = radius + 1.5.dp.toPx(), center = pt)
                drawCircle(color = lineColor, radius = radius, center = pt)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (points.size > 1) {
                Text(
                    text = points.last().label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    illustration: @Composable (() -> Unit)? = null,
    action: @Composable (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            illustration?.invoke()
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            action?.invoke()
        }
    }
}
