package com.gardemanger.app

import com.gardemanger.app.catalog.FoodCategory
import com.gardemanger.app.catalog.GroceryCatalog
import com.gardemanger.app.catalog.StorageLocation
import com.gardemanger.app.catalog.normalizeProductName
import com.gardemanger.app.data.FoodItem
import com.gardemanger.app.data.ShoppingItem
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal fun matchesInventorySearch(item: FoodItem, query: String): Boolean {
    val term = query.trim()
    if (term.isEmpty()) return true
    val product = GroceryCatalog.find(item.catalogProductId, item.name)
    val fields = buildList {
        add(item.name)
        add(item.category)
        add(item.location)
        add(FoodCategory.label(item.category, french = true))
        add(FoodCategory.label(item.category, french = false))
        add(StorageLocation.label(item.location, french = true))
        add(StorageLocation.label(item.location, french = false))
        if (product != null) {
            add(product.nameEn)
            add(product.nameFr)
            addAll(product.aliases)
        }
    }
    return fields.any { it.contains(term, ignoreCase = true) }
}

internal fun isExpiringSoon(item: FoodItem, today: LocalDate = LocalDate.now()): Boolean {
    if (item.isConsumed || isOutOfStock(item.quantity)) return false
    val expiry = item.expiryDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return false
    return !expiry.isAfter(today.plusDays(3))
}

/** True when the item is expired or must be used today. Compares dates, never labels. */
internal fun isUrgentExpiry(item: FoodItem, today: LocalDate = LocalDate.now()): Boolean {
    if (item.isConsumed) return false
    val expiry = item.expiryDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return false
    return !expiry.isAfter(today)
}

/** Blank is not a quantity. Zero is allowed. Negative and non-numeric values are rejected. */
internal fun parseQuantity(raw: String): Double? {
    val trimmed = raw.trim().replace(',', '.')
    if (trimmed.isEmpty()) return null
    val value = trimmed.toDoubleOrNull() ?: return null
    if (!value.isFinite() || value < 0.0) return null
    return value
}

internal fun isOutOfStock(quantity: String): Boolean = parseQuantity(quantity) == 0.0

internal fun quantityForSave(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "1"
    parseQuantity(trimmed) ?: return null
    return trimmed.replace(',', '.')
}

internal fun isAvailableToCook(item: FoodItem): Boolean = !item.isConsumed && !isOutOfStock(item.quantity)

internal fun isAlreadyOnShoppingList(items: List<ShoppingItem>, catalogProductId: String?, name: String): Boolean {
    val wantedId = catalogProductId ?: GroceryCatalog.find(null, name)?.id
    val wantedName = normalizeProductName(name)
    return items.any { item ->
        if (item.isChecked) return@any false
        val itemId = item.catalogProductId ?: GroceryCatalog.find(null, item.name)?.id
        (wantedId != null && itemId == wantedId) || normalizeProductName(item.name) == wantedName
    }
}

internal fun FoodItem.localizedName(french: Boolean): String {
    val product = GroceryCatalog.find(catalogProductId, name)
    return if (product != null) GroceryCatalog.displayName(product, french) else name
}

internal fun ShoppingItem.localizedName(french: Boolean): String {
    val product = GroceryCatalog.find(catalogProductId, name)
    return if (product != null) GroceryCatalog.displayName(product, french) else name
}

internal fun expiryLabel(raw: String?, consumed: Boolean, french: Boolean, today: LocalDate = LocalDate.now()): String {
    if (consumed) return if (french) "Marqué comme consommé" else "Marked as consumed"
    val date = raw?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: return if (french) "Pas de date limite" else "No expiry date"
    val days = ChronoUnit.DAYS.between(today, date)
    val stamp = "${date.dayOfMonth}/${date.monthValue}"
    return when {
        days < 0 -> if (french) "Périmé $stamp" else "Expired $stamp"
        days == 0L -> if (french) "Aujourd'hui" else "Use today"
        days == 1L -> if (french) "Demain" else "Use tomorrow"
        else -> if (french) "Avant le $stamp" else "Use by $stamp"
    }
}

/** Sums two quantity strings. Returns null when either side is not a plain number. */
internal fun sumQuantities(left: String, right: String): String? {
    val a = parseQuantity(left) ?: return null
    val b = parseQuantity(right) ?: return null
    val rounded = Math.round((a + b) * 1_000_000) / 1_000_000.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
}

internal fun filterInventory(
    items: List<FoodItem>,
    query: String,
    onlyUseSoon: Boolean,
    hideUsed: Boolean,
    location: String?,
    today: LocalDate = LocalDate.now(),
): List<FoodItem> = items.filter { item ->
    matchesInventorySearch(item, query) &&
        (!onlyUseSoon || isExpiringSoon(item, today)) &&
        (!hideUsed || !item.isConsumed) &&
        (location == null || item.location == location)
}

internal fun outOfStockItems(items: List<FoodItem>): List<FoodItem> =
    items.filter { !it.isConsumed && isOutOfStock(it.quantity) }

internal fun missingIngredients(recipe: com.gardemanger.app.recipes.GeneratedRecipe): List<com.gardemanger.app.recipes.RecipeIngredient> =
    recipe.ingredients.filter { !it.fromInventory && it.name.isNotBlank() }

internal data class ShoppingAddPlan(val toAdd: List<String>, val skipped: Int)

internal fun planShoppingAdds(names: List<String>, existing: List<ShoppingItem>): ShoppingAddPlan {
    val toAdd = mutableListOf<String>()
    var skipped = 0
    for (name in names) {
        if (isAlreadyOnShoppingList(existing, null, name) ||
            toAdd.any { isAlreadyOnShoppingList(listOf(ShoppingItem(name = it)), null, name) }) {
            skipped += 1
        } else {
            toAdd += name
        }
    }
    return ShoppingAddPlan(toAdd = toAdd, skipped = skipped)
}

internal fun quickExpiryDate(days: Long, today: LocalDate = LocalDate.now()): String =
    today.plusDays(days).toString()

private fun sameFood(left: FoodItem, catalogProductId: String?, name: String): Boolean {
    val wantedId = catalogProductId ?: GroceryCatalog.find(null, name)?.id
    val itemId = left.catalogProductId ?: GroceryCatalog.find(null, left.name)?.id
    if (wantedId != null && wantedId == itemId) return true
    return normalizeProductName(left.name) == normalizeProductName(name)
}

internal data class ScanMergePlan(
    val updates: List<FoodItem>,
    val inserts: List<FoodItem>,
)

/**
 * Folds scanned drafts into the current inventory instead of appending rows:
 * the same product bumps the quantity of the existing row, a used-up row is
 * restocked, and only genuinely new products become inserts. Duplicates inside
 * one draft batch accumulate on the same target.
 */
internal fun planScanMerge(existing: List<FoodItem>, drafts: List<FoodItem>): ScanMergePlan {
    val updates = LinkedHashMap<Long, FoodItem>()
    val inserts = mutableListOf<FoodItem>()
    for (draft in drafts) {
        val target = existing.firstOrNull { !it.isConsumed && sameFood(it, draft.catalogProductId, draft.name) }
            ?: existing.firstOrNull { sameFood(it, draft.catalogProductId, draft.name) }
        if (target == null) {
            val pending = inserts.indexOfFirst { sameFood(it, draft.catalogProductId, draft.name) }
            if (pending >= 0) {
                val current = inserts[pending]
                inserts[pending] = current.copy(quantity = sumQuantities(current.quantity, draft.quantity) ?: draft.quantity)
            } else {
                inserts += draft
            }
            continue
        }
        val base = updates[target.id] ?: target
        val merged = if (base.isConsumed) {
            base.copy(isConsumed = false, quantity = draft.quantity, expiryDate = null)
        } else {
            base.copy(quantity = sumQuantities(base.quantity, draft.quantity) ?: draft.quantity)
        }
        updates[target.id] = merged
    }
    return ScanMergePlan(updates = updates.values.toList(), inserts = inserts)
}
