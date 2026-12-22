package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Asset
import com.example.data.model.AssetCategory
import com.example.data.model.AssetSortOption
import com.example.data.model.AssetStatus
import com.example.data.model.CurrencyOption
import com.example.data.util.Formatters
import com.example.ui.components.AssetAvatar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoValueText
import com.example.ui.components.PillTag
import com.example.ui.components.conditionColor
import com.example.ui.components.statusColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldVibrant
import com.example.viewmodel.AssetFilterState

@Composable
fun InventoryScreen(
    allAssetsCount: Int,
    assets: List<Asset>,
    filterState: AssetFilterState,
    currency: CurrencyOption,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (AssetCategory?) -> Unit,
    onSelectStatus: (AssetStatus?) -> Unit,
    onSelectSort: (AssetSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onAddAsset: () -> Unit,
    onOpenAsset: (Asset) -> Unit,
    onQuickCheckOk: (Asset) -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = filterState.query,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Search name, serial, location...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (filterState.query.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vault_search_input")
                    )

                    Box {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            IconButton(
                                onClick = { sortMenuExpanded = true },
                                modifier = Modifier.testTag("vault_sort_button")
                            ) {
                                Icon(Icons.Rounded.Sort, contentDescription = "Sort assets")
                            }
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            AssetSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (option == filterState.sortOption) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        onSelectSort(option)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterState.selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All") }
                    )
                    AssetCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = filterState.selectedCategory == cat,
                            onClick = {
                                onSelectCategory(if (filterState.selectedCategory == cat) null else cat)
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${assets.size} item${if (assets.size == 1) "" else "s"} • ${filterState.sortOption.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    AssetStatus.entries.forEach { st ->
                        FilterChip(
                            selected = filterState.selectedStatus == st,
                            onClick = {
                                onSelectStatus(if (filterState.selectedStatus == st) null else st)
                            },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            if (allAssetsCount == 0) {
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
                                    .testTag("empty_vault_add_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_add_asset))
                            }
                        }
                    )
                }
            } else if (assets.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = stringResource(R.string.empty_search_title),
                        description = stringResource(R.string.empty_search_desc),
                        action = {
                            OutlinedButton(
                                onClick = onClearFilters,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Clear filters")
                            }
                        }
                    )
                }
            } else {
                items(assets, key = { it.id }) { asset ->
                    VaultAssetCard(
                        asset = asset,
                        currency = currency,
                        onClick = { onOpenAsset(asset) },
                        onQuickCheckOk = { onQuickCheckOk(asset) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultAssetCard(
    asset: Asset,
    currency: CurrencyOption,
    onClick: () -> Unit,
    onQuickCheckOk: () -> Unit
) {
    val isDue = Formatters.isDueForCheck(asset)
    val warrantyDays = Formatters.daysUntil(asset.warrantyExpiryMillis)
    val retention = asset.retentionPct

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("vault_asset_card_${asset.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AssetAvatar(
                    category = asset.categoryEnum,
                    photoUri = asset.localPhotoUri,
                    size = 54.dp
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = asset.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (asset.subtitle.isNotBlank()) {
                        Text(
                            text = asset.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = asset.location.ifBlank { asset.categoryEnum.label },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    MonoValueText(
                        text = Formatters.formatMoneyCompact(asset.currentValue, currency),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${Formatters.formatPercent(retention)} kept",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (retention >= 75) EmeraldVibrant else AmberWarning
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillTag(text = asset.conditionEnum.label, color = conditionColor(asset.conditionEnum))
                    if (asset.statusEnum != AssetStatus.ACTIVE) {
                        PillTag(text = asset.statusEnum.label, color = statusColor(asset.statusEnum))
                    }
                    if (warrantyDays != null && warrantyDays in 0..30) {
                        PillTag(text = "Warranty ${warrantyDays}d", color = AmberWarning)
                    }
                }
                if (asset.countsTowardPortfolio) {
                    if (isDue) {
                        Surface(
                            onClick = onQuickCheckOk,
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldVibrant.copy(alpha = 0.14f),
                            modifier = Modifier
                                .testTag("vault_check_ok_${asset.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldVibrant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Check OK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldVibrant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "✓ ${Formatters.formatRelativeDateKey(asset.lastCheckedDateKey)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldVibrant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
