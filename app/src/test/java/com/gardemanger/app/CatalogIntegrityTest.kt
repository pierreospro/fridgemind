package com.gardemanger.app

import com.gardemanger.app.catalog.FoodCategory
import com.gardemanger.app.catalog.GroceryCatalog
import com.gardemanger.app.catalog.StorageLocation
import com.gardemanger.app.catalog.catalogIconRes
import com.gardemanger.app.catalog.foodUnits
import com.gardemanger.app.catalog.normalizeProductName
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogIntegrityTest {
    @Test
    fun catalogIsCompactAndComplete() {
        val products = GroceryCatalog.products
        assertTrue("catalog size ${products.size}", products.size in 100..150)
        assertEquals(products.size, products.map { it.id }.toSet().size)
        products.forEach { product ->
            assertTrue(product.id.matches(Regex("[a-z0-9]+(-[a-z0-9]+)*")))
            assertTrue(product.nameEn.isNotBlank())
            assertTrue(product.nameFr.isNotBlank())
            assertTrue(product.category in FoodCategory.catalog)
            assertTrue(product.defaultLocation in StorageLocation.all)
            assertTrue(product.defaultUnit in foodUnits)
            val hasEmoji = !product.emoji.isNullOrBlank()
            val hasIcon = !product.iconName.isNullOrBlank()
            assertTrue("${product.id} needs exactly one icon", hasEmoji != hasIcon)
            if (hasEmoji) assertTrue("${product.emoji} is not an exact food emoji", product.emoji in EXACT_EMOJI)
            if (hasIcon) {
                assertEquals(0, catalogIconRes("missing"))
                assertNotEquals("${product.iconName} is not a real drawable", 0, catalogIconRes(product.iconName!!))
                assertTrue(drawable(product.iconName).isFile)
            }
            assertEquals(product.id, GroceryCatalog.find(null, product.nameEn)?.id)
            assertEquals(product.id, GroceryCatalog.find(null, product.nameFr)?.id)
            assertEquals(product.id, GroceryCatalog.find(product.id, "something else")?.id)
        }
        assertEquals(products.size, products.map { it.emoji }.filterNotNull().toSet().size + products.count { it.emoji == null })
        assertEquals(products.count { it.iconName != null }, products.mapNotNull { it.iconName }.toSet().size)
        assertEquals(products.map { normalizeProductName(it.nameEn) }.toSet().size, products.size)
        assertEquals(products.map { normalizeProductName(it.nameFr) }.toSet().size, products.size)
    }

    @Test
    fun namesResolveToTheSpecificProduct() {
        assertEquals("leek", GroceryCatalog.find(null, "poireau")?.id)
        assertEquals("zucchini", GroceryCatalog.find(null, "courgette")?.id)
        assertEquals("creme-fraiche", GroceryCatalog.find(null, "crème fraîche")?.id)
        assertEquals("yogurt", GroceryCatalog.find(null, "yaourt")?.id)
        assertEquals("flour", GroceryCatalog.find(null, "farine")?.id)
        assertEquals("eggs", GroceryCatalog.find(null, "œufs")?.id)
        assertEquals("chorizo", GroceryCatalog.find(null, "Chorizo")?.id)
        assertEquals("celery", GroceryCatalog.find(null, "céleri")?.id)
        assertNotEquals("apple-juice", GroceryCatalog.find(null, "apple")?.id)
        assertNotEquals("cream", GroceryCatalog.find(null, "crème fraîche")?.id)
        assertNotNull(GroceryCatalog.find(null, "pommes de terre"))
        assertEquals("potato", GroceryCatalog.find(null, "pommes de terre")?.id)
    }

    private fun drawable(iconName: String): File {
        val relative = "src/main/res/drawable/$iconName.xml"
        return listOf(File(relative), File("app/$relative")).firstOrNull { it.isFile } ?: File(relative)
    }

    private companion object {
        val EXACT_EMOJI = setOf(
            "🍎", "🍏", "🍌", "🍊", "🍋", "🍐", "🍑", "🍒", "🍓", "🍇", "🍉", "🍈", "🍍", "🥭", "🥝", "🥥", "🫐", "🥑",
            "🥕", "🍅", "🥔", "🧅", "🧄", "🥦", "🥒", "🫑", "🍆", "🌽", "🍄", "🥬", "🌶️",
            "🥛", "🧈", "🧀", "🥚", "🍗", "🥩", "🥓", "🦐",
            "🍞", "🥖", "🥐", "🥯", "🍚", "🍝", "🍯", "🧂", "🥜", "🍫", "🍪", "🫒",
            "🍨", "🍟", "🍕", "☕", "🍵", "💧", "🍷", "🍺",
        )
    }
}
