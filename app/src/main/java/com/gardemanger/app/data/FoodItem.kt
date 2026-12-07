package com.gardemanger.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "food_items")
data class FoodItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: String = "1",
    @ColumnInfo(defaultValue = "'piece'") val unit: String = "piece",
    val category: String = "Other",
    val location: String = "Fridge",
    val expiryDate: String? = null,
    @ColumnInfo(defaultValue = "0") val isConsumed: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val imagePath: String? = null,
    val catalogProductId: String? = null,
)
