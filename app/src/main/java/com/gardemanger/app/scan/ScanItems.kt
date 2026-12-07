package com.gardemanger.app.scan

import com.gardemanger.app.catalog.CatalogProduct
import com.gardemanger.app.catalog.FoodCategory
import com.gardemanger.app.catalog.GroceryCatalog
import com.gardemanger.app.catalog.StorageLocation
import com.gardemanger.app.catalog.foodUnits
import com.gardemanger.app.catalog.inferFoodCategory
import com.gardemanger.app.catalog.normalizeProductName
import com.gardemanger.app.data.FoodItem
import com.gardemanger.app.recipes.jsonString
import com.gardemanger.app.recipes.parseJson

/** Stay under the scan route's 7,000,000 character cap and a 4.5 MB host body limit. */
internal const val SCAN_MAX_BASE64_CHARS = 1_500_000

internal data class ScannedDraft(
    val name: String,
    val quantity: String,
    val unit: String,
    val category: String,
    val location: String,
    val catalogProductId: String?,
)

internal fun ScannedDraft.toFoodItem(): FoodItem = FoodItem(
    name = name,
    quantity = quantity,
    unit = unit,
    category = category,
    location = location,
    catalogProductId = catalogProductId,
)

internal fun base64Length(byteCount: Int): Int =
    if (byteCount <= 0) 0 else ((byteCount + 2) / 3) * 4

internal fun fitsScanPayload(byteCount: Int, maxChars: Int = SCAN_MAX_BASE64_CHARS): Boolean =
    base64Length(byteCount) in 1..maxChars

internal fun scanRequestJson(mode: String, imageBase64: String): String {
    val cleanMode = if (mode == "products") "products" else "receipt"
    return """{"mode":${jsonString(cleanMode)},"imageBase64":${jsonString(imageBase64)}}"""
}

internal fun parseScanResponse(json: String, french: Boolean): List<ScannedDraft> {
    val trimmed = json.trim()
    if (trimmed.isEmpty()) return emptyList()
    val start = trimmed.indexOf('{')
    val end = trimmed.lastIndexOf('}')
    val payload = if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    val root = parseJson(payload) as? Map<*, *> ?: return emptyList()
    val items = root["items"] as? List<*> ?: return emptyList()
    return items.mapNotNull { entry ->
        val item = entry as? Map<*, *> ?: return@mapNotNull null
        interpretScanItem(
            name = jsonText(item, "name").orEmpty(),
            quantityRaw = jsonText(item, "quantity"),
            unitRaw = jsonText(item, "unit"),
            categoryRaw = jsonText(item, "category"),
            locationRaw = jsonText(item, "location"),
            french = french,
        )
    }
}

internal fun interpretScanItem(
    name: String,
    quantityRaw: String?,
    unitRaw: String?,
    categoryRaw: String?,
    locationRaw: String?,
    french: Boolean,
): ScannedDraft? {
    val cleaned = name.trim().replace(Regex("\\s+"), " ")
    if (cleaned.isEmpty()) return null
    val product = matchCatalogProduct(cleaned)
    val location = parseStorage(locationRaw)
        ?: parseStorage(categoryRaw)
        ?: product?.defaultLocation
        ?: StorageLocation.PANTRY
    val category = when {
        product != null -> product.category
        categoryRaw != null && (categoryRaw in FoodCategory.picker || categoryRaw == FoodCategory.MEAT_AND_FISH) -> categoryRaw
        else -> inferFoodCategory(cleaned)
    }
    return ScannedDraft(
        name = product?.let { GroceryCatalog.displayName(it, french) } ?: cleaned,
        quantity = scanQuantity(quantityRaw),
        unit = scanUnit(unitRaw, product),
        category = category,
        location = location,
        catalogProductId = product?.id,
    )
}

/**
 * Exact catalog names win. Otherwise the longest French or English name
 * that appears as whole words wins, so a receipt line can still get an icon.
 */
internal fun matchCatalogProduct(rawName: String): CatalogProduct? {
    val stripped = stripPackaging(rawName)
    GroceryCatalog.find(null, stripped)?.let { return it }
    if (!stripped.equals(rawName.trim(), ignoreCase = true)) {
        GroceryCatalog.find(null, rawName)?.let { return it }
    }
    val words = wordsOf(stripped)
    if (words.isEmpty()) return null
    var best: CatalogProduct? = null
    var bestScore = 0
    for (product in GroceryCatalog.products) {
        val phrases = listOf(product.nameEn, product.nameFr) + product.aliases
        for (phrase in phrases) {
            val phraseWords = wordsOf(phrase)
            if (phraseWords.isEmpty() || !containsConsecutive(words, phraseWords)) continue
            if (phraseWords.size == 1) {
                val token = phraseWords[0]
                if (token.length < 3 || token in FUZZY_STOP) continue
            }
            val score = phraseWords.sumOf { it.length } + phraseWords.size * 5
            if (score > bestScore) {
                bestScore = score
                best = product
            }
        }
    }
    return best
}

internal fun scanQuantity(raw: String?): String {
    val trimmed = raw?.trim()?.replace(',', '.').orEmpty()
    if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) return "1"
    val value = trimmed.toDoubleOrNull()
    if (value == null || !value.isFinite() || value < 0.0) return "1"
    if (value == 0.0) return "0"
    return if (value % 1.0 == 0.0) value.toLong().toString() else trimNumber(trimmed)
}

internal fun scanUnit(raw: String?, product: CatalogProduct?): String {
    val mapped = when (normalizeProductName(raw.orEmpty())) {
        "piece", "pieces", "pcs", "pc", "unite", "unites", "u" -> "piece"
        "kg", "kilo", "kilos", "kilogramme", "kilogrammes" -> "kg"
        "g", "gr", "gramme", "grammes" -> "g"
        "l", "lt", "litre", "litres", "liter", "liters" -> "litre"
        "ml" -> "ml"
        "pack", "paquet", "paquets", "sachet", "barquette" -> "pack"
        "dozen", "douzaine", "douzaines" -> "dozen"
        else -> null
    }
    if (mapped != null && mapped in foodUnits) return mapped
    return product?.defaultUnit ?: "piece"
}

private fun jsonText(obj: Map<*, *>, key: String): String? = when (val value = obj[key]) {
    null -> null
    is String -> value
    is Int -> value.toString()
    is Long -> value.toString()
    is Double -> when {
        !value.isFinite() -> null
        value % 1.0 == 0.0 -> value.toLong().toString()
        else -> trimNumber(value.toString())
    }
    else -> null
}

private fun parseStorage(raw: String?): String? = when (normalizeProductName(raw.orEmpty())) {
    "fridge", "frigo", "refrigerateur", "refrigerator" -> StorageLocation.FRIDGE
    "freezer", "congelateur" -> StorageLocation.FREEZER
    "pantry", "placard", "cupboard" -> StorageLocation.PANTRY
    else -> null
}

private fun stripPackaging(raw: String): String =
    wordsOf(raw).filterNot { token ->
        token in PACK_WORDS || token.all { it.isDigit() } || PACK_SIZE.matches(token)
    }.joinToString(" ")

private fun wordsOf(raw: String): List<String> =
    normalizeProductName(raw).split(' ').filter { it.isNotBlank() }

private fun containsConsecutive(haystack: List<String>, needle: List<String>): Boolean {
    if (needle.size > haystack.size) return false
    for (start in 0..haystack.size - needle.size) {
        if (needle.indices.all { sameToken(haystack[start + it], needle[it]) }) return true
    }
    return false
}

private fun sameToken(left: String, right: String): Boolean {
    if (left == right) return true
    if (left.length >= 4 && right.length >= 4) {
        if (left + "s" == right || right + "s" == left) return true
        if (left + "x" == right || right + "x" == left) return true
    }
    return false
}

private fun trimNumber(raw: String): String = raw.trimEnd('0').trimEnd('.')

private val PACK_WORDS = setOf("kg", "g", "l", "ml", "cl", "lt", "x", "pcs", "pc", "bio")
private val PACK_SIZE = Regex("(?:x\\d+|\\d+x|\\d+(?:kg|g|l|ml|cl))")
private val FUZZY_STOP = setOf(
    "the", "and", "des", "les", "une", "aux", "pour", "avec", "bio", "extra", "frais", "fraiche", "de", "du", "la", "le",
)
