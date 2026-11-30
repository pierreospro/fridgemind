package com.fridgemind.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_items")
data class ShoppingItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val quantity: String = "1",
    val isChecked: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val catalogProductId: String? = null,
)
