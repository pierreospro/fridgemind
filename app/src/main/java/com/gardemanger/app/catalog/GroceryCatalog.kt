package com.gardemanger.app.catalog

internal object GroceryCatalog {
    val products: List<CatalogProduct> = groceryProducts

    private val byId: Map<String, CatalogProduct> = products.associateBy { it.id }
    private val byName: Map<String, CatalogProduct> = buildNameIndex(products)

    fun findById(id: String?): CatalogProduct? = id?.let { byId[it] }

    fun find(catalogProductId: String?, name: String): CatalogProduct? {
        findById(catalogProductId)?.let { return it }
        return byName[normalizeProductName(name)]
    }

    fun displayName(product: CatalogProduct, french: Boolean): String =
        if (french) product.nameFr else product.nameEn

    /** Catalog matches for a shopping query: exact names first, then prefixes, then word matches. */
    fun suggestions(query: String, limit: Int = 7): List<CatalogProduct> {
        val key = normalizeProductName(query)
        if (key.isEmpty()) return emptyList()
        return products.mapNotNull { product ->
            val names = buildList {
                add(normalizeProductName(product.nameEn))
                add(normalizeProductName(product.nameFr))
                product.aliases.forEach { add(normalizeProductName(it)) }
            }
            var score = Int.MAX_VALUE
            for (name in names) {
                val hit = when {
                    name == key -> 0
                    name.startsWith("$key ") || name.startsWith(key) -> 1
                    name.contains(key) -> 2
                    else -> Int.MAX_VALUE
                }
                if (hit < score) score = hit
                if (score == 0) break
            }
            if (score == Int.MAX_VALUE) null else score to product
        }
            .sortedBy { (score, _) -> score }
            .map { (_, product) -> product }
            .take(limit)
    }
}

private fun buildNameIndex(products: List<CatalogProduct>): Map<String, CatalogProduct> {
    val map = LinkedHashMap<String, CatalogProduct>()
    fun add(raw: String, product: CatalogProduct) {
        val key = normalizeProductName(raw)
        if (key.isEmpty()) return
        val existing = map[key]
        if (existing != null && existing.id != product.id) return
        map[key] = product
    }
    products.forEach { product ->
        add(product.nameEn, product)
        add(product.nameFr, product)
        product.aliases.forEach { add(it, product) }
    }
    val extras = mutableListOf<Pair<String, CatalogProduct>>()
    map.forEach { (key, product) ->
        singularOrPlural(key).forEach { variant ->
            if (variant !in map) extras += variant to product
        }
    }
    extras.forEach { (key, product) ->
        if (key !in map) map[key] = product
    }
    return map
}

private fun singularOrPlural(normalized: String): List<String> {
    if (normalized.length < 4 || normalized.contains(' ')) return emptyList()
    return if (normalized.endsWith("s")) listOf(normalized.dropLast(1)) else listOf(normalized + "s")
}
