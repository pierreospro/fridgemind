package com.gardemanger.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_items")
data class ShoppingItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: String = "",
    val isChecked: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val catalogProductId: String? = null,
)
