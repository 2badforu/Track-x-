package com.example.data.util

import com.example.data.model.Asset
import com.example.data.model.AssetCondition
import com.example.data.model.AssetStatus
import com.example.data.model.CheckFrequency
import com.example.data.model.CheckInLog
import com.example.data.model.CurrencyOption
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.pow
import kotlin.math.round

object Formatters {
    private const val DAY_MS = 86_400_000L

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(nowMillis))
    }

    fun formatMoney(amount: Double, currency: CurrencyOption, decimals: Int = 2): String {
        val fmt = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (currency == CurrencyOption.JPY) 0 else decimals
            maximumFractionDigits = if (currency == CurrencyOption.JPY) 0 else decimals
        }
        val sign = if (amount < 0) "-" else ""
        return "$sign${currency.symbol}${fmt.format(kotlin.math.abs(amount))}"
    }

    fun formatMoneyCompact(amount: Double, currency: CurrencyOption): String {
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            abs >= 1_000_000 -> "$sign${currency.symbol}${String.format(Locale.US, "%.1fM", abs / 1_000_000)}"
            abs >= 10_000 -> "$sign${currency.symbol}${String.format(Locale.US, "%.1fK", abs / 1_000)}"
            else -> formatMoney(amount, currency, if (abs % 1.0 == 0.0) 0 else 2)
        }
    }

    fun formatPercent(value: Double, includeSign: Boolean = false): String {
        val prefix = if (includeSign && value > 0) "+" else ""
        return "$prefix${String.format(Locale.US, "%.1f", value)}%"
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "Not set"
        return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        if (millis <= 0L) return "—"
        return SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis))
    }

    fun formatRelativeDateKey(dateKey: String): String {
        if (dateKey.isBlank()) return "Never"
        val today = todayDateKey()
        if (dateKey == today) return "Today"
        val yesterday = todayDateKey(System.currentTimeMillis() - DAY_MS)
        if (dateKey == yesterday) return "Yesterday"
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateKey)
            if (parsed != null) SimpleDateFormat("MMM d", Locale.getDefault()).format(parsed) else dateKey
        } catch (_: Exception) {
            dateKey
        }
    }

    fun daysUntil(targetMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Long? {
        if (targetMillis == null || targetMillis <= 0L) return null
        val diff = targetMillis - nowMillis
        return TimeUnit.MILLISECONDS.toDays(diff)
    }

    fun daysOwned(purchaseDateMillis: Long, nowMillis: Long = System.currentTimeMillis()): Long {
        if (purchaseDateMillis <= 0L) return 1L
        return maxOf(1L, TimeUnit.MILLISECONDS.toDays(nowMillis - purchaseDateMillis))
    }

    fun costPerDay(asset: Asset, nowMillis: Long = System.currentTimeMillis()): Double {
        val days = daysOwned(asset.purchaseDateMillis, nowMillis).toDouble()
        val netUsed = maxOf(0.0, asset.purchasePrice - asset.currentValue)
        return netUsed / days
    }

    fun estimateDepreciatedValue(
        purchasePrice: Double,
        annualDepreciationPct: Double,
        purchaseDateMillis: Long,
        condition: AssetCondition,
        nowMillis: Long = System.currentTimeMillis()
    ): Double {
        if (purchasePrice <= 0.0) return 0.0
        val years = maxOf(0.0, (nowMillis - purchaseDateMillis).toDouble() / (365.25 * DAY_MS))
        val annualRate = (annualDepreciationPct.coerceIn(0.0, 95.0)) / 100.0
        val depreciated = if (annualRate <= 0.0) {
            purchasePrice
        } else {
            purchasePrice * (1.0 - annualRate).pow(years)
        }
        val adjusted = depreciated * condition.valueMultiplier
        return round(adjusted.coerceAtLeast(0.0) * 100.0) / 100.0
    }

    fun isDueForCheck(asset: Asset, todayKey: String = todayDateKey(), nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (asset.statusEnum == AssetStatus.SOLD || asset.statusEnum == AssetStatus.ARCHIVED) return false
        if (asset.lastCheckedDateKey == todayKey) return false
        if (asset.lastCheckedDateKey.isBlank()) return true
        return when (asset.frequencyEnum) {
            CheckFrequency.DAILY -> true
            CheckFrequency.WEEKLY, CheckFrequency.MONTHLY -> {
                try {
                    val last = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(asset.lastCheckedDateKey)?.time ?: 0L
                    val elapsedDays = TimeUnit.MILLISECONDS.toDays(nowMillis - last)
                    elapsedDays >= asset.frequencyEnum.intervalDays
                } catch (_: Exception) {
                    true
                }
            }
        }
    }

    fun computeStreakDays(checkIns: List<CheckInLog>, nowMillis: Long = System.currentTimeMillis()): Int {
        if (checkIns.isEmpty()) return 0
        val dates = checkIns.map { it.dateKey }.filter { it.isNotBlank() }.toSet()
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        var streak = 0
        // If nothing logged today yet, check starting from yesterday so active streaks don't vanish mid-day
        if (!dates.contains(fmt.format(cal.time))) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (dates.contains(fmt.format(cal.time))) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    fun buildCsvExport(assets: List<Asset>, currency: CurrencyOption): String {
        fun esc(s: String): String {
            val clean = s.replace("\"", "\"\"")
            return if (clean.contains(',') || clean.contains('"') || clean.contains('\n')) "\"$clean\"" else clean
        }
        val header = "Name,Category,Brand,Model,Serial Number,Location,Status,Condition,Currency,Purchase Price,Current Value,Depreciation %/yr,Purchase Date,Warranty Expiry,Check Frequency,Last Checked,Last Outcome,Notes"
        val rows = assets.joinToString("\n") { a ->
            listOf(
                esc(a.name),
                esc(a.categoryEnum.label),
                esc(a.brand),
                esc(a.model),
                esc(a.serialNumber),
                esc(a.location),
                esc(a.statusEnum.label),
                esc(a.conditionEnum.label),
                currency.code,
                String.format(Locale.US, "%.2f", a.purchasePrice),
                String.format(Locale.US, "%.2f", a.currentValue),
                String.format(Locale.US, "%.1f", a.annualDepreciationPct),
                formatDate(a.purchaseDateMillis),
                a.warrantyExpiryMillis?.let { formatDate(it) } ?: "",
                a.frequencyEnum.label,
                a.lastCheckedDateKey,
                a.lastCheckStatus ?: "",
                esc(a.notes)
            ).joinToString(",")
        }
        return "$header\n$rows"
    }

    fun buildInsuranceShareText(asset: Asset, currency: CurrencyOption): String {
        val lines = mutableListOf(
            "Track x Record — ${asset.name}",
            "Category: ${asset.categoryEnum.label}",
            if (asset.subtitle.isNotBlank()) "Brand / Model: ${asset.subtitle}" else null,
            if (asset.serialNumber.isNotBlank()) "Serial #: ${asset.serialNumber}" else null,
            if (asset.location.isNotBlank()) "Location: ${asset.location}" else null,
            "Status: ${asset.statusEnum.label} • Condition: ${asset.conditionEnum.label}",
            "Purchase Price: ${formatMoney(asset.purchasePrice, currency)}",
            "Current Estimated Value: ${formatMoney(asset.currentValue, currency)}",
            "Purchased: ${formatDate(asset.purchaseDateMillis)}",
            asset.warrantyExpiryMillis?.let { "Warranty Expiry: ${formatDate(it)}" },
            if (asset.lastCheckedDateKey.isNotBlank()) "Last Monitored: ${formatRelativeDateKey(asset.lastCheckedDateKey)} (${asset.lastCheckStatus ?: "OK"})" else null,
            if (asset.notes.isNotBlank()) "Notes: ${asset.notes}" else null
        )
        return lines.filterNotNull().joinToString("\n")
    }
}
