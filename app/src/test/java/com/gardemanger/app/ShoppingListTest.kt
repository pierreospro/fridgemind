package com.gardemanger.app

import com.gardemanger.app.catalog.GroceryCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingListTest {
    @Test
    fun exactMatchComesFirstForAmbiguousWords() {
        val ids = GroceryCatalog.suggestions("pomme").map { it.id }
        assertEquals("apple", ids.first())
        assertTrue(ids.contains("potato"))
        assertTrue(ids.indexOf("apple") < ids.indexOf("potato"))
    }

    @Test
    fun pluralsAndAccentsStillSuggest() {
        assertTrue(GroceryCatalog.suggestions("œufs").map { it.id }.contains("eggs"))
        assertEquals("apple", GroceryCatalog.suggestions("pommes").first().id)
    }

    @Test
    fun blankAndUnknownQueriesReturnNothing() {
        assertTrue(GroceryCatalog.suggestions("   ").isEmpty())
        assertTrue(GroceryCatalog.suggestions("zzqx").isEmpty())
    }

    @Test
    fun suggestionsRespectLimit() {
        assertTrue(GroceryCatalog.suggestions("e", limit = 3).size <= 3)
    }
}
