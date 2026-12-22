package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CurrencyOption(val code: String, val symbol: String, val label: String) {
    USD("USD", "$", "US Dollar ($)"),
    EUR("EUR", "€", "Euro (€)"),
    GBP("GBP", "£", "British Pound (£)"),
    NGN("NGN", "₦", "Nigerian Naira (₦)"),
    CAD("CAD", "C$", "Canadian Dollar (C$)"),
    AUD("AUD", "A$", "Australian Dollar (A$)"),
    JPY("JPY", "¥", "Japanese Yen (¥)");

    companion object {
        fun fromCode(raw: String?): CurrencyOption =
            entries.firstOrNull { it.code == raw } ?: USD
    }
}

enum class AssetCategory(
    val label: String,
    val defaultDepreciationPct: Double
) {
    GADGET("Gadgets", 22.0),
    HOME_GOOD("Home Goods", 12.0),
    WORK_TOOL("Work Tools", 14.0),
    VEHICLE_GEAR("Vehicle & Gear", 16.0),
    COLLECTIBLE("Collectibles", 0.0),
    ACCESSORY("Accessories", 20.0),
    OTHER("Other", 10.0);

    companion object {
        fun fromRaw(raw: String?): AssetCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class AssetCondition(val label: String, val valueMultiplier: Double) {
    MINT("Mint", 1.0),
    GOOD("Good", 0.90),
    FAIR("Fair", 0.72),
    POOR("Poor", 0.50),
    DAMAGED("Damaged", 0.30);

    companion object {
        fun fromRaw(raw: String?): AssetCondition =
            entries.firstOrNull { it.name == raw } ?: GOOD
    }
}

enum class AssetStatus(val label: String) {
    ACTIVE("Active"),
    IN_REPAIR("In Repair"),
    LENT_OUT("Lent Out"),
    MISSING("Missing"),
    SOLD("Sold"),
    ARCHIVED("Archived");

    companion object {
        fun fromRaw(raw: String?): AssetStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class CheckFrequency(val label: String, val intervalDays: Long) {
    DAILY("Daily", 1L),
    WEEKLY("Weekly", 7L),
    MONTHLY("Monthly", 30L);

    companion object {
        fun fromRaw(raw: String?): CheckFrequency =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class CheckOutcome(val label: String) {
    OK("OK"),
    ISSUE("Issue"),
    MISSING("Missing");

    companion object {
        fun fromRaw(raw: String?): CheckOutcome =
            entries.firstOrNull { it.name == raw } ?: OK
    }
}

enum class ValuationSource(val label: String) {
    INITIAL("Initial"),
    MANUAL("Manual"),
    DEPRECIATION("Depreciation");

    companion object {
        fun fromRaw(raw: String?): ValuationSource =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

enum class AssetSortOption(val label: String) {
    HIGHEST_VALUE("Highest value"),
    MOST_RECENT("Recently added"),
    WARRANTY_SOONEST("Warranty soonest"),
    BIGGEST_DROP("Biggest value drop"),
    NAME_ASC("Name A–Z")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val currencyCode: String = CurrencyOption.USD.code,
    val dailyGoalPercent: Long = 100L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val currency: CurrencyOption
        get() = CurrencyOption.fromCode(currencyCode)
}

@Keep
@IgnoreExtraProperties
data class Asset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val brand: String = "",
    val model: String = "",
    val serialNumber: String = "",
    val category: String = AssetCategory.GADGET.name,
    val location: String = "",
    val purchasePrice: Double = 0.0,
    val currentValue: Double = 0.0,
    val annualDepreciationPct: Double = 15.0,
    val purchaseDateMillis: Long = 0L,
    val warrantyExpiryMillis: Long? = null,
    val condition: String = AssetCondition.GOOD.name,
    val status: String = AssetStatus.ACTIVE.name,
    val checkFrequency: String = CheckFrequency.DAILY.name,
    val lastCheckedDateKey: String = "",
    val lastCheckStatus: String? = null,
    val lastCheckedAt: Timestamp? = null,
    val notes: String = "",
    val localPhotoUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: AssetCategory get() = AssetCategory.fromRaw(category)
    val conditionEnum: AssetCondition get() = AssetCondition.fromRaw(condition)
    val statusEnum: AssetStatus get() = AssetStatus.fromRaw(status)
    val frequencyEnum: CheckFrequency get() = CheckFrequency.fromRaw(checkFrequency)
    val lastOutcomeEnum: CheckOutcome? get() = lastCheckStatus?.let { CheckOutcome.fromRaw(it) }
    val valueDelta: Double get() = currentValue - purchasePrice
    val retentionPct: Double
        get() = if (purchasePrice > 0.0) (currentValue / purchasePrice) * 100.0 else 100.0
    val countsTowardPortfolio: Boolean
        get() = statusEnum != AssetStatus.SOLD && statusEnum != AssetStatus.ARCHIVED
    val subtitle: String
        get() = listOf(brand, model).filter { it.isNotBlank() }.joinToString(" ")
}

@Keep
@IgnoreExtraProperties
data class CheckInLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val assetId: String = "",
    val assetName: String = "",
    val dateKey: String = "",
    val outcome: String = CheckOutcome.OK.name,
    val condition: String = AssetCondition.GOOD.name,
    val location: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val outcomeEnum: CheckOutcome get() = CheckOutcome.fromRaw(outcome)
    val conditionEnum: AssetCondition get() = AssetCondition.fromRaw(condition)
}

@Keep
@IgnoreExtraProperties
data class ValuationEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val assetId: String = "",
    val assetName: String = "",
    val value: Double = 0.0,
    val previousValue: Double = 0.0,
    val source: String = ValuationSource.MANUAL.name,
    val recordedDateKey: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val sourceEnum: ValuationSource get() = ValuationSource.fromRaw(source)
    val delta: Double get() = value - previousValue
}

data class PortfolioSummary(
    val totalCurrentValue: Double = 0.0,
    val totalPurchaseCost: Double = 0.0,
    val activeCount: Int = 0,
    val totalCount: Int = 0,
    val checkedTodayCount: Int = 0,
    val dueTodayCount: Int = 0,
    val expiringWarrantyCount: Int = 0,
    val attentionCount: Int = 0,
    val streakDays: Int = 0,
    val categoryTotals: Map<AssetCategory, Double> = emptyMap()
) {
    val netChange: Double get() = totalCurrentValue - totalPurchaseCost
    val netChangePct: Double
        get() = if (totalPurchaseCost > 0.0) ((totalCurrentValue - totalPurchaseCost) / totalPurchaseCost) * 100.0 else 0.0
    val dailyProgress: Float
        get() = if (dueTodayCount + checkedTodayCount > 0) {
            (checkedTodayCount.toFloat() / (dueTodayCount + checkedTodayCount).toFloat()).coerceIn(0f, 1f)
        } else if (activeCount > 0) 1f else 0f
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
