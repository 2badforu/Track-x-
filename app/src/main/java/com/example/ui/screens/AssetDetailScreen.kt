package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Asset
import com.example.data.model.CheckInLog
import com.example.data.model.CurrencyOption
import com.example.data.model.ValuationEntry
import com.example.data.util.Formatters
import com.example.ui.components.AssetAvatar
import com.example.ui.components.MonoValueText
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.ValueTrendLineChart
import com.example.ui.components.ValueTrendPoint
import com.example.ui.components.conditionColor
import com.example.ui.components.outcomeColor
import com.example.ui.components.statusColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldVibrant

@Composable
fun AssetDetailScreen(
    asset: Asset,
    checkIns: List<CheckInLog>,
    valuations: List<ValuationEntry>,
    currency: CurrencyOption,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onLogCheckIn: () -> Unit,
    onRevalue: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showDeleteDialog by remember { mutableStateOf(false) }

    val assetCheckIns = remember(checkIns, asset.id) {
        checkIns.filter { it.assetId == asset.id }
    }
    val assetValuations = remember(valuations, asset.id) {
        valuations.filter { it.assetId == asset.id }
    }
    val trendPoints = remember(assetValuations, asset.currentValue) {
        if (assetValuations.isEmpty()) {
            listOf(ValueTrendPoint("Now", asset.currentValue))
        } else {
            assetValuations
                .sortedBy { it.createdAt?.seconds ?: 0L }
                .takeLast(12)
                .map { ValueTrendPoint(Formatters.formatRelativeDateKey(it.recordedDateKey), it.value) }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = { Text(stringResource(R.string.confirm_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_asset_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                    Text(
                        text = asset.categoryEnum.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onShare, modifier = Modifier.testTag("detail_share_button")) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.action_share))
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("detail_edit_button")) {
                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.action_edit))
                    }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.testTag("detail_delete_button")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (asset.localPhotoUri.isNotBlank()) {
                                AsyncImage(
                                    model = asset.localPhotoUri,
                                    contentDescription = stringResource(R.string.cd_asset_photo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                if (asset.localPhotoUri.isBlank()) {
                                    AssetAvatar(asset.categoryEnum, "", size = 56.dp)
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = asset.name,
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                    if (asset.subtitle.isNotBlank()) {
                                        Text(
                                            text = asset.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PillTag(asset.conditionEnum.label, conditionColor(asset.conditionEnum))
                                        PillTag(asset.statusEnum.label, statusColor(asset.statusEnum))
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                DetailMetricColumn(
                                    label = "Current value",
                                    value = Formatters.formatMoney(asset.currentValue, currency),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                DetailMetricColumn(
                                    label = "Paid",
                                    value = Formatters.formatMoney(asset.purchasePrice, currency)
                                )
                                DetailMetricColumn(
                                    label = "Cost / day",
                                    value = Formatters.formatMoney(Formatters.costPerDay(asset), currency)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onLogCheckIn,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldVibrant),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_check_in_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Check In")
                                }
                                OutlinedButton(
                                    onClick = onRevalue,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("detail_revalue_button")
                                ) {
                                    Icon(Icons.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Revalue")
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Specifications",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            SpecRow("Serial / SKU", asset.serialNumber.ifBlank { "—" })
                            SpecRow("Location", asset.location.ifBlank { "Unassigned" })
                            SpecRow("Purchased", Formatters.formatDate(asset.purchaseDateMillis))
                            SpecRow(
                                "Warranty",
                                asset.warrantyExpiryMillis?.let { millis ->
                                    val days = Formatters.daysUntil(millis) ?: 0L
                                    when {
                                        days < 0 -> "${Formatters.formatDate(millis)} (Expired)"
                                        days <= 30 -> "${Formatters.formatDate(millis)} (${days}d left)"
                                        else -> Formatters.formatDate(millis)
                                    }
                                } ?: "Not tracked",
                                valueColor = run {
                                    val days = Formatters.daysUntil(asset.warrantyExpiryMillis)
                                    when {
                                        days != null && days < 0 -> CrimsonError
                                        days != null && days <= 30 -> AmberWarning
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                }
                            )
                            SpecRow("Monitoring cadence", asset.frequencyEnum.label)
                            SpecRow("Depreciation rate", "${Formatters.formatPercent(asset.annualDepreciationPct)} / year")
                            SpecRow(
                                "Last checked",
                                if (asset.lastCheckedDateKey.isBlank()) "Never"
                                else "${Formatters.formatRelativeDateKey(asset.lastCheckedDateKey)} (${asset.lastCheckStatus ?: "OK"})"
                            )
                            if (asset.notes.isNotBlank()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = asset.notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Value history",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            ValueTrendLineChart(
                                points = trendPoints,
                                currency = currency,
                                lineColor = EmeraldVibrant
                            )
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Check-in log (${assetCheckIns.size})",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (assetCheckIns.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No inspections logged yet. Tap \"Check In\" above to start building a verified history.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(assetCheckIns.take(10), key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(outcomeColor(log.outcomeEnum), CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${log.outcomeEnum.label} • ${log.conditionEnum.label}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    if (log.note.isNotBlank() || log.location.isNotBlank()) {
                                        Text(
                                            text = listOf(log.location, log.note).filter { it.isNotBlank() }.joinToString(" — "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = Formatters.formatRelativeDateKey(log.dateKey),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailMetricColumn(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        MonoValueText(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = color
        )
    }
}

@Composable
private fun SpecRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = FontWeight.Medium
        )
    }
}
