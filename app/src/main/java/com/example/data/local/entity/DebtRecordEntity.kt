package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "debt_records")
data class DebtRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val customerId: Long = 0,
    val customerName: String,
    val debtAmount: Double,
    val reasonDescription: String,
    val dateString: String,
    val timeString: String,
    val isSettled: Boolean = false,
    val settlementReason: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
