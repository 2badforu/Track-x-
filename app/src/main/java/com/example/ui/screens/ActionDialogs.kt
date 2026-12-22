package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Asset
import com.example.data.model.AssetCondition
import com.example.data.model.CheckOutcome
import com.example.data.model.CurrencyOption
import com.example.data.model.ValuationSource
import com.example.data.util.Formatters

@Composable
fun CheckInDialog(
    asset: Asset,
    initialOutcome: CheckOutcome,
    onConfirm: (outcome: CheckOutcome, condition: AssetCondition, location: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var outcome by remember(asset, initialOutcome) { mutableStateOf(initialOutcome) }
    var condition by remember(asset) { mutableStateOf(asset.conditionEnum) }
    var location by remember(asset) { mutableStateOf(asset.location) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Check in: ${asset.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Outcome", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CheckOutcome.entries.forEach { item ->
                            FilterChip(
                                selected = outcome == item,
                                onClick = { outcome = item },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Observed condition", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssetCondition.entries.forEach { cond ->
                            FilterChip(
                                selected = condition == cond,
                                onClick = { condition = cond },
                                label = { Text(cond.label) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { if (it.length <= 100) location = it },
                    label = { Text("Confirmed location") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 500) note = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("Battery health, screen, charger...") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(outcome, condition, location, note) },
                modifier = Modifier.testTag("confirm_check_in_button")
            ) {
                Text("Log Check-In")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun RevalueDialog(
    asset: Asset,
    currency: CurrencyOption,
    onConfirm: (newValue: Double, annualDepreciationPct: Double, source: ValuationSource, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var valueText by remember(asset) { mutableStateOf(asset.currentValue.toString()) }
    var depText by remember(asset) { mutableStateOf(asset.annualDepreciationPct.toString()) }
    var note by remember { mutableStateOf("") }
    var source by remember { mutableStateOf(ValuationSource.MANUAL) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Update value") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${asset.name} • Paid ${Formatters.formatMoney(asset.purchasePrice, currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = it
                        source = ValuationSource.MANUAL
                        error = null
                    },
                    label = { Text("Estimated value (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("revalue_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = depText,
                        onValueChange = { depText = it },
                        label = { Text("Depr. %/yr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val dep = (depText.toDoubleOrNull() ?: asset.annualDepreciationPct).coerceIn(0.0, 95.0)
                            val est = Formatters.estimateDepreciatedValue(
                                asset.purchasePrice,
                                dep,
                                asset.purchaseDateMillis,
                                asset.conditionEnum
                            )
                            valueText = est.toString()
                            source = ValuationSource.DEPRECIATION
                            error = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("revalue_estimate_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Calc")
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 300) note = it },
                    label = { Text("Valuation note (optional)") },
                    placeholder = { Text("Resale listing check, wear...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v = valueText.toDoubleOrNull()
                    val d = (depText.toDoubleOrNull() ?: asset.annualDepreciationPct).coerceIn(0.0, 95.0)
                    if (v == null || v < 0.0) {
                        error = "Enter a valid non-negative value."
                    } else {
                        onConfirm(v, d, source, note)
                    }
                },
                modifier = Modifier.testTag("confirm_revalue_button")
            ) {
                Text("Save Value")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
