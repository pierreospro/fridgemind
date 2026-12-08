package com.gardemanger.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeFavoriteDao {
    @Query("SELECT * FROM recipe_favorites ORDER BY savedAt DESC, id DESC")
    fun observeAll(): Flow<List<RecipeFavorite>>

    @Query("SELECT * FROM recipe_favorites ORDER BY savedAt DESC, id DESC")
    suspend fun listAll(): List<RecipeFavorite>

    @Query("SELECT * FROM recipe_favorites WHERE recipeKey = :recipeKey LIMIT 1")
    suspend fun findByKey(recipeKey: String): RecipeFavorite?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RecipeFavorite): Long

    @Query("DELETE FROM recipe_favorites WHERE recipeKey = :recipeKey")
    suspend fun deleteByKey(recipeKey: String)
}
