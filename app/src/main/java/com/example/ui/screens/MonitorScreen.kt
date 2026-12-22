package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Asset
import com.example.data.model.CheckInLog
import com.example.data.model.CheckOutcome
import com.example.data.model.PortfolioSummary
import com.example.data.util.Formatters
import com.example.ui.components.AssetAvatar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoValueText
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.outcomeColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldVibrant

@Composable
fun MonitorScreen(
    assets: List<Asset>,
    checkIns: List<CheckInLog>,
    summary: PortfolioSummary,
    onCheckInWithDialog: (Asset, CheckOutcome) -> Unit,
    onQuickCheckOk: (Asset) -> Unit,
    onOpenAsset: (Asset) -> Unit
) {
    val todayKey = Formatters.todayDateKey()
    val dueAssets = assets.filter { Formatters.isDueForCheck(it, todayKey) }
    val checkedTodayAssets = assets.filter { it.lastCheckedDateKey == todayKey }
    val totalToday = dueAssets.size + checkedTodayAssets.size

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Daily Monitor",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = Formatters.formatDate(System.currentTimeMillis()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = EmeraldVibrant.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = EmeraldVibrant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    MonoValueText(
                                        text = "${summary.streakDays}d streak",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldVibrant
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { summary.dailyProgress },
                            color = EmeraldVibrant,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${checkedTodayAssets.size} checked today",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (totalToday == 0) "Add assets to start" else "${dueAssets.size} remaining",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (dueAssets.isNotEmpty()) AmberWarning else EmeraldVibrant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (dueAssets.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Due for inspection (${dueAssets.size})",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(dueAssets, key = { "due_${it.id}" }) { asset ->
                    MonitorDueCard(
                        asset = asset,
                        onOpenAsset = { onOpenAsset(asset) },
                        onQuickOk = { onQuickCheckOk(asset) },
                        onReportIssue = { onCheckInWithDialog(asset, CheckOutcome.ISSUE) },
                        onReportMissing = { onCheckInWithDialog(asset, CheckOutcome.MISSING) }
                    )
                }
            } else {
                item {
                    EmptyStateCard(
                        title = if (assets.isEmpty()) stringResource(R.string.empty_monitor_title) else "All caught up for today",
                        description = if (assets.isEmpty()) {
                            stringResource(R.string.empty_monitor_desc)
                        } else {
                            "Every scheduled item has been monitored. Great work keeping your inventory accurate."
                        },
                        illustration = {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(EmeraldVibrant.copy(alpha = 0.14f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.TaskAlt,
                                    contentDescription = null,
                                    tint = EmeraldVibrant,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    )
                }
            }

            if (checkedTodayAssets.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Verified today (${checkedTodayAssets.size})",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(checkedTodayAssets, key = { "checked_${it.id}" }) { asset ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAsset(asset) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AssetAvatar(asset.categoryEnum, asset.localPhotoUri, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = asset.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${asset.location.ifBlank { asset.categoryEnum.label }} • ${asset.conditionEnum.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val outcome = asset.lastOutcomeEnum ?: CheckOutcome.OK
                            PillTag(text = outcome.label, color = outcomeColor(outcome))
                        }
                    }
                }
            }

            if (checkIns.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recent check-in log",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(checkIns.take(15), key = { it.id }) { log ->
                    CheckInHistoryRow(log = log)
                }
            }
        }
    }
}

@Composable
private fun MonitorDueCard(
    asset: Asset,
    onOpenAsset: () -> Unit,
    onQuickOk: () -> Unit,
    onReportIssue: () -> Unit,
    onReportMissing: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAsset)
            .testTag("monitor_due_card_${asset.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AssetAvatar(asset.categoryEnum, asset.localPhotoUri, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${asset.location.ifBlank { asset.categoryEnum.label }} • ${asset.frequencyEnum.label} check",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = if (asset.lastCheckedDateKey.isBlank()) "New" else Formatters.formatRelativeDateKey(asset.lastCheckedDateKey),
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberWarning,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onQuickOk,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldVibrant),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("monitor_ok_${asset.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("OK", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onReportIssue,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberWarning),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("monitor_issue_${asset.id}")
                ) {
                    Icon(Icons.Rounded.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Issue", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onReportMissing,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("monitor_missing_${asset.id}")
                ) {
                    Icon(Icons.Rounded.SearchOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Missing", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CheckInHistoryRow(log: CheckInLog) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(outcomeColor(log.outcomeEnum), CircleShape)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = log.assetName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(log.conditionEnum.label)
                        if (log.location.isNotBlank()) append(" • ${log.location}")
                        if (log.note.isNotBlank()) append(" — ${log.note}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                PillTag(text = log.outcomeEnum.label, color = outcomeColor(log.outcomeEnum))
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = Formatters.formatRelativeDateKey(log.dateKey),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
