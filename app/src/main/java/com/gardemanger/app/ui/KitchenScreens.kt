package com.gardemanger.app.ui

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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gardemanger.app.catalog.CatalogProduct
import com.gardemanger.app.catalog.GroceryCatalog
import com.gardemanger.app.catalog.FoodCategory
import com.gardemanger.app.catalog.StorageLocation
import com.gardemanger.app.data.FoodItem
import com.gardemanger.app.data.ShoppingItem
import com.gardemanger.app.expiryLabel
import com.gardemanger.app.isExpiringSoon
import com.gardemanger.app.isOutOfStock
import com.gardemanger.app.isUrgentExpiry
import com.gardemanger.app.ui.theme.SageGreen
import com.gardemanger.app.ui.theme.SoftCream
import com.gardemanger.app.ui.theme.Ink
import com.gardemanger.app.ui.theme.MutedGreen
import com.gardemanger.app.ui.theme.PaleSage
import com.gardemanger.app.ui.theme.SoftGold
import com.gardemanger.app.ui.theme.Clay
import com.gardemanger.app.ui.theme.OnAccent
import com.gardemanger.app.ui.theme.HeroEyebrow
import com.gardemanger.app.ui.theme.HeroBody
import com.gardemanger.app.localizedName
import com.gardemanger.app.matchesInventorySearch
import com.gardemanger.app.outOfStockItems
import com.gardemanger.app.catalog.unitLabel
import java.time.LocalDate



@Composable
internal fun HomeScreen(
    foodItems: List<FoodItem>,
    copy: Copy,
    onAdd: () -> Unit,
    onViewInventory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = LocalDate.now()
    val useSoon = foodItems.filter { isExpiringSoon(it, today) }
    val inKitchenCount = foodItems.count { !it.isConsumed }
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
    ) {
        item { Spacer(Modifier.height(4.dp)) }
        item {
            Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = SageGreen), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(22.dp)) {
                    Text(copy.yourKitchen, color = HeroEyebrow, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(copy.hero, color = OnAccent, fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text(copy.heroBody, color = HeroBody, fontSize = 14.sp, lineHeight = 20.sp)
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = SoftCream, contentColor = SageGreen), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(copy.addFood, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                SummaryCard(copy.inKitchen, copy.items(inKitchenCount), if (inKitchenCount == 0) copy.startFridge else copy.across, PaleSage, Modifier.weight(1f))
                SummaryCard(copy.useSoon, copy.items(useSoon.size), if (useSoon.isEmpty()) copy.nothingUrgent else copy.checkDates, SoftGold, Modifier.weight(1f))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(copy.useSoonTitle, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(copy.useSoonHint, color = MutedGreen, fontSize = 12.sp)
                }
                TextButton(onClick = onViewInventory) { Text(copy.viewAll, color = SageGreen, fontWeight = FontWeight.SemiBold) }
            }
        }
        if (useSoon.isEmpty()) {
            item {
                EmptyState(
                    emoji = "🥬",
                    title = if (foodItems.isEmpty()) copy.emptyInventoryTitle else copy.nothingUrgent,
                    description = if (foodItems.isEmpty()) copy.emptyInventoryBody else copy.checkDates,
                )
            }
        } else {
            items(useSoon.take(4), key = { it.id }) { food -> FoodItemCard(food, copy) }
        }
        item { Text(copy.habit, color = MutedGreen, fontSize = 12.sp) }
    }
}

@Composable
internal fun InventoryScreen(
    items: List<FoodItem>,
    copy: Copy,
    onAdd: () -> Unit,
    onDelete: (FoodItem) -> Unit,
    onEdit: (FoodItem) -> Unit,
    onConsume: (FoodItem) -> Unit,
    onAddToShopping: (FoodItem) -> Unit,
    onAddMissingToShopping: (List<FoodItem>) -> Unit,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var onlyUseSoon by remember { mutableStateOf(false) }
    var hideUsed by remember { mutableStateOf(false) }
    var locationFilter by remember { mutableStateOf<String?>(null) }
    val outOfStock = outOfStockItems(items)
    val visibleItems = items.filter { item ->
        matchesInventorySearch(item, searchQuery) &&
            (!onlyUseSoon || isExpiringSoon(item)) &&
            (!hideUsed || !item.isConsumed) &&
            (locationFilter == null || item.location == locationFilter)
    }
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(copy.inventoryTitle, color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text(copy.savedCount(items.count { !it.isConsumed }), color = MutedGreen, fontSize = 13.sp)
            }
            IconButton(onClick = onScan) {
                Icon(Icons.Default.CameraAlt, contentDescription = copy.scanFood, tint = SageGreen)
            }
            Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = SageGreen), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text(copy.add)
            }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, label = { Text(copy.searchInventory) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = locationFilter == null,
                onClick = { locationFilter = null },
                label = { Text(copy.allLocations) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PaleSage, selectedLabelColor = SageGreen),
            )
            StorageLocation.all.forEach { location ->
                FilterChip(
                    selected = locationFilter == location,
                    onClick = { locationFilter = if (locationFilter == location) null else location },
                    label = { Text(StorageLocation.label(location, copy.french)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PaleSage, selectedLabelColor = SageGreen),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = onlyUseSoon,
                onClick = { onlyUseSoon = !onlyUseSoon },
                label = { Text(copy.filterUseSoon) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PaleSage, selectedLabelColor = SageGreen),
            )
            FilterChip(
                selected = hideUsed,
                onClick = { hideUsed = !hideUsed },
                label = { Text(copy.filterHideUsed) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PaleSage, selectedLabelColor = SageGreen),
            )
            if (outOfStock.isNotEmpty()) {
                TextButton(
                    onClick = { onAddMissingToShopping(outOfStock) },
                    colors = ButtonDefaults.textButtonColors(containerColor = PaleSage),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(copy.addOutOfStock(outOfStock.size), color = SageGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState("🥑", copy.emptyInventoryTitle, copy.emptyInventoryBody, Modifier.fillMaxWidth())
            }
        } else if (visibleItems.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState("🔎", copy.noMatchTitle, copy.noMatchBody, Modifier.fillMaxWidth())
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
            ) {
                items(visibleItems, key = { it.id }) { food ->
                    FoodItemCard(
                        food,
                        copy,
                        onDelete = { onDelete(food) },
                        onEdit = { onEdit(food) },
                        onConsume = { onConsume(food) },
                        onAddToShopping = { onAddToShopping(food) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun FoodItemCard(
    item: FoodItem,
    copy: Copy,
    onDelete: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onConsume: (() -> Unit)? = null,
    onAddToShopping: (() -> Unit)? = null,
) {
    val french = copy.french
    val product = GroceryCatalog.find(item.catalogProductId, item.name)
    val label = item.localizedName(french)
    val outOfStock = isOutOfStock(item.quantity)
    val expiry = expiryLabel(item.expiryDate, item.isConsumed, french)
    val urgent = isUrgentExpiry(item)
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SoftCream), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(start = 15.dp, top = 14.dp, bottom = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(PaleSage), contentAlignment = Alignment.Center) {
                ProductGlyph(product, item.name, item.category, Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label + if (item.isConsumed) if (french) " · Utilisé" else " · Used" else "", color = if (item.isConsumed) MutedGreen else Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(
                    buildString {
                        append(if (outOfStock) copy.outOfStock else "${item.quantity} ${unitLabel(item.unit, french)}")
                        append(" · ")
                        append(StorageLocation.label(item.location, french))
                        append(" · ")
                        append(FoodCategory.label(item.category, french))
                    },
                    color = if (outOfStock) Clay else MutedGreen,
                    fontSize = 12.sp,
                    fontWeight = if (outOfStock) FontWeight.Bold else FontWeight.Normal,
                )
                Text(expiry, color = if (urgent) Clay else SageGreen, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            if (onAddToShopping != null) {
                IconButton(onClick = onAddToShopping) {
                    Icon(Icons.Default.AddShoppingCart, contentDescription = copy.addToShopping, tint = SageGreen)
                }
            }
            if (onEdit != null) IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = copy.editFood, tint = SageGreen) }
            if (onConsume != null) {
                IconButton(onClick = onConsume) {
                    Icon(Icons.Default.CheckCircleOutline, contentDescription = if (item.isConsumed) copy.markNotUsed else copy.markUsed, tint = if (item.isConsumed) MutedGreen else SageGreen)
                }
            }
            if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Default.DeleteOutline, contentDescription = copy.delete, tint = MutedGreen) }
        }
    }
}

@Composable
internal fun ShoppingScreen(
    items: List<ShoppingItem>,
    copy: Copy,
    onAdd: (name: String, quantity: String, catalogProductId: String?) -> Unit,
    onToggle: (ShoppingItem) -> Unit,
    onDelete: (ShoppingItem) -> Unit,
    onClearChecked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<CatalogProduct?>(null) }
    var quantity by remember { mutableStateOf("") }
    val remaining = items.count { !it.isChecked }
    val checkedCount = items.count { it.isChecked }
    val french = copy.french
    val suggestions = remember(query, picked) {
        if (picked != null || query.isBlank()) emptyList() else GroceryCatalog.suggestions(query)
    }
    val exactMatch = remember(query, picked) {
        if (picked != null || query.isBlank()) null else GroceryCatalog.find(null, query)
    }
    fun submit() {
        val typed = query.trim()
        if (picked == null && typed.isEmpty()) return
        val product = picked ?: GroceryCatalog.find(null, typed)
        val name = if (product != null) GroceryCatalog.displayName(product, french) else typed
        onAdd(name, quantity.trim(), product?.id)
        query = ""
        picked = null
        quantity = ""
    }
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(18.dp))
        Text(copy.shoppingTitle, color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(if (items.isEmpty()) copy.shoppingEmptyHint else copy.remaining(remaining), color = MutedGreen, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SoftCream), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; picked = null },
                    label = { Text(copy.searchGroceries) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                val chosen = picked
                if (chosen != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(PaleSage), contentAlignment = Alignment.Center) {
                            ProductGlyph(chosen, GroceryCatalog.displayName(chosen, french), chosen.category, Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(GroceryCatalog.displayName(chosen, french), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(FoodCategory.label(chosen.category, french), color = MutedGreen, fontSize = 12.sp)
                        }
                        IconButton(onClick = { picked = null }) {
                            Icon(Icons.Default.Close, contentDescription = copy.removeSuggestion, tint = MutedGreen)
                        }
                    }
                } else if (suggestions.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    suggestions.forEach { product ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { picked = product }
                                .padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(PaleSage), contentAlignment = Alignment.Center) {
                                ProductGlyph(product, product.nameEn, product.category, Modifier.fillMaxSize())
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(GroceryCatalog.displayName(product, french), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                if (picked == null && query.isNotBlank() && exactMatch == null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { submit() }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = SageGreen)
                        Spacer(Modifier.width(6.dp))
                        Text(copy.addCustom(query.trim()), color = SageGreen, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        label = { Text(copy.quantityOptional) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { submit() },
                        enabled = picked != null || query.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = SageGreen),
                        shape = RoundedCornerShape(14.dp),
                    ) { Icon(Icons.Default.Add, contentDescription = copy.add) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (checkedCount > 0) {
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onClearChecked) {
                    Text(copy.clearChecked(checkedCount), color = SageGreen, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState("🛒", copy.listReady, copy.listReadyBody, Modifier.fillMaxWidth())
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    val product = GroceryCatalog.find(item.catalogProductId, item.name)
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SoftCream), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = item.isChecked, onCheckedChange = { onToggle(item) })
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(PaleSage), contentAlignment = Alignment.Center) {
                                ProductGlyph(product, item.name, product?.category ?: FoodCategory.OTHER, Modifier.fillMaxSize())
                            }
                            Spacer(Modifier.width(8.dp))
                            val qty = item.quantity.trim()
                            Text(
                                item.localizedName(french) + if (qty.isEmpty()) "" else " · $qty",
                                color = if (item.isChecked) MutedGreen else Ink,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onDelete(item) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = copy.delete, tint = MutedGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EmptyState(emoji: String, title: String, description: String, modifier: Modifier = Modifier) {
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = SoftCream), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(PaleSage), contentAlignment = Alignment.Center) { Text(emoji, fontSize = 30.sp) }
            Spacer(Modifier.height(12.dp))
            Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            Text(description, color = MutedGreen, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun SummaryCard(eyebrow: String, value: String, description: String, tint: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = tint)) {
        Column(Modifier.padding(16.dp)) {
            Text(eyebrow, color = MutedGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
            Spacer(Modifier.height(12.dp))
            Text(value, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(description, color = MutedGreen, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}
