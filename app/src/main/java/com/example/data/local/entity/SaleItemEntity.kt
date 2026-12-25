package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sale_items")
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val customerId: Long,
    val customerName: String,
    val itemName: String,
    val itemPrice: Double = 0.0,
    val year: Int,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val isAm: Boolean = true,
    val status: String = "NONE", // ITEM_RETURNED, PAYMENT_RECEIVED, ISSUE_PROBLEM, NOT_FOUND, PENDING_FIFTH, DID_NOT_WORK
    val statusActive: Boolean = false,
    val details: String = "",
    val createdTimestamp: Long = System.currentTimeMillis()
)
