package com.gardemanger.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.gardemanger.app.data.FridgeDatabase
import com.gardemanger.app.recipes.GeneratedRecipe
import com.gardemanger.app.recipes.RecipeIngredient
import com.gardemanger.app.recipes.importLegacyFavorites
import com.gardemanger.app.recipes.toFavorite
import com.gardemanger.app.recipes.toRecipe
import com.gardemanger.app.recipes.toggleFavorite
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class RecipeFavoriteDaoTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        context.deleteDatabase(FILE_DB)
    }

    @Test
    fun saveListReplaceAndRemove() = runBlocking {
        val db = newMemoryDb()
        try {
            val dao = db.recipeFavoriteDao()
            val soup = recipe("Soupe")
            dao.upsert(soup.toFavorite(savedAt = 1))
            dao.upsert(soup.copy(description = "Encore").toFavorite(savedAt = 2))
            val stored = dao.listAll()
            assertEquals(1, stored.size)
            assertEquals("Encore", stored.single().toRecipe()?.description)
            assertEquals(2L, stored.single().savedAt)
            toggleFavorite(dao, soup)
            assertTrue(dao.listAll().isEmpty())
            toggleFavorite(dao, soup)
            assertEquals("Soupe", dao.listAll().single().toRecipe()?.title)
        } finally {
            db.close()
        }
    }

    @Test
    fun legacyPrefsImportDoesNotOverwriteAnExistingFavorite() = runBlocking {
        val db = newMemoryDb()
        try {
            val dao = db.recipeFavoriteDao()
            toggleFavorite(dao, recipe("Soupe").copy(description = "Déjà là"))
            importLegacyFavorites(
                """[{"title":"Soupe","description":"Ancienne","prepMinutes":1,"cookMinutes":1,"servings":1,"ingredients":[],"steps":["A"],"usesExpiringSoon":false},{"title":"Tarte","description":"Pommes","prepMinutes":10,"cookMinutes":30,"servings":4,"ingredients":[],"steps":["B"],"usesExpiringSoon":false}]""",
                dao,
            )
            val rows = dao.listAll().mapNotNull { it.toRecipe() }
            assertEquals(setOf("Soupe", "Tarte"), rows.map { it.title }.toSet())
            assertEquals("Déjà là", rows.first { it.title == "Soupe" }.description)
        } finally {
            db.close()
        }
    }

    @Test
    fun version5InstallKeepsInventoryAndPersistsFavorites() = runBlocking {
        context.deleteDatabase(FILE_DB)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(FILE_DB)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE food_items (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                name TEXT NOT NULL,
                                quantity TEXT NOT NULL,
                                category TEXT NOT NULL,
                                location TEXT NOT NULL,
                                expiryDate TEXT,
                                addedAt INTEGER NOT NULL,
                                isConsumed INTEGER NOT NULL DEFAULT 0,
                                unit TEXT NOT NULL DEFAULT 'piece',
                                imagePath TEXT
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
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
                        db.execSQL(
                            "INSERT INTO food_items (id, name, quantity, category, location, expiryDate, addedAt, isConsumed, unit, imagePath) " +
                                "VALUES (7, 'butter', '1', 'Dairy', 'Fridge', '2026-11-01', 1000, 0, 'kg', 'product_images/food_7.png')"
                        )
                        db.execSQL("INSERT INTO shopping_items (id, name, quantity, isChecked, addedAt) VALUES (3, 'flour', '1', 0, 2000)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val upgraded = openFileDb()
        try {
            val food = upgraded.foodItemDao().observeAll().first()
            assertEquals("butter", food.single().name)
            assertEquals("1", food.single().quantity)
            assertEquals("kg", food.single().unit)
            assertEquals("product_images/food_7.png", food.single().imagePath)
            assertNull(food.single().catalogProductId)
            toggleFavorite(upgraded.recipeFavoriteDao(), recipe("Gratin"))
        } finally {
            upgraded.close()
        }

        val reopened = openFileDb()
        try {
            val food = reopened.foodItemDao().observeAll().first()
            assertEquals("butter", food.single().name)
            assertNull(food.single().catalogProductId)
            assertEquals("Gratin", reopened.recipeFavoriteDao().listAll().single().toRecipe()?.title)
            val shopping = reopened.shoppingItemDao().observeAll().first()
            assertEquals("flour", shopping.single().name)
        } finally {
            reopened.close()
        }
    }

    private fun newMemoryDb(): FridgeDatabase =
        Room.inMemoryDatabaseBuilder(context, FridgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    private fun openFileDb(): FridgeDatabase =
        Room.databaseBuilder(context, FridgeDatabase::class.java, FILE_DB)
            .addMigrations(*FridgeDatabase.migrations)
            .allowMainThreadQueries()
            .build()

    private fun recipe(title: String) = GeneratedRecipe(
        title = title,
        description = "Maison",
        prepMinutes = 5,
        cookMinutes = 15,
        servings = 2,
        ingredients = listOf(RecipeIngredient("Beurre", "10", "g", true)),
        steps = listOf("Mélanger"),
        usesExpiringSoon = false,
    )

    private companion object {
        const val FILE_DB = "migrate-favorites.db"
    }
}
