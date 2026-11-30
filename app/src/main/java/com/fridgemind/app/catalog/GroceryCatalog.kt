package com.fridgemind.app.catalog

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
