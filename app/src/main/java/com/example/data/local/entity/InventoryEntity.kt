package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inventory_items")
data class InventoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val stockQuantity: Int,
    val minThreshold: Int = 5,
    val soldCount: Int = 0,
    val unitPrice: Double = 0.0
)
