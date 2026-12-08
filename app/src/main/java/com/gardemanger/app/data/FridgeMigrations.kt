package com.gardemanger.app.data

/**
 * SQL used by [FridgeDatabase] for the v5 to v6 upgrade.
 * Existing inventory and shopping rows are kept; the new column is nullable.
 */
internal object FridgeMigrations {
    const val VERSION = 7

    val statements5to6 = listOf(
        "ALTER TABLE food_items ADD COLUMN catalogProductId TEXT",
        "ALTER TABLE shopping_items ADD COLUMN catalogProductId TEXT",
    )

    /**
     * Recipe favorites. The CREATE statement matches the Room entity so an
     * existing v5 or v6 install can open the database without losing rows.
     */
    val statements6to7 = listOf(
        "CREATE TABLE IF NOT EXISTS `recipe_favorites` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `recipeKey` TEXT NOT NULL, `title` TEXT NOT NULL, `payload` TEXT NOT NULL, `savedAt` INTEGER NOT NULL)",
        "CREATE UNIQUE INDEX IF NOT EXISTS `index_recipe_favorites_recipeKey` ON `recipe_favorites` (`recipeKey`)",
    )
}
