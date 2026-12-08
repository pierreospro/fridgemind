package com.gardemanger.app.catalog

import java.text.Normalizer
import java.util.Locale

internal data class CatalogProduct(
    val id: String,
    val nameEn: String,
    val nameFr: String,
    val category: String,
    val defaultLocation: String,
    val defaultUnit: String,
    val emoji: String? = null,
    val iconName: String? = null,
    val aliases: List<String> = emptyList(),
)

internal object FoodCategory {
    const val FRUIT = "Fruit"
    const val VEGETABLES = "Vegetables"
    const val DAIRY = "Dairy"
    const val EGGS = "Eggs"
    const val MEAT = "Meat"
    const val FISH = "Fish"
    const val BAKERY = "Bakery"
    const val PANTRY = "Pantry"
    const val SPICES = "Spices"
    const val FROZEN = "Frozen"
    const val DRINKS = "Drinks"
    const val OTHER = "Other"
    const val MEAT_AND_FISH = "Meat & fish"

    val catalog = listOf(FRUIT, VEGETABLES, DAIRY, EGGS, MEAT, FISH, BAKERY, PANTRY, SPICES, FROZEN, DRINKS)
    val picker = catalog + OTHER

    fun label(category: String, french: Boolean): String = when (category) {
        FRUIT -> if (french) "Fruits" else "Fruit"
        VEGETABLES -> if (french) "Légumes" else "Vegetables"
        DAIRY -> if (french) "Produits laitiers" else "Dairy"
        EGGS -> if (french) "Œufs" else "Eggs"
        MEAT -> if (french) "Viande" else "Meat"
        FISH -> if (french) "Poisson" else "Fish"
        BAKERY -> if (french) "Boulangerie" else "Bakery"
        PANTRY -> if (french) "Épicerie" else "Pantry"
        SPICES -> if (french) "Épices" else "Spices"
        FROZEN -> if (french) "Surgelés" else "Frozen"
        DRINKS -> if (french) "Boissons" else "Drinks"
        MEAT_AND_FISH -> if (french) "Viande et poisson" else "Meat & fish"
        OTHER -> if (french) "Autre" else "Other"
        else -> category
    }
}

internal object StorageLocation {
    const val FRIDGE = "Fridge"
    const val FREEZER = "Freezer"
    const val PANTRY = "Pantry"
    val all = listOf(FRIDGE, FREEZER, PANTRY)

    fun label(location: String, french: Boolean): String = when (location) {
        FRIDGE -> if (french) "Frigo" else "Fridge"
        FREEZER -> if (french) "Congélateur" else "Freezer"
        PANTRY -> if (french) "Placard" else "Pantry"
        else -> location
    }
}

internal val foodUnits = listOf("piece", "kg", "g", "litre", "ml", "pack", "dozen")

internal fun unitLabel(unit: String, french: Boolean): String = when (unit) {
    "piece" -> if (french) "pièce" else "piece"
    "pack" -> if (french) "paquet" else "pack"
    "dozen" -> if (french) "douzaine" else "dozen"
    "litre" -> if (french) "litre" else "litre"
    else -> unit
}

internal fun normalizeProductName(raw: String): String {
    val replaced = raw.trim().lowercase(Locale.ROOT)
        .replace("œ", "oe")
        .replace("æ", "ae")
        .replace("'", " ")
        .replace("’", " ")
        .replace("‘", " ")
    val decomposed = Normalizer.normalize(replaced, Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{M}+"), "")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
}

internal fun inferFoodCategory(name: String, fallback: String = FoodCategory.OTHER): String {
    val n = normalizeProductName(name)
    if (n.isBlank()) return fallback
    val tokens = n.split(' ')
    fun has(vararg words: String) = words.any { word ->
        if (' ' in word) n.contains(word) else tokens.any { it == word }
    }
    if (has("pomme de terre", "patate")) return FoodCategory.VEGETABLES
    return when {
        has("egg", "oeuf") -> FoodCategory.EGGS
        has("milk", "lait", "butter", "beurre", "cheese", "fromage", "yogurt", "yaourt", "cream", "creme", "mozzarella", "parmesan", "brie", "camembert", "cheddar", "emmental") -> FoodCategory.DAIRY
        has("shrimp", "crevette", "salmon", "saumon", "tuna", "thon", "cod", "cabillaud", "sardine", "fish", "poisson", "mussel", "moule") -> FoodCategory.FISH
        has("chicken", "poulet", "beef", "boeuf", "pork", "porc", "lamb", "agneau", "turkey", "dinde", "ham", "jambon", "bacon", "sausage", "saucisse", "steak", "chorizo", "lardon") -> FoodCategory.MEAT
        has("juice", "jus", "coffee", "cafe", "tea", "the", "wine", "vin", "beer", "biere", "cola", "water", "eau") -> FoodCategory.DRINKS
        has("pepper", "poivre", "paprika", "cumin", "curry", "basil", "basilic", "herbe") -> FoodCategory.SPICES
        has("apple", "pomme", "banana", "banane", "orange", "lemon", "citron", "pear", "poire", "peach", "peche", "grape", "raisin", "strawberry", "fraise", "raspberry", "framboise", "blueberry", "myrtille", "watermelon", "pasteque", "melon", "pineapple", "ananas", "mango", "mangue", "kiwi", "avocado", "avocat", "cherry", "cerise", "coconut", "coco", "lime", "pamplemousse", "abricot", "clementine") -> FoodCategory.FRUIT
        has("carrot", "carotte", "potato", "patate", "tomato", "tomate", "onion", "oignon", "garlic", "ail", "broccoli", "brocoli", "lettuce", "laitue", "spinach", "epinard", "cucumber", "concombre", "poivron", "zucchini", "courgette", "aubergine", "cabbage", "chou", "celery", "celeri", "leek", "poireau", "mushroom", "champignon", "corn", "mais", "radish", "radis", "pumpkin", "potiron", "ginger", "gingembre") -> FoodCategory.VEGETABLES
        has("bread", "pain", "baguette", "croissant", "brioche", "bagel") -> FoodCategory.BAKERY
        has("rice", "riz", "pasta", "spaghetti", "flour", "farine", "sugar", "sucre", "salt", "sel", "oil", "huile", "vinegar", "vinaigre", "oat", "avoine", "couscous", "lentil", "lentille", "chickpea", "honey", "miel", "jam", "confiture", "chocolate", "chocolat", "almond", "amande") -> FoodCategory.PANTRY
        else -> fallback.takeIf { it in FoodCategory.picker || it == FoodCategory.MEAT_AND_FISH } ?: FoodCategory.OTHER
    }
}
