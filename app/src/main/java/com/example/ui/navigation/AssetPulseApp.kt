package com.example.ui.navigation

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Asset
import com.example.data.model.CheckOutcome
import com.example.data.model.UiState
import com.example.data.util.Formatters
import com.example.ui.auth.deleteCurrentAccount
import com.example.ui.auth.signOut
import kotlinx.coroutines.launch
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProfileSheet
import com.example.ui.screens.AddEditAssetSheet
import com.example.ui.screens.AssetDetailScreen
import com.example.ui.screens.CheckInDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.MonitorScreen
import com.example.ui.screens.RevalueDialog
import com.example.ui.screens.ValuationScreen
import com.example.viewmodel.AssetPulseViewModel
import com.google.firebase.auth.FirebaseUser

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Pulse", Icons.Rounded.Home, Icons.Outlined.Home),
    VAULT("Vault", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    MONITOR("Monitor", Icons.Rounded.FactCheck, Icons.Outlined.FactCheck),
    VALUE("Value", Icons.Rounded.ShowChart, Icons.Outlined.ShowChart)
}

@Composable
fun AssetPulseApp(
    user: FirebaseUser,
    viewModel: AssetPulseViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val assetsUi by viewModel.assetsState.collectAsStateWithLifecycle()
    val checkInsUi by viewModel.checkInsState.collectAsStateWithLifecycle()
    val valuationsUi by viewModel.valuationsState.collectAsStateWithLifecycle()
    val summary by viewModel.portfolioSummary.collectAsStateWithLifecycle()
    val filteredAssets by viewModel.filteredAssets.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var selectedAssetId by remember { mutableStateOf<String?>(null) }
    var editingAsset by remember { mutableStateOf<Asset?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var checkInDialogTarget by remember { mutableStateOf<Pair<Asset, CheckOutcome>?>(null) }
    var revalueDialogTarget by remember { mutableStateOf<Asset?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val allAssets = (assetsUi as? UiState.Success)?.data ?: emptyList()
    val allCheckIns = (checkInsUi as? UiState.Success)?.data ?: emptyList()
    val allValuations = (valuationsUi as? UiState.Success)?.data ?: emptyList()
    val selectedAsset = remember(allAssets, selectedAssetId) {
        selectedAssetId?.let { id -> allAssets.firstOrNull { it.id == id } }
    }

    fun exportCsv() {
        if (allAssets.isEmpty()) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "No assets in Track x yet.")
            }
            context.startActivity(Intent.createChooser(intent, "Share Inventory"))
            return
        }
        val csv = Formatters.buildCsvExport(allAssets, currency)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "Track x Inventory Export")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, "Export Track x CSV"))
    }

    fun shareAssetRecord(asset: Asset) {
        val text = Formatters.buildInsuranceShareText(asset, currency)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Track x — ${asset.name}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Asset Record"))
    }

    if (showEditorSheet) {
        AddEditAssetSheet(
            existing = editingAsset,
            currency = currency,
            isBusy = isBusy,
            onSave = { name, brand, model, serial, cat, loc, paid, curr, depr, pDate, wDate, cond, st, freq, notes, photo ->
                viewModel.saveAsset(
                    existing = editingAsset,
                    name = name,
                    brand = brand,
                    model = model,
                    serialNumber = serial,
                    category = cat,
                    location = loc,
                    purchasePrice = paid,
                    currentValue = curr,
                    annualDepreciationPct = depr,
                    purchaseDateMillis = pDate,
                    warrantyExpiryMillis = wDate,
                    condition = cond,
                    status = st,
                    checkFrequency = freq,
                    notes = notes,
                    localPhotoUri = photo
                ) { ok ->
                    if (ok) {
                        showEditorSheet = false
                        editingAsset = null
                    }
                }
            },
            onDismiss = {
                showEditorSheet = false
                editingAsset = null
            }
        )
    }

    if (showProfileSheet) {
        ProfileSheet(
            user = user,
            profile = profile,
            onSavePreferences = viewModel::updatePreferences,
            onExportCsv = ::exportCsv,
            onSignOut = {
                signOut(credentialManager = credentialManager, scope = scope)
            },
            onDeleteAccount = {
                viewModel.deleteAllUserData { result ->
                    result.onSuccess {
                        deleteCurrentAccount(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSuccess = {},
                            onError = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }.onFailure { err ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                err.localizedMessage ?: "Couldn't delete your data. Please try again."
                            )
                        }
                    }
                }
            },
            onDismiss = { showProfileSheet = false }
        )
    }

    checkInDialogTarget?.let { (asset, initialOutcome) ->
        CheckInDialog(
            asset = asset,
            initialOutcome = initialOutcome,
            onConfirm = { outcome, cond, loc, note ->
                viewModel.logCheckIn(asset, outcome, cond, loc, note)
                checkInDialogTarget = null
            },
            onDismiss = { checkInDialogTarget = null }
        )
    }

    revalueDialogTarget?.let { asset ->
        RevalueDialog(
            asset = asset,
            currency = currency,
            onConfirm = { newVal, depr, source, note ->
                viewModel.recordValuation(asset, newVal, depr, source, note) { ok ->
                    if (ok) revalueDialogTarget = null
                }
            },
            onDismiss = { revalueDialogTarget = null }
        )
    }

    if (selectedAsset != null) {
        AssetDetailScreen(
            asset = selectedAsset,
            checkIns = allCheckIns,
            valuations = allValuations,
            currency = currency,
            onBack = { selectedAssetId = null },
            onEdit = {
                editingAsset = selectedAsset
                showEditorSheet = true
            },
            onLogCheckIn = {
                checkInDialogTarget = selectedAsset to CheckOutcome.OK
            },
            onRevalue = { revalueDialogTarget = selectedAsset },
            onShare = { shareAssetRecord(selectedAsset) },
            onDelete = {
                viewModel.deleteAsset(selectedAsset) { ok ->
                    if (ok) selectedAssetId = null
                }
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (currentTab == AppTab.HOME || currentTab == AppTab.VAULT) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingAsset = null
                            showEditorSheet = true
                        },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text(stringResource(R.string.action_add_asset)) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .then(
                                if (!useRail) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            )
                            .testTag("fab_add_asset")
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == AppTab.MONITOR && summary.dueTodayCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge { Text("${summary.dueTodayCount}") }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        header = {
                            FloatingActionButton(
                                onClick = {
                                    editingAsset = null
                                    showEditorSheet = true
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_asset))
                            }
                        }
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == AppTab.MONITOR && summary.dueTodayCount > 0) {
                                        BadgedBox(badge = { Badge { Text("${summary.dueTodayCount}") } }) {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Top App Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_icon_foreground),
                                contentDescription = stringResource(R.string.cd_app_logo),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = when (currentTab) {
                                    AppTab.HOME -> stringResource(R.string.app_name)
                                    AppTab.VAULT -> "Vault"
                                    AppTab.MONITOR -> "Monitor"
                                    AppTab.VALUE -> "Value"
                                },
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(
                            onClick = { showProfileSheet = true },
                            modifier = Modifier.testTag("profile_settings_button")
                        ) {
                            val photo = user.photoUrl?.toString()
                            if (!photo.isNullOrBlank()) {
                                AsyncImage(
                                    model = photo,
                                    contentDescription = stringResource(R.string.cd_profile_settings),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val initial = (profile?.displayName?.ifBlank { null } ?: user.displayName ?: "A")
                                        .firstOrNull()?.uppercase() ?: "A"
                                    Text(
                                        text = initial,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Active Body Content
                    when (val state = assetsUi) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = "Syncing your vault...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyStateCard(
                                    title = "Sync issue",
                                    description = state.message,
                                    action = {
                                        Button(
                                            onClick = { showProfileSheet = true },
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text("Account settings")
                                        }
                                    }
                                )
                            }
                        }

                        is UiState.Success -> {
                            when (currentTab) {
                                AppTab.HOME -> DashboardScreen(
                                    assets = allAssets,
                                    summary = summary,
                                    currency = currency,
                                    onAddAsset = {
                                        editingAsset = null
                                        showEditorSheet = true
                                    },
                                    onOpenMonitor = { currentTab = AppTab.MONITOR },
                                    onOpenVault = { currentTab = AppTab.VAULT },
                                    onOpenValuation = { currentTab = AppTab.VALUE },
                                    onOpenAsset = { selectedAssetId = it.id },
                                    onQuickCheckOk = { asset ->
                                        viewModel.logCheckIn(asset, CheckOutcome.OK)
                                    }
                                )

                                AppTab.VAULT -> InventoryScreen(
                                    allAssetsCount = allAssets.size,
                                    assets = filteredAssets,
                                    filterState = filterState,
                                    currency = currency,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onSelectCategory = viewModel::selectCategoryFilter,
                                    onSelectStatus = viewModel::selectStatusFilter,
                                    onSelectSort = viewModel::selectSortOption,
                                    onClearFilters = viewModel::clearFilters,
                                    onAddAsset = {
                                        editingAsset = null
                                        showEditorSheet = true
                                    },
                                    onOpenAsset = { selectedAssetId = it.id },
                                    onQuickCheckOk = { asset ->
                                        viewModel.logCheckIn(asset, CheckOutcome.OK)
                                    }
                                )

                                AppTab.MONITOR -> MonitorScreen(
                                    assets = allAssets,
                                    checkIns = allCheckIns,
                                    summary = summary,
                                    onCheckInWithDialog = { asset, outcome ->
                                        checkInDialogTarget = asset to outcome
                                    },
                                    onQuickCheckOk = { asset ->
                                        viewModel.logCheckIn(asset, CheckOutcome.OK)
                                    },
                                    onOpenAsset = { selectedAssetId = it.id }
                                )

                                AppTab.VALUE -> ValuationScreen(
                                    assets = allAssets,
                                    valuations = allValuations,
                                    summary = summary,
                                    currency = currency,
                                    onRevalueAsset = { revalueDialogTarget = it },
                                    onOpenAsset = { selectedAssetId = it.id },
                                    onExportCsv = ::exportCsv
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
