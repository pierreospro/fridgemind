package com.fridgemind.app

import com.fridgemind.app.catalog.FoodCategory
import com.fridgemind.app.catalog.GroceryCatalog
import com.fridgemind.app.catalog.StorageLocation
import com.fridgemind.app.catalog.normalizeProductName
import com.fridgemind.app.data.FoodItem
import com.fridgemind.app.data.ShoppingItem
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
