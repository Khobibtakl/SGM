package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val username: String,
    val phone: String,
    val address: String,
    val loginCode: String, // Visible only to Admin & Manager
    val createdTimestamp: Long = System.currentTimeMillis()
)
