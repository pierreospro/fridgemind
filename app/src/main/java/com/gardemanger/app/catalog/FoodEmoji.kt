package com.gardemanger.app.catalog

/** Fallback glyph for custom items that are not in the catalog. */
internal fun foodEmoji(name: String, category: String): String {
    val food = normalizeProductName(name)
    val entries = listOf(
        "🥕" to listOf("carrot", "carotte"),
        "🥛" to listOf("milk", "lait"),
        "🧈" to listOf("butter", "beurre"),
        "🥚" to listOf("egg", "eggs", "oeuf", "oeufs"),
        "🍎" to listOf("apple", "pomme"),
        "🍌" to listOf("banana", "banane"),
        "🍊" to listOf("orange"),
        "🍋" to listOf("lemon", "citron"),
        "🍐" to listOf("pear", "poire"),
        "🍑" to listOf("peach", "peche"),
        "🍓" to listOf("strawberry", "fraise"),
        "🍇" to listOf("grape", "grapes", "raisin"),
        "🍉" to listOf("watermelon", "pasteque"),
        "🍍" to listOf("pineapple", "ananas"),
        "🥭" to listOf("mango", "mangue"),
        "🥑" to listOf("avocado", "avocat"),
        "🍅" to listOf("tomato", "tomate"),
        "🥔" to listOf("potato", "patate"),
        "🧅" to listOf("onion", "oignon"),
        "🧄" to listOf("garlic", "ail"),
        "🥦" to listOf("broccoli", "brocoli"),
        "🥬" to listOf("lettuce", "laitue"),
        "🌽" to listOf("corn", "mais"),
        "🍄" to listOf("mushroom", "champignon"),
        "🥒" to listOf("cucumber", "concombre"),
        "🫑" to listOf("poivron"),
        "🍆" to listOf("aubergine", "eggplant"),
        "🧀" to listOf("cheese", "fromage", "emmental"),
        "🍞" to listOf("bread", "pain"),
        "🥐" to listOf("croissant"),
        "🍚" to listOf("rice", "riz"),
        "🍝" to listOf("pasta", "spaghetti", "pates"),
        "🍗" to listOf("chicken", "poulet"),
        "🥩" to listOf("beef", "steak", "boeuf"),
        "🥓" to listOf("bacon"),
        "🐟" to listOf("fish", "poisson", "salmon", "saumon", "tuna", "thon"),
        "🦐" to listOf("shrimp", "crevette"),
        "🍯" to listOf("honey", "miel"),
        "🫒" to listOf("olive"),
        "☕" to listOf("coffee", "cafe"),
        "🍵" to listOf("tea", "the"),
        "💧" to listOf("water", "eau"),
        "🍫" to listOf("chocolate", "chocolat"),
        "🥜" to listOf("peanut", "cacahuete"),
        "🧂" to listOf("salt", "sel"),
    )
    val matched = entries.firstOrNull { (_, names) ->
        names.any { candidate -> food == candidate || food.startsWith("$candidate ") }
    }?.first
    return matched ?: when (category) {
        FoodCategory.VEGETABLES -> "🥦"
        FoodCategory.FRUIT -> "🍎"
        FoodCategory.DAIRY -> "🥛"
        FoodCategory.MEAT, FoodCategory.MEAT_AND_FISH -> "🥩"
        FoodCategory.FISH -> "🐟"
        FoodCategory.BAKERY -> "🍞"
        FoodCategory.PANTRY, FoodCategory.SPICES -> "🥫"
        FoodCategory.DRINKS -> "🥤"
        FoodCategory.FROZEN -> "🧊"
        FoodCategory.EGGS -> "🥚"
        else -> "🍽️"
    }
}
