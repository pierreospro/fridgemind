package com.gardemanger.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [FoodItem::class, ShoppingItem::class, RecipeFavorite::class],
    version = FridgeMigrations.VERSION,
    exportSchema = false,
)
abstract class FridgeDatabase : RoomDatabase() {
    abstract fun foodItemDao(): FoodItemDao
    abstract fun shoppingItemDao(): ShoppingItemDao
    abstract fun recipeFavoriteDao(): RecipeFavoriteDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS shopping_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, quantity TEXT NOT NULL, isChecked INTEGER NOT NULL, addedAt INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE food_items ADD COLUMN isConsumed INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE food_items ADD COLUMN unit TEXT NOT NULL DEFAULT 'piece'")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE food_items ADD COLUMN imagePath TEXT")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                FridgeMigrations.statements5to6.forEach { statement -> database.execSQL(statement) }
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                FridgeMigrations.statements6to7.forEach { statement -> database.execSQL(statement) }
            }
        }

        internal val migrations = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
        )

        @Volatile private var instance: FridgeDatabase? = null

        fun getInstance(context: Context): FridgeDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FridgeDatabase::class.java,
                    "fridgemind.db"
                ).addMigrations(*migrations).build().also { instance = it }
            }
    }
}
