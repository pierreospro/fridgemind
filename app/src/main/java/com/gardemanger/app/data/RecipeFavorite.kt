package com.gardemanger.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recipe_favorites",
    indices = [Index(value = ["recipeKey"], unique = true)],
)
data class RecipeFavorite(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeKey: String,
    val title: String,
    val payload: String,
    val savedAt: Long,
)
