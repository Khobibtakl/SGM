package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.InventoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory_items ORDER BY stockQuantity ASC")
    fun getAllInventory(): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM inventory_items")
    suspend fun getAllInventoryList(): List<InventoryEntity>

    @Query("SELECT * FROM inventory_items WHERE stockQuantity <= minThreshold")
    fun getLowStockItems(): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM inventory_items ORDER BY soldCount DESC LIMIT 5")
    fun getTopSoldItems(): Flow<List<InventoryEntity>>

    @Query("SELECT * FROM inventory_items ORDER BY soldCount ASC LIMIT 5")
    fun getLeastSoldItems(): Flow<List<InventoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventory(item: InventoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventories(items: List<InventoryEntity>): List<Long>

    @Update
    suspend fun updateInventory(item: InventoryEntity)

    @Delete
    suspend fun deleteInventory(item: InventoryEntity)
}
