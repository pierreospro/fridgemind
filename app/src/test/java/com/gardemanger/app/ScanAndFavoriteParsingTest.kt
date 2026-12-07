package com.gardemanger.app

import com.gardemanger.app.isAvailableToCook
import com.gardemanger.app.recipes.GeneratedRecipe
import com.gardemanger.app.recipes.favoriteKey
import com.gardemanger.app.recipes.legacyFavoritesFromJson
import com.gardemanger.app.recipes.toFavorite
import com.gardemanger.app.recipes.toRecipe
import com.gardemanger.app.scan.base64Length
import com.gardemanger.app.scan.fitsScanPayload
import com.gardemanger.app.scan.matchCatalogProduct
import com.gardemanger.app.scan.parseScanResponse
import com.gardemanger.app.scan.scanQuantity
import com.gardemanger.app.scan.scanRequestJson
import com.gardemanger.app.recipes.parseJson
import com.gardemanger.app.scan.toFoodItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanAndFavoriteParsingTest {
    @Test
    fun scanRequestMatchesTheBackendContract() {
        val body = parseJson(scanRequestJson("receipt", "abc123")) as Map<*, *>
        assertEquals("receipt", body["mode"])
        assertEquals("abc123", body["imageBase64"])
        assertFalse((body["imageBase64"] as String).startsWith("data:"))
        assertEquals("receipt", (parseJson(scanRequestJson("nope", "abc")) as Map<*, *>)["mode"])
        assertEquals("products", (parseJson(scanRequestJson("products", "abc")) as Map<*, *>)["mode"])
    }

    @Test
    fun parserMapsFrenchAndEnglishNamesAndKeepsZero() {
        val json = """
            {"items":[
              {"name":"LAIT DEMI-ÉCRÉMÉ 1L","quantity":"6","unit":"pack","category":"Fridge","location":"Fridge"},
              {"name":"Tomates grappe","quantity":2,"unit":"kg","category":"Fridge","location":""},
              {"name":"Beurre doux","quantity":"0","unit":"g","category":"Dairy","location":"Fridge"},
              {"name":"   ","quantity":"1"},
              {"name":"Chorizo","quantity":null,"unit":"piece","category":"Other","location":"Fridge"}
            ]}
        """.trimIndent()
        val items = parseScanResponse(json, french = true)
        assertEquals(listOf("milk", "tomato", "butter", "chorizo"), items.map { it.catalogProductId })
        assertEquals("Lait", items[0].name)
        assertEquals("6", items[0].quantity)
        assertEquals("pack", items[0].unit)
        assertEquals("Dairy", items[0].category)
        assertEquals("Fridge", items[0].location)
        assertEquals("Tomate", items[1].name)
        assertEquals("2", items[1].quantity)
        assertEquals("Vegetables", items[1].category)
        assertEquals("0", items[2].quantity)
        assertFalse(isAvailableToCook(items[2].toFoodItem()))
        assertEquals("1", items[3].quantity)
        assertEquals("Chorizo", items[3].name)
        assertNull(matchCatalogProduct("chorizo")?.id?.let { if (it == "rice") it else null })
        assertEquals("chorizo", matchCatalogProduct("chorizo")?.id)
    }

    @Test
    fun longerCatalogNameBeatsAShorterIngredient() {
        val juice = parseScanResponse(
            """{"items":[{"name":"Jus de pomme 1 L","quantity":"1","unit":"litre","category":"Drinks","location":"Fridge"}]}""",
            french = false,
        ).single()
        assertEquals("apple-juice", juice.catalogProductId)
        assertEquals("Apple juice", juice.name)
        assertEquals("Drinks", juice.category)
        val sauce = matchCatalogProduct("sauce tomate")
        assertEquals("tomato-sauce", sauce?.id)
        assertEquals("potato", matchCatalogProduct("pommes de terre")?.id)
        assertEquals("eggs", matchCatalogProduct("œufs bio")?.id)
    }

    @Test
    fun fencedAndBrokenPayloadsDoNotCrash() {
        val fenced = parseScanResponse("```json\n{\"items\":[{\"name\":\"Sel\",\"quantity\":\"1\",\"unit\":\"g\"}]}\n```", french = false)
        assertEquals("salt", fenced.single().catalogProductId)
        assertTrue(parseScanResponse("not json", french = false).isEmpty())
        assertTrue(parseScanResponse("{\"items\":[]}", french = false).isEmpty())
        assertEquals("1", scanQuantity(null))
        assertEquals("1", scanQuantity("null"))
        assertEquals("0", scanQuantity("0,0"))
        assertEquals("1", scanQuantity("-3"))
        assertEquals("1.5", scanQuantity("1.50"))
        assertTrue(fitsScanPayload(100))
        assertFalse(fitsScanPayload(0))
        assertFalse(fitsScanPayload(2_000_000))
        assertEquals(4, base64Length(1))
    }

    @Test
    fun legacyFavoriteJsonRoundTripsIntoTheRoomPayload() {
        val raw = """
            [{"title":"Soupe","description":"Chaude","prepMinutes":5,"cookMinutes":20,"servings":2,
              "ingredients":[{"name":"Poireau","quantity":"1","unit":"piece","fromInventory":true}],
              "steps":["Couper","Cuire"],"usesExpiringSoon":true}]
        """.trimIndent()
        val recipe = legacyFavoritesFromJson(raw).single()
        assertEquals("soupe", favoriteKey(recipe.title))
        assertEquals("Poireau", recipe.ingredients.single().name)
        assertTrue(recipe.usesExpiringSoon)
        val row = recipe.toFavorite(savedAt = 42)
        assertEquals("soupe", row.recipeKey)
        assertEquals(42L, row.savedAt)
        val restored = row.toRecipe()
        assertEquals(recipe, restored)
        assertTrue(legacyFavoritesFromJson("").isEmpty())
        assertTrue(legacyFavoritesFromJson("nope").isEmpty())
        val blank = GeneratedRecipe(
            title = "  ",
            description = "",
            prepMinutes = 0,
            cookMinutes = 0,
            servings = 1,
            ingredients = emptyList(),
            steps = listOf("Wait"),
            usesExpiringSoon = false,
        )
        assertEquals("recipe", blank.toFavorite(1).recipeKey)
    }
}
