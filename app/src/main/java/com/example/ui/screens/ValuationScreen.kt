package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Asset
import com.example.data.model.CurrencyOption
import com.example.data.model.PortfolioSummary
import com.example.data.model.ValuationEntry
import com.example.data.util.Formatters
import com.example.ui.components.AssetAvatar
import com.example.ui.components.CategoryBreakdownBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoValueText
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.ValueTrendLineChart
import com.example.ui.components.ValueTrendPoint
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldVibrant

@Composable
fun ValuationScreen(
    assets: List<Asset>,
    valuations: List<ValuationEntry>,
    summary: PortfolioSummary,
    currency: CurrencyOption,
    onRevalueAsset: (Asset) -> Unit,
    onOpenAsset: (Asset) -> Unit,
    onExportCsv: () -> Unit
) {
    val activeAssets = remember(assets) { assets.filter { it.countsTowardPortfolio } }
    val trendPoints = remember(valuations, summary.totalCurrentValue) {
        buildPortfolioTrendPoints(valuations, summary.totalCurrentValue)
    }
    val warranties = remember(activeAssets) {
        activeAssets
            .filter { it.warrantyExpiryMillis != null && it.warrantyExpiryMillis > 0L }
            .sortedBy { it.warrantyExpiryMillis }
    }
    val avgRetention = if (summary.totalPurchaseCost > 0.0) {
        (summary.totalCurrentValue / summary.totalPurchaseCost) * 100.0
    } else 100.0
    val totalDailyCost = activeAssets.sumOf { Formatters.costPerDay(it) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (activeAssets.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = stringResource(R.string.empty_valuation_title),
                        description = stringResource(R.string.empty_valuation_desc)
                    )
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Portfolio trend",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    MonoValueText(
                                        text = Formatters.formatMoney(summary.totalCurrentValue, currency),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                OutlinedButton(
                                    onClick = onExportCsv,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("export_csv_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("CSV")
                                }
                            }

                            ValueTrendLineChart(
                                points = trendPoints,
                                currency = currency,
                                lineColor = EmeraldVibrant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ValuationStatBox(
                                    label = "Value retained",
                                    value = Formatters.formatPercent(avgRetention),
                                    modifier = Modifier.weight(1f)
                                )
                                ValuationStatBox(
                                    label = "Est. cost / day",
                                    value = Formatters.formatMoney(totalDailyCost, currency),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Category allocation",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            CategoryBreakdownBar(
                                categoryTotals = summary.categoryTotals,
                                currency = currency
                            )
                        }
                    }
                }

                if (warranties.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Warranty timeline",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(warranties.take(5), key = { "war_${it.id}" }) { asset ->
                        val days = Formatters.daysUntil(asset.warrantyExpiryMillis) ?: 0L
                        val color = when {
                            days < 0 -> CrimsonError
                            days <= 30 -> AmberWarning
                            else -> EmeraldVibrant
                        }
                        val badge = when {
                            days < 0 -> "Expired"
                            days == 0L -> "Today"
                            else -> "${days}d left"
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAsset(asset) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = asset.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Ends ${Formatters.formatDate(asset.warrantyExpiryMillis ?: 0L)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                PillTag(text = badge, color = color)
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Depreciation & quick revalue",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                items(activeAssets.sortedByDescending { it.currentValue }, key = { "val_${it.id}" }) { asset ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAsset(asset) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AssetAvatar(asset.categoryEnum, asset.localPhotoUri, size = 44.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = asset.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Paid ${Formatters.formatMoneyCompact(asset.purchasePrice, currency)} • ${Formatters.formatPercent(asset.annualDepreciationPct)}/yr • ${Formatters.formatMoney(Formatters.costPerDay(asset), currency)}/d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                MonoValueText(
                                    text = Formatters.formatMoneyCompact(asset.currentValue, currency),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = Formatters.formatPercent(asset.valueDelta / maxOf(asset.purchasePrice, 1.0) * 100.0, includeSign = true),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (asset.valueDelta >= 0) EmeraldVibrant else AmberWarning
                                )
                            }
                            Surface(
                                onClick = { onRevalueAsset(asset) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .testTag("revalue_asset_${asset.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.action_revalue),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ValuationStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            MonoValueText(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun buildPortfolioTrendPoints(
    valuations: List<ValuationEntry>,
    currentTotal: Double
): List<ValueTrendPoint> {
    if (valuations.isEmpty()) {
        return listOf(ValueTrendPoint(label = "Today", value = currentTotal))
    }
    // Replay chronological asset value deltas to construct a real historical portfolio curve
    val chronological = valuations.sortedBy { it.createdAt?.seconds ?: 0L }
    val runningByAsset = mutableMapOf<String, Double>()
    val byDate = linkedMapOf<String, Double>()

    chronological.forEach { entry ->
        runningByAsset[entry.assetId] = entry.value
        val sum = runningByAsset.values.sum()
        byDate[entry.recordedDateKey] = sum
    }

    val points = byDate.entries.toList().takeLast(12).map { (dateKey, sum) ->
        ValueTrendPoint(label = Formatters.formatRelativeDateKey(dateKey), value = sum)
    }.toMutableList()

    if (points.isNotEmpty() && kotlin.math.abs(points.last().value - currentTotal) >= 0.5) {
        points.add(ValueTrendPoint(label = "Now", value = currentTotal))
    }
    return points
}
