package com.gardemanger.app

import com.gardemanger.app.data.FoodItem
import com.gardemanger.app.data.ShoppingItem
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InventoryFilterTest {
    private val today = LocalDate.of(2026, 10, 18)

    @Test
    fun filterLocationKeepsOnlyRequestedStorage() {
        val items = listOf(
            FoodItem(name = "Milk", location = "Fridge"),
            FoodItem(name = "Rice", location = "Pantry"),
            FoodItem(name = "Bread", location = "Freezer"),
        )
        assertEquals(listOf(items[0]), filterInventory(items, "", false, false, "Fridge"))
        assertEquals(listOf(items[1]), filterInventory(items, "", false, false, "Pantry"))
        assertEquals(listOf(items[2]), filterInventory(items, "", false, false, "Freezer"))
        assertEquals(3, filterInventory(items, "", false, false, null).size)
    }

    @Test
    fun filterCombinesLocationWithUseSoon() {
        val items = listOf(
            FoodItem(name = "Milk", location = "Fridge", expiryDate = "2026-10-18"),
            FoodItem(name = "Rice", location = "Pantry", expiryDate = "2026-12-01"),
        )
        assertEquals(1, filterInventory(items, "", true, false, "Fridge", today).size)
        assertEquals(0, filterInventory(items, "", true, false, "Pantry", today).size)
    }

    @Test
    fun outOfStockItemsListsOnlyZeroQuantities() {
        val items = listOf(
            FoodItem(name = "Milk", quantity = "0"),
            FoodItem(name = "Rice", quantity = "1"),
            FoodItem(name = "Bread", quantity = "0", isConsumed = true),
        )
        assertEquals(listOf(items[0]), outOfStockItems(items))
    }

    @Test
    fun missingIngredientsExcludesFromInventory() {
        val recipe = com.gardemanger.app.recipes.GeneratedRecipe(
            title = "Omelette",
            description = "",
            prepMinutes = 5,
            cookMinutes = 10,
            servings = 2,
            ingredients = listOf(
                com.gardemanger.app.recipes.RecipeIngredient(name = "Eggs", quantity = "2", unit = "piece", fromInventory = true),
                com.gardemanger.app.recipes.RecipeIngredient(name = "Butter", quantity = "20", unit = "g", fromInventory = false),
            ),
            steps = emptyList(),
            usesExpiringSoon = false,
        )
        assertEquals(listOf("Butter"), missingIngredients(recipe).map { it.name })
    }

    @Test
    fun planShoppingAddsSkipsDuplicatesAndAlreadyOnList() {
        val existing = listOf(ShoppingItem(name = "Farine"))
        val plan = planShoppingAdds(listOf("Sucre", "sucre", "Farine", "Riz"), existing)
        assertEquals(listOf("Sucre", "Riz"), plan.toAdd)
        assertEquals(2, plan.skipped)
    }
}

class LanguageTest {
    @Test
    fun autoFollowsDeviceLocale() {
        assertTrue(resolveFrench(LANGUAGE_AUTO, java.util.Locale.FRENCH))
        assertFalse(resolveFrench(LANGUAGE_AUTO, java.util.Locale.ENGLISH))
    }

    @Test
    fun explicitLanguageWinsOverDevice() {
        assertFalse(resolveFrench(LANGUAGE_ENGLISH, java.util.Locale.FRENCH))
        assertTrue(resolveFrench(LANGUAGE_FRENCH, java.util.Locale.ENGLISH))
    }
}
