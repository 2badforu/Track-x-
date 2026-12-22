package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Asset
import com.example.data.model.AssetCategory
import com.example.data.model.AssetCondition
import com.example.data.model.AssetStatus
import com.example.data.model.CheckFrequency
import com.example.data.model.CurrencyOption
import com.example.data.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAssetSheet(
    existing: Asset?,
    currency: CurrencyOption,
    isBusy: Boolean,
    onSave: (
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
        localPhotoUri: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var brand by remember(existing) { mutableStateOf(existing?.brand ?: "") }
    var model by remember(existing) { mutableStateOf(existing?.model ?: "") }
    var serial by remember(existing) { mutableStateOf(existing?.serialNumber ?: "") }
    var location by remember(existing) { mutableStateOf(existing?.location ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.categoryEnum ?: AssetCategory.GADGET) }
    var condition by remember(existing) { mutableStateOf(existing?.conditionEnum ?: AssetCondition.MINT) }
    var status by remember(existing) { mutableStateOf(existing?.statusEnum ?: AssetStatus.ACTIVE) }
    var frequency by remember(existing) { mutableStateOf(existing?.frequencyEnum ?: CheckFrequency.DAILY) }
    var purchasePrice by remember(existing) {
        mutableStateOf(existing?.purchasePrice?.takeIf { it > 0.0 }?.toString() ?: "")
    }
    var currentValue by remember(existing) {
        mutableStateOf(existing?.currentValue?.takeIf { it > 0.0 }?.toString() ?: "")
    }
    var depreciationPct by remember(existing) {
        mutableStateOf((existing?.annualDepreciationPct ?: category.defaultDepreciationPct).toString())
    }
    var purchaseDateMillis by remember(existing) {
        mutableStateOf(existing?.purchaseDateMillis?.takeIf { it > 0L } ?: System.currentTimeMillis())
    }
    var warrantyExpiryMillis by remember(existing) { mutableStateOf(existing?.warrantyExpiryMillis) }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var photoUri by remember(existing) { mutableStateOf(existing?.localPhotoUri ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showPurchasePicker by remember { mutableStateOf(false) }
    var showWarrantyPicker by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Non-persistable URI still works for the current session
            }
            photoUri = uri.toString()
        }
    }

    if (showPurchasePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = purchaseDateMillis)
        DatePickerDialog(
            onDismissRequest = { showPurchasePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { purchaseDateMillis = it }
                    showPurchasePicker = false
                }) { Text("Set date") }
            },
            dismissButton = {
                TextButton(onClick = { showPurchasePicker = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        ) { DatePicker(state = state) }
    }

    if (showWarrantyPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = warrantyExpiryMillis ?: (System.currentTimeMillis() + 365L * 86_400_000L)
        )
        DatePickerDialog(
            onDismissRequest = { showWarrantyPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    warrantyExpiryMillis = state.selectedDateMillis
                    showWarrantyPicker = false
                }) { Text("Set date") }
            },
            dismissButton = {
                Row {
                    if (warrantyExpiryMillis != null) {
                        TextButton(onClick = {
                            warrantyExpiryMillis = null
                            showWarrantyPicker = false
                        }) { Text("Clear") }
                    }
                    TextButton(onClick = { showWarrantyPicker = false }) { Text(stringResource(R.string.action_cancel)) }
                }
            }
        ) { DatePicker(state = state) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Add Good or Gadget" else "Edit Asset",
                    style = MaterialTheme.typography.headlineMedium
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_cancel))
                }
            }

            if (photoUri.isNotBlank()) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = stringResource(R.string.cd_asset_photo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(stringResource(R.string.action_change_photo)) }
                    TextButton(onClick = { photoUri = "" }) {
                        Text(stringResource(R.string.action_remove_photo))
                    }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_photo_button")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_pick_photo))
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 120) name = it; validationError = null },
                label = { Text("Item name *") },
                placeholder = { Text("e.g., MacBook Pro 14, Dyson V15") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("asset_name_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssetCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (existing == null) depreciationPct = cat.defaultDepreciationPct.toString()
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { if (it.length <= 80) brand = it },
                    label = { Text("Brand") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { if (it.length <= 80) model = it },
                    label = { Text("Model") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = location,
                    onValueChange = { if (it.length <= 100) location = it },
                    label = { Text("Location") },
                    placeholder = { Text("Desk, Closet...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = serial,
                    onValueChange = { if (it.length <= 100) serial = it },
                    label = { Text("Serial / SKU") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = purchasePrice,
                    onValueChange = { purchasePrice = it; validationError = null },
                    label = { Text("Paid (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("asset_purchase_price_input")
                )
                OutlinedTextField(
                    value = currentValue,
                    onValueChange = { currentValue = it; validationError = null },
                    label = { Text("Current (${currency.symbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("asset_current_value_input")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = depreciationPct,
                    onValueChange = { depreciationPct = it },
                    label = { Text("Depr. % / year") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val paid = purchasePrice.toDoubleOrNull() ?: 0.0
                        val dep = (depreciationPct.toDoubleOrNull() ?: category.defaultDepreciationPct).coerceIn(0.0, 95.0)
                        val est = Formatters.estimateDepreciatedValue(paid, dep, purchaseDateMillis, condition)
                        currentValue = est.toString()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("estimate_value_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Estimate")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = Formatters.formatDate(purchaseDateMillis),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Purchase date") },
                    trailingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showPurchasePicker = true }
                )
                OutlinedTextField(
                    value = warrantyExpiryMillis?.let { Formatters.formatDate(it) } ?: "Optional",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Warranty ends") },
                    trailingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showWarrantyPicker = true }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { showPurchasePicker = true }) { Text("Change purchase date") }
                TextButton(onClick = { showWarrantyPicker = true }) { Text("Set warranty date") }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Condition", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Monitoring frequency", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CheckFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(freq.label) }
                        )
                    }
                }
            }

            if (existing != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Lifecycle status", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssetStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 1000) notes = it },
                label = { Text("Notes / maintenance details") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            validationError?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    val trimmed = name.trim()
                    val paidVal = if (purchasePrice.isBlank()) 0.0 else purchasePrice.toDoubleOrNull()
                    val currVal = if (currentValue.isBlank()) paidVal else currentValue.toDoubleOrNull()
                    val depVal = (depreciationPct.toDoubleOrNull() ?: category.defaultDepreciationPct).coerceIn(0.0, 95.0)
                    when {
                        trimmed.isEmpty() -> validationError = "Please enter an item name."
                        paidVal == null || paidVal < 0.0 -> validationError = "Enter a valid non-negative purchase price."
                        currVal == null || currVal < 0.0 -> validationError = "Enter a valid non-negative current value."
                        else -> onSave(
                            trimmed,
                            brand,
                            model,
                            serial,
                            category,
                            location,
                            paidVal,
                            currVal,
                            depVal,
                            purchaseDateMillis,
                            warrantyExpiryMillis,
                            condition,
                            status,
                            frequency,
                            notes,
                            photoUri
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_asset_button")
            ) {
                Text(if (isBusy) "Saving..." else if (existing == null) "Save to Vault" else "Save Changes")
            }
        }
    }
}
