package com.gardemanger.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gardemanger.app.catalog.CatalogProduct
import com.gardemanger.app.catalog.FoodCategory
import com.gardemanger.app.catalog.GroceryCatalog
import com.gardemanger.app.catalog.StorageLocation
import com.gardemanger.app.catalog.foodUnits
import com.gardemanger.app.catalog.inferFoodCategory
import com.gardemanger.app.catalog.normalizeProductName
import com.gardemanger.app.catalog.unitLabel
import com.gardemanger.app.ui.theme.SageGreen
import com.gardemanger.app.ui.theme.Cream
import com.gardemanger.app.ui.theme.SoftCream
import com.gardemanger.app.ui.theme.Ink
import com.gardemanger.app.ui.theme.MutedGreen
import com.gardemanger.app.ui.theme.PaleSage
import com.gardemanger.app.ui.theme.Clay
import com.gardemanger.app.data.FoodItem
import com.gardemanger.app.quantityForSave
import com.gardemanger.app.quickExpiryDate
import java.time.LocalDate

internal data class FoodDraft(
    val name: String,
    val quantity: String,
    val unit: String,
    val category: String,
    val location: String,
    val expiryDate: String?,
    val catalogProductId: String?,
)

@Composable
internal fun AddFoodScreen(
    initial: FoodItem?,
    copy: Copy,
    onDismiss: () -> Unit,
    onSave: (FoodDraft) -> Unit,
) {
    val initialProduct = GroceryCatalog.find(initial?.catalogProductId, initial?.name.orEmpty())
    var picking by remember(initial?.id) { mutableStateOf(initial == null) }
    var query by remember { mutableStateOf("") }
    var product by remember(initial?.id) { mutableStateOf(initialProduct) }
    var custom by remember(initial?.id) { mutableStateOf(initial != null && initialProduct == null) }
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var quantity by remember(initial?.id) { mutableStateOf(initial?.quantity ?: "1") }
    var unit by remember(initial?.id) { mutableStateOf(initial?.unit ?: "piece") }
    var category by remember(initial?.id) { mutableStateOf(initial?.category ?: FoodCategory.OTHER) }
    var location by remember(initial?.id) { mutableStateOf(initial?.location ?: StorageLocation.FRIDGE) }
    var expiry by remember(initial?.id) { mutableStateOf(initial?.expiryDate.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    val french = copy.french

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        if (!picking && initial == null) picking = true else onDismiss()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = copy.cancel, tint = Ink)
                    }
                    Text(
                        if (initial == null) copy.addFood else copy.editFood,
                        color = Ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    )
                }
                if (picking) {
                    CatalogPicker(
                        query = query,
                        onQuery = { query = it },
                        copy = copy,
                        onCustom = {
                            product = null
                            custom = true
                            name = query.trim()
                            category = inferFoodCategory(name)
                            unit = "piece"
                            location = StorageLocation.FRIDGE
                            picking = false
                        },
                        onPick = { picked ->
                            product = picked
                            custom = false
                            name = GroceryCatalog.displayName(picked, french)
                            quantity = "1"
                            unit = picked.defaultUnit
                            category = picked.category
                            location = picked.defaultLocation
                            picking = false
                            error = null
                        },
                    )
                } else {
                    FoodForm(
                        copy = copy,
                        product = product,
                        custom = custom,
                        name = name,
                        onName = {
                            name = it
                            if (custom) category = inferFoodCategory(it, category)
                            error = null
                        },
                        quantity = quantity,
                        onQuantity = { quantity = it; error = null },
                        unit = unit,
                        onUnit = { unit = it },
                        category = category,
                        onCategory = { category = it },
                        location = location,
                        onLocation = { location = it },
                        expiry = expiry,
                        onExpiry = { expiry = it; error = null },
                        error = error,
                        onSave = {
                            val savedQuantity = quantityForSave(quantity)
                            val cleanExpiry = expiry.trim().ifBlank { null }
                            when {
                                custom && name.trim().isBlank() -> error = copy.nameRequired
                                savedQuantity == null -> error = copy.badQuantity
                                cleanExpiry != null && runCatching { LocalDate.parse(cleanExpiry) }.isFailure -> error = copy.badDate
                                else -> onSave(
                                    FoodDraft(
                                        name = if (product != null) GroceryCatalog.displayName(product!!, french) else name.trim(),
                                        quantity = savedQuantity!!,
                                        unit = unit,
                                        category = product?.category ?: category,
                                        location = location,
                                        expiryDate = cleanExpiry,
                                        catalogProductId = product?.id,
                                    )
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogPicker(
    query: String,
    onQuery: (String) -> Unit,
    copy: Copy,
    onCustom: () -> Unit,
    onPick: (CatalogProduct) -> Unit,
) {
    val french = copy.french
    val normalized = normalizeProductName(query)
    val visible = GroceryCatalog.products.filter { product ->
        normalized.isEmpty() ||
            normalizeProductName(product.nameEn).contains(normalized) ||
            normalizeProductName(product.nameFr).contains(normalized) ||
            product.aliases.any { normalizeProductName(it).contains(normalized) } ||
            normalizeProductName(FoodCategory.label(product.category, french)).contains(normalized)
    }
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        label = { Text(copy.searchCatalog) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    TextButton(onClick = onCustom) { Text(copy.customItem, color = SageGreen, fontWeight = FontWeight.SemiBold) }
    Text(copy.customHint, color = MutedGreen, fontSize = 12.sp)
    Spacer(Modifier.height(8.dp))
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FoodCategory.catalog.forEach { category ->
            val inCategory = visible.filter { it.category == category }
            if (inCategory.isNotEmpty()) {
                item(key = "header-$category") {
                    Text(FoodCategory.label(category, french), color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(top = 8.dp))
                }
                items(inCategory, key = { it.id }) { product ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SoftCream)
                            .clickable { onPick(product) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(PaleSage), contentAlignment = Alignment.Center) {
                            ProductGlyph(product, product.nameEn, product.category, Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(GroceryCatalog.displayName(product, french), color = Ink, fontWeight = FontWeight.SemiBold)
                            Text(
                                StorageLocation.label(product.defaultLocation, french) + " · " + unitLabel(product.defaultUnit, french),
                                color = MutedGreen,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun FoodForm(
    copy: Copy,
    product: CatalogProduct?,
    custom: Boolean,
    name: String,
    onName: (String) -> Unit,
    quantity: String,
    onQuantity: (String) -> Unit,
    unit: String,
    onUnit: (String) -> Unit,
    category: String,
    onCategory: (String) -> Unit,
    location: String,
    onLocation: (String) -> Unit,
    expiry: String,
    onExpiry: (String) -> Unit,
    error: String?,
    onSave: () -> Unit,
) {
    val french = copy.french
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            if (product != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(PaleSage), contentAlignment = Alignment.Center) {
                        ProductGlyph(product, product.nameEn, product.category, Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(GroceryCatalog.displayName(product, french), color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(FoodCategory.label(product.category, french), color = MutedGreen, fontSize = 13.sp)
                    }
                }
            } else {
                OutlinedTextField(
                    value = name,
                    onValueChange = onName,
                    label = { Text(copy.foodName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            OutlinedTextField(
                value = quantity,
                onValueChange = onQuantity,
                label = { Text(copy.quantity) },
                supportingText = { Text(copy.quantityHint) },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item { ChoiceRow(copy.unit, foodUnits, unit, { unitLabel(it, french) }, onUnit) }
        if (custom) {
            item { ChoiceRow(copy.category, FoodCategory.picker, category, { FoodCategory.label(it, french) }, onCategory) }
        }
        item { ChoiceRow(copy.keepIn, StorageLocation.all, location, { StorageLocation.label(it, french) }, onLocation) }
        item { BestBeforeField(expiry = expiry, onExpiry = onExpiry, copy = copy) }
        if (error != null) item { Text(error, color = Clay, fontSize = 13.sp) }
        item {
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                shape = RoundedCornerShape(14.dp),
            ) { Text(copy.saveFood) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun BestBeforeField(expiry: String, onExpiry: (String) -> Unit, copy: Copy) {
    var showPicker by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = expiry,
            onValueChange = onExpiry,
            label = { Text(copy.bestBefore) },
            supportingText = { Text(copy.bestBeforeHint) },
            placeholder = { Text(LocalDate.now().plusDays(7).toString()) },
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = copy.pickDate, tint = SageGreen)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        // Typing a date by hand is slow on a phone; the common cases are one tap.
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            TextButton(onClick = { onExpiry(quickExpiryDate(3)) }) { Text(copy.inThreeDays, color = SageGreen, fontSize = 13.sp) }
            TextButton(onClick = { onExpiry(quickExpiryDate(7)) }) { Text(copy.inOneWeek, color = SageGreen, fontSize = 13.sp) }
            TextButton(onClick = { onExpiry(quickExpiryDate(30)) }) { Text(copy.inOneMonth, color = SageGreen, fontSize = 13.sp) }
            if (expiry.isNotBlank()) {
                TextButton(onClick = { onExpiry("") }) { Text(copy.clearDate, color = MutedGreen, fontSize = 13.sp) }
            }
        }
    }
    if (showPicker) {
        val initialMillis = remember(expiry) {
            runCatching { LocalDate.parse(expiry.trim()) }
                .getOrNull()
                ?.toEpochDay()
                ?.let { it * 86_400_000L }
        }
        val state = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onExpiry(
                            java.time.Instant.ofEpochMilli(millis)
                                .atZone(java.time.ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
                        )
                    }
                    showPicker = false
                }) { Text(copy.ok, color = SageGreen, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(copy.cancel, color = MutedGreen) }
            },
        ) {
            androidx.compose.material3.DatePicker(state = state)
        }
    }
}

@Composable
private fun ChoiceRow(
    label: String,
    options: List<String>,
    selected: String,
    caption: (String) -> String,
    onSelect: (String) -> Unit,
) {
    Text(label, color = MutedGreen, fontSize = 12.sp)
    Column {
        options.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { option ->
                    TextButton(onClick = { onSelect(option) }, modifier = Modifier.weight(1f)) {
                        Text(
                            if (selected == option) "✓ ${caption(option)}" else caption(option),
                            color = if (selected == option) SageGreen else MutedGreen,
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
