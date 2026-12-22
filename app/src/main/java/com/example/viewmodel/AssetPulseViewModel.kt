package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Asset
import com.example.data.model.AssetCategory
import com.example.data.model.AssetCondition
import com.example.data.model.AssetSortOption
import com.example.data.model.AssetStatus
import com.example.data.model.CheckFrequency
import com.example.data.model.CheckInLog
import com.example.data.model.CheckOutcome
import com.example.data.model.CurrencyOption
import com.example.data.model.PortfolioSummary
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.ValuationEntry
import com.example.data.model.ValuationSource
import com.example.data.repository.AssetRepository
import com.example.data.util.Formatters
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AssetFilterState(
    val query: String = "",
    val selectedCategory: AssetCategory? = null,
    val selectedStatus: AssetStatus? = null,
    val sortOption: AssetSortOption = AssetSortOption.HIGHEST_VALUE
)

class AssetPulseViewModel(
    private val repository: AssetRepository,
    val currentUserId: String,
    userDisplayName: String
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _filterState = MutableStateFlow(AssetFilterState())
    val filterState: StateFlow<AssetFilterState> = _filterState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, userDisplayName)
        }
    }

    val profileState: StateFlow<UserProfile?> = repository.observeProfile(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val currency: StateFlow<CurrencyOption> = profileState
        .map { it?.currency ?: CurrencyOption.USD }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CurrencyOption.USD
        )

    val assetsState: StateFlow<UiState<List<Asset>>> = repository.observeAssets(currentUserId)
        .map<List<Asset>, UiState<List<Asset>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing assets", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load assets."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val checkInsState: StateFlow<UiState<List<CheckInLog>>> = repository.observeCheckIns(currentUserId)
        .map<List<CheckInLog>, UiState<List<CheckInLog>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing check-ins", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load check-in history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val valuationsState: StateFlow<UiState<List<ValuationEntry>>> = repository.observeValuations(currentUserId)
        .map<List<ValuationEntry>, UiState<List<ValuationEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing valuations", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load valuation history."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val portfolioSummary: StateFlow<PortfolioSummary> = combine(
        assetsState,
        checkInsState
    ) { assetsUi, checkInsUi ->
        val assets = (assetsUi as? UiState.Success)?.data ?: emptyList()
        val checkIns = (checkInsUi as? UiState.Success)?.data ?: emptyList()
        computeSummary(assets, checkIns)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = PortfolioSummary()
    )

    val filteredAssets: StateFlow<List<Asset>> = combine(
        assetsState,
        filterState
    ) { assetsUi, filter ->
        val assets = (assetsUi as? UiState.Success)?.data ?: emptyList()
        val q = filter.query.trim().lowercase()
        assets.filter { asset ->
            val matchesQuery = q.isEmpty() ||
                asset.name.lowercase().contains(q) ||
                asset.brand.lowercase().contains(q) ||
                asset.model.lowercase().contains(q) ||
                asset.serialNumber.lowercase().contains(q) ||
                asset.location.lowercase().contains(q) ||
                asset.categoryEnum.label.lowercase().contains(q)
            val matchesCat = filter.selectedCategory == null || asset.categoryEnum == filter.selectedCategory
            val matchesStatus = filter.selectedStatus == null || asset.statusEnum == filter.selectedStatus
            matchesQuery && matchesCat && matchesStatus
        }.let { list ->
            when (filter.sortOption) {
                AssetSortOption.HIGHEST_VALUE -> list.sortedByDescending { it.currentValue }
                AssetSortOption.MOST_RECENT -> list
                AssetSortOption.WARRANTY_SOONEST -> list.sortedBy { it.warrantyExpiryMillis ?: Long.MAX_VALUE }
                AssetSortOption.BIGGEST_DROP -> list.sortedBy { it.valueDelta }
                AssetSortOption.NAME_ASC -> list.sortedBy { it.name.lowercase() }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    fun updateSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(query = query)
    }

    fun selectCategoryFilter(category: AssetCategory?) {
        _filterState.value = _filterState.value.copy(selectedCategory = category)
    }

    fun selectStatusFilter(status: AssetStatus?) {
        _filterState.value = _filterState.value.copy(selectedStatus = status)
    }

    fun selectSortOption(option: AssetSortOption) {
        _filterState.value = _filterState.value.copy(sortOption = option)
    }

    fun clearFilters() {
        _filterState.value = AssetFilterState()
    }

    fun saveAsset(
        existing: Asset?,
        name: String,
        brand: String,
        model: String,
        serialNumber: String,
        category: AssetCategory,
        location: String,
        purchasePrice: Double,
        currentValue: Double,
        annualDepreciationPct: Double,
        purchaseDateMillis: Long,
        warrantyExpiryMillis: Long?,
        condition: AssetCondition,
        status: AssetStatus,
        checkFrequency: CheckFrequency,
        notes: String,
        localPhotoUri: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (existing == null) {
                repository.createAsset(
                    userId = currentUserId,
                    name = name,
                    brand = brand,
                    model = model,
                    serialNumber = serialNumber,
                    category = category,
                    location = location,
                    purchasePrice = purchasePrice,
                    currentValue = currentValue,
                    annualDepreciationPct = annualDepreciationPct,
                    purchaseDateMillis = purchaseDateMillis,
                    warrantyExpiryMillis = warrantyExpiryMillis,
                    condition = condition,
                    status = status,
                    checkFrequency = checkFrequency,
                    notes = notes,
                    localPhotoUri = localPhotoUri
                ).map { Unit }
            } else {
                repository.updateAsset(
                    userId = currentUserId,
                    asset = existing,
                    name = name,
                    brand = brand,
                    model = model,
                    serialNumber = serialNumber,
                    category = category,
                    location = location,
                    purchasePrice = purchasePrice,
                    currentValue = currentValue,
                    annualDepreciationPct = annualDepreciationPct,
                    purchaseDateMillis = purchaseDateMillis,
                    warrantyExpiryMillis = warrantyExpiryMillis,
                    condition = condition,
                    status = status,
                    checkFrequency = checkFrequency,
                    notes = notes,
                    localPhotoUri = localPhotoUri
                )
            }
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit(if (existing == null) "Added \"$name\" to your vault" else "Saved changes to \"$name\"")
                onComplete(true)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Couldn't save item. Please try again.")
                onComplete(false)
            }
        }
    }

    fun logCheckIn(
        asset: Asset,
        outcome: CheckOutcome,
        condition: AssetCondition = asset.conditionEnum,
        location: String = asset.location,
        note: String = ""
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.logCheckIn(
                userId = currentUserId,
                asset = asset,
                outcome = outcome,
                condition = condition,
                location = location,
                note = note
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Checked in ${asset.name}: ${outcome.label}")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to record check-in.")
            }
        }
    }

    fun recordValuation(
        asset: Asset,
        newValue: Double,
        annualDepreciationPct: Double,
        source: ValuationSource,
        note: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.recordValuation(
                userId = currentUserId,
                asset = asset,
                newValue = newValue,
                annualDepreciationPct = annualDepreciationPct,
                source = source,
                note = note
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Updated value for ${asset.name}")
                onComplete(true)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to update valuation.")
                onComplete(false)
            }
        }
    }

    fun deleteAsset(asset: Asset, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteAsset(currentUserId, asset.id)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Removed \"${asset.name}\"")
                onComplete(true)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Couldn't delete item.")
                onComplete(false)
            }
        }
    }

    fun updatePreferences(displayName: String, currency: CurrencyOption, dailyGoalPercent: Int) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateProfilePreferences(currentUserId, displayName, currency, dailyGoalPercent)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("Preferences updated")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Couldn't update preferences.")
            }
        }
    }

    fun deleteAllUserData(onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteAllUserData(currentUserId)
            _isBusy.value = false
            onResult(result)
        }
    }

    private fun computeSummary(assets: List<Asset>, checkIns: List<CheckInLog>): PortfolioSummary {
        val activePortfolio = assets.filter { it.countsTowardPortfolio }
        val todayKey = Formatters.todayDateKey()
        val now = System.currentTimeMillis()
        val checkedToday = activePortfolio.count { it.lastCheckedDateKey == todayKey }
        val dueToday = activePortfolio.count { Formatters.isDueForCheck(it, todayKey, now) }
        val expiring = activePortfolio.count { asset ->
            val days = Formatters.daysUntil(asset.warrantyExpiryMillis, now)
            days != null && days in 0..30
        }
        val attention = activePortfolio.count { asset ->
            asset.statusEnum == AssetStatus.IN_REPAIR ||
                asset.statusEnum == AssetStatus.MISSING ||
                asset.conditionEnum == AssetCondition.POOR ||
                asset.conditionEnum == AssetCondition.DAMAGED ||
                asset.lastOutcomeEnum == CheckOutcome.ISSUE ||
                asset.lastOutcomeEnum == CheckOutcome.MISSING
        }
        val categoryTotals = activePortfolio
            .groupBy { it.categoryEnum }
            .mapValues { (_, list) -> list.sumOf { it.currentValue } }
            .entries
            .sortedByDescending { it.value }
            .associate { it.key to it.value }

        return PortfolioSummary(
            totalCurrentValue = activePortfolio.sumOf { it.currentValue },
            totalPurchaseCost = activePortfolio.sumOf { it.purchasePrice },
            activeCount = activePortfolio.size,
            totalCount = assets.size,
            checkedTodayCount = checkedToday,
            dueTodayCount = dueToday,
            expiringWarrantyCount = expiring,
            attentionCount = attention,
            streakDays = Formatters.computeStreakDays(checkIns, now),
            categoryTotals = categoryTotals
        )
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "AssetPulseVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
