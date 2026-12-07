package com.gardemanger.app

import com.gardemanger.app.data.FridgeMigrations
import java.sql.DriverManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MigrationSqlTest {
    @Test
    fun version5RowsSurviveTheCatalogColumn() {
        assertEquals(7, FridgeMigrations.VERSION)
        Class.forName("org.sqlite.JDBC")
        val connection = DriverManager.getConnection("jdbc:sqlite::memory:")
        connection.use { db ->
            val statement = db.createStatement()
            statement.executeUpdate(
                """
                CREATE TABLE food_items (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    quantity TEXT NOT NULL,
                    unit TEXT NOT NULL,
                    category TEXT NOT NULL,
                    location TEXT NOT NULL,
                    expiryDate TEXT,
                    isConsumed INTEGER NOT NULL,
                    addedAt INTEGER NOT NULL,
                    imagePath TEXT
                )
                """.trimIndent()
            )
            statement.executeUpdate(
                """
                CREATE TABLE shopping_items (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    quantity TEXT NOT NULL,
                    isChecked INTEGER NOT NULL,
                    addedAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
            statement.executeUpdate(
                "INSERT INTO food_items (id, name, quantity, unit, category, location, expiryDate, isConsumed, addedAt, imagePath) " +
                    "VALUES (7, 'butter', '1', 'kg', 'Dairy', 'Fridge', '2026-11-01', 0, 1000, 'product_images/food_7.png')"
            )
            statement.executeUpdate(
                "INSERT INTO shopping_items (id, name, quantity, isChecked, addedAt) VALUES (3, 'flour', '1', 0, 2000)"
            )
            FridgeMigrations.statements5to6.forEach { statement.executeUpdate(it) }

            val food = statement.executeQuery("SELECT name, quantity, unit, category, location, expiryDate, isConsumed, imagePath, catalogProductId FROM food_items WHERE id = 7")
            assertTrueRow(food.next())
            assertEquals("butter", food.getString("name"))
            assertEquals("1", food.getString("quantity"))
            assertEquals("kg", food.getString("unit"))
            assertEquals("Dairy", food.getString("category"))
            assertEquals("Fridge", food.getString("location"))
            assertEquals("2026-11-01", food.getString("expiryDate"))
            assertEquals(0, food.getInt("isConsumed"))
            assertEquals("product_images/food_7.png", food.getString("imagePath"))
            assertNull(food.getString("catalogProductId"))
            food.close()

            val shopping = statement.executeQuery("SELECT name, isChecked, catalogProductId FROM shopping_items WHERE id = 3")
            assertTrueRow(shopping.next())
            assertEquals("flour", shopping.getString("name"))
            assertEquals(0, shopping.getInt("isChecked"))
            assertNull(shopping.getString("catalogProductId"))
            shopping.close()

            statement.executeUpdate("UPDATE food_items SET catalogProductId = 'butter', quantity = '0' WHERE id = 7")
            val updated = statement.executeQuery("SELECT quantity, catalogProductId FROM food_items WHERE id = 7")
            assertTrueRow(updated.next())
            assertEquals("0", updated.getString("quantity"))
            assertEquals("butter", updated.getString("catalogProductId"))
            updated.close()

            FridgeMigrations.statements6to7.forEach { statement.executeUpdate(it) }
            val stillThere = statement.executeQuery("SELECT name, quantity, catalogProductId FROM food_items WHERE id = 7")
            assertTrueRow(stillThere.next())
            assertEquals("butter", stillThere.getString("name"))
            assertEquals("0", stillThere.getString("quantity"))
            assertEquals("butter", stillThere.getString("catalogProductId"))
            stillThere.close()

            statement.executeUpdate(
                "INSERT INTO recipe_favorites (recipeKey, title, payload, savedAt) VALUES ('soup', 'Soup', '{\"recipes\":[]}', 30)"
            )
            try {
                statement.executeUpdate(
                    "INSERT INTO recipe_favorites (recipeKey, title, payload, savedAt) VALUES ('soup', 'Other', '{}', 40)"
                )
                org.junit.Assert.fail("favorite keys must be unique")
            } catch (_: java.sql.SQLException) {
                // unique index rejected the duplicate key
            }
            val favorite = statement.executeQuery("SELECT title, payload FROM recipe_favorites WHERE recipeKey = 'soup'")
            assertTrueRow(favorite.next())
            assertEquals("Soup", favorite.getString("title"))
            assertEquals("{\"recipes\":[]}", favorite.getString("payload"))
            favorite.close()
            val shoppingStill = statement.executeQuery("SELECT name FROM shopping_items WHERE id = 3")
            assertTrueRow(shoppingStill.next())
            assertEquals("flour", shoppingStill.getString("name"))
            shoppingStill.close()
        }
    }

    private fun assertTrueRow(value: Boolean) {
        org.junit.Assert.assertTrue(value)
    }
}
