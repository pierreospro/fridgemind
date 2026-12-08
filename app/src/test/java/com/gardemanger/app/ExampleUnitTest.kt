package com.gardemanger.app

import com.gardemanger.app.data.FoodItem
import com.gardemanger.app.data.ShoppingItem
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InventoryRulesTest {
    @Test
    fun searchMatchesNameCategoryAndLocationIgnoringCase() {
        val item = FoodItem(id = 1, name = "Oat Milk", category = "Dairy", location = "Fridge")
        assertTrue(matchesInventorySearch(item, "oat"))
        assertTrue(matchesInventorySearch(item, "DAIRY"))
        assertTrue(matchesInventorySearch(item, "fridge"))
        assertFalse(matchesInventorySearch(item, "carrot"))
        assertTrue(matchesInventorySearch(item, "  "))
    }

    @Test
    fun expiryRuleIncludesPastAndNextThreeDays() {
        val today = LocalDate.of(2026, 10, 18)
        assertTrue(isExpiringSoon(FoodItem(name = "Yogurt", expiryDate = "2026-10-17"), today))
        assertTrue(isExpiringSoon(FoodItem(name = "Milk", expiryDate = "2026-10-21"), today))
        assertFalse(isExpiringSoon(FoodItem(name = "Rice", expiryDate = "2026-11-01"), today))
        assertFalse(isExpiringSoon(FoodItem(name = "Beans"), today))
    }

    @Test
    fun consumedFoodIsNotFlaggedAsExpiringSoon() {
        val item = FoodItem(name = "Apple", expiryDate = "2026-10-18", isConsumed = true)
        assertFalse(isExpiringSoon(item, LocalDate.of(2026, 10, 18)))
    }

    @Test
    fun consumedStatusCanBeChangedWithoutLosingOtherFoodFields() {
        val item = FoodItem(id = 4, name = "Pasta", quantity = "2 packs", category = "Pantry", location = "Pantry")
        val consumed = item.copy(isConsumed = true)
        assertTrue(consumed.isConsumed)
        assertTrue(consumed.id == item.id && consumed.name == item.name && consumed.quantity == item.quantity)
    }

    @Test
    fun zeroQuantityIsOutOfStockAndStillAValidAmount() {
        assertTrue(isOutOfStock("0"))
        assertTrue(isOutOfStock("0,0"))
        assertFalse(isOutOfStock("1"))
        assertFalse(isOutOfStock(""))
        assertEquals("0", quantityForSave("0"))
        assertEquals("1", quantityForSave(""))
        assertNull(quantityForSave("-1"))
        assertNull(quantityForSave("few"))
        assertFalse(isAvailableToCook(FoodItem(name = "Milk", quantity = "0")))
        assertFalse(isExpiringSoon(FoodItem(name = "Milk", quantity = "0", expiryDate = "2026-10-18"), LocalDate.of(2026, 10, 18)))
    }

    @Test
    fun shoppingDuplicateMatchesCatalogIdOrName() {
        val existing = listOf(ShoppingItem(name = "Farine", catalogProductId = "flour"))
        assertTrue(isAlreadyOnShoppingList(existing, "flour", "Flour"))
        assertTrue(isAlreadyOnShoppingList(existing, null, "farine"))
        assertFalse(isAlreadyOnShoppingList(existing, "sugar", "Sucre"))
    }

    @Test
    fun legacyRecipeNoticeCountsAsPrivacyAcceptance() {
        assertTrue(isPrivacyAccepted(onboardingAccepted = false, legacyRecipeNoticeAccepted = true))
        assertTrue(isPrivacyAccepted(onboardingAccepted = true, legacyRecipeNoticeAccepted = false))
        assertFalse(isPrivacyAccepted(onboardingAccepted = false, legacyRecipeNoticeAccepted = false))
    }

    @Test
    fun blankAppTokenOmitsTheRequestHeader() {
        assertNull(appTokenHeader(""))
        assertNull(appTokenHeader("   "))
        assertEquals("X-FridgeMind-Token" to "launch-token", appTokenHeader(" launch-token "))
        assertNull(testerTokenHeader(""))
        assertNull(testerTokenHeader("   "))
        assertEquals("X-FridgeMind-Tester-Token" to "tester-secret", testerTokenHeader(" tester-secret "))
    }

    @Test
    fun rateLimitAndAuthFailuresUseFriendlyCopy() {
        assertTrue(friendlyApiMessage(429, "Too many requests", false, "fallback").contains("wait a little while"))
        assertTrue(friendlyApiMessage(401, null, true, "fallback").contains("update the app"))
        assertTrue(friendlyApiMessage(413, "", false, "fallback").contains("too large"))
        assertEquals("Provide at least one inventory ingredient.", friendlyApiMessage(400, "Provide at least one inventory ingredient.", false, "fallback"))
        assertEquals("Recipe service unavailable.", friendlyApiMessage(502, null, true, "Recipe service unavailable."))
    }
}
