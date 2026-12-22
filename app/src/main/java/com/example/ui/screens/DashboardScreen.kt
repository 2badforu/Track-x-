package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Asset
import com.example.data.model.CurrencyOption
import com.example.data.model.PortfolioSummary
import com.example.data.util.Formatters
import com.example.ui.components.AssetAvatar
import com.example.ui.components.CategoryBreakdownBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoValueText
import com.example.ui.components.PillTag
import com.example.ui.components.ProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.conditionColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldForest
import com.example.ui.theme.EmeraldVibrant

@Composable
fun DashboardScreen(
    assets: List<Asset>,
    summary: PortfolioSummary,
    currency: CurrencyOption,
    onAddAsset: () -> Unit,
    onOpenMonitor: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenValuation: () -> Unit,
    onOpenAsset: (Asset) -> Unit,
    onQuickCheckOk: (Asset) -> Unit
) {
    val dueAssets = assets.filter { Formatters.isDueForCheck(it) }.take(4)
    val recentAssets = if (dueAssets.isNotEmpty()) dueAssets else assets.take(4)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                PortfolioHeroCard(
                    summary = summary,
                    currency = currency,
                    onClickMonitor = onOpenMonitor,
                    onClickValue = onOpenValuation
                )
            }

            if (assets.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AlertStatChip(
                            icon = Icons.Rounded.Schedule,
                            label = "Due today",
                            value = "${summary.dueTodayCount}",
                            accent = if (summary.dueTodayCount > 0) AmberWarning else EmeraldVibrant,
                            onClick = onOpenMonitor
                        )
                        AlertStatChip(
                            icon = Icons.Rounded.VerifiedUser,
                            label = "Warranty ≤30d",
                            value = "${summary.expiringWarrantyCount}",
                            accent = if (summary.expiringWarrantyCount > 0) AmberWarning else MaterialTheme.colorScheme.primary,
                            onClick = onOpenValuation
                        )
                        AlertStatChip(
                            icon = Icons.Rounded.ErrorOutline,
                            label = "Attention",
                            value = "${summary.attentionCount}",
                            accent = if (summary.attentionCount > 0) CrimsonError else EmeraldVibrant,
                            onClick = onOpenVault
                        )
                        AlertStatChip(
                            icon = Icons.Rounded.LocalFireDepartment,
                            label = "Streak",
                            value = "${summary.streakDays}d",
                            accent = EmeraldVibrant,
                            onClick = onOpenMonitor
                        )
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenValuation)
                            .testTag("dashboard_category_card")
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
                                Text(
                                    text = "Value by category",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${summary.activeCount} active",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            CategoryBreakdownBar(
                                categoryTotals = summary.categoryTotals,
                                currency = currency
                            )
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = if (dueAssets.isNotEmpty()) "Needs check-in today" else "Tracked highlights",
                        actionLabel = if (dueAssets.isNotEmpty()) "Open monitor" else "See all",
                        onActionClick = if (dueAssets.isNotEmpty()) onOpenMonitor else onOpenVault,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                items(recentAssets, key = { it.id }) { asset ->
                    DashboardAssetRow(
                        asset = asset,
                        currency = currency,
                        isDue = Formatters.isDueForCheck(asset),
                        onClick = { onOpenAsset(asset) },
                        onQuickCheckOk = { onQuickCheckOk(asset) }
                    )
                }
            } else {
                item {
                    EmptyStateCard(
                        title = stringResource(R.string.empty_inventory_title),
                        description = stringResource(R.string.empty_inventory_desc),
                        illustration = {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_inventory),
                                contentDescription = stringResource(R.string.cd_empty_vault),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        },
                        action = {
                            Button(
                                onClick = onAddAsset,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("empty_dashboard_add_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_add_asset))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PortfolioHeroCard(
    summary: PortfolioSummary,
    currency: CurrencyOption,
    onClickMonitor: () -> Unit,
    onClickValue: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = EmeraldForest,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClickValue)
            .testTag("portfolio_hero_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_vault_banner),
                contentDescription = stringResource(R.string.cd_vault_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                EmeraldForest.copy(alpha = 0.88f),
                                Color(0xFF0A2E26).copy(alpha = 0.65f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "TOTAL PORTFOLIO VALUE",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBright,
                            fontWeight = FontWeight.Bold
                        )
                        MonoValueText(
                            text = Formatters.formatMoney(summary.totalCurrentValue, currency),
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val isPositive = summary.netChange >= 0.0
                            Icon(
                                imageVector = if (isPositive) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = if (isPositive) EmeraldBright else Color(0xFFFBBF24),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${Formatters.formatMoneyCompact(summary.netChange, currency)} (${Formatters.formatPercent(summary.netChangePct, includeSign = true)}) vs cost",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onClickMonitor)
                            .testTag("hero_progress_ring")
                    ) {
                        val totalToday = summary.dueTodayCount + summary.checkedTodayCount
                        ProgressRing(
                            progress = summary.dailyProgress,
                            ringColor = EmeraldBright,
                            trackColor = Color.White.copy(alpha = 0.16f),
                            size = 76.dp,
                            centerTitle = if (totalToday > 0) "${summary.checkedTodayCount}/$totalToday" else "0/0",
                            centerSubtitle = "checked"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroMetricPill(
                        label = "Purchase basis",
                        value = Formatters.formatMoneyCompact(summary.totalPurchaseCost, currency),
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricPill(
                        label = "Items tracked",
                        value = "${summary.activeCount} active",
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricPill(
                        label = "Check streak",
                        value = "${summary.streakDays} day${if (summary.streakDays == 1) "" else "s"}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.10f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            MonoValueText(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
    }
}

@Composable
private fun AlertStatChip(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(accent.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column {
                MonoValueText(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DashboardAssetRow(
    asset: Asset,
    currency: CurrencyOption,
    isDue: Boolean,
    onClick: () -> Unit,
    onQuickCheckOk: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("dashboard_asset_card_${asset.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AssetAvatar(category = asset.categoryEnum, photoUri = asset.localPhotoUri, size = 48.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = asset.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PillTag(text = asset.conditionEnum.label, color = conditionColor(asset.conditionEnum))
                    Text(
                        text = asset.location.ifBlank { asset.categoryEnum.label },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                MonoValueText(
                    text = Formatters.formatMoneyCompact(asset.currentValue, currency),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (isDue) "Check due" else "Checked ${Formatters.formatRelativeDateKey(asset.lastCheckedDateKey)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDue) AmberWarning else EmeraldVibrant
                )
            }
            if (isDue) {
                FilledTonalIconButton(
                    onClick = onQuickCheckOk,
                    modifier = Modifier.testTag("quick_check_ok_${asset.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.action_check_ok),
                        tint = EmeraldVibrant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
