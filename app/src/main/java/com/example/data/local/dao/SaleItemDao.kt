package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.SaleItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SaleItemDao {
    @Query("SELECT * FROM sale_items ORDER BY id DESC")
    fun getAllSaleItems(): Flow<List<SaleItemEntity>>

    @Query("SELECT * FROM sale_items")
    suspend fun getAllSaleItemsList(): List<SaleItemEntity>

    @Query("SELECT * FROM sale_items WHERE customerId = :customerId ORDER BY id DESC")
    fun getSaleItemsByCustomer(customerId: Long): Flow<List<SaleItemEntity>>

    @Query("SELECT * FROM sale_items WHERE year = :year AND month = :month AND day = :day ORDER BY id DESC")
    fun getSaleItemsByDate(year: Int, month: Int, day: Int): Flow<List<SaleItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItem(item: SaleItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItems(items: List<SaleItemEntity>): List<Long>

    @Update
    suspend fun updateSaleItem(item: SaleItemEntity)

    @Delete
    suspend fun deleteSaleItem(item: SaleItemEntity)

    @Query("UPDATE sale_items SET status = :status, statusActive = :active WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, active: Boolean)

    @Query("SELECT SUM(itemPrice) FROM sale_items WHERE customerId = :customerId")
    fun getTotalSpentByCustomer(customerId: Long): Flow<Double?>

    @Query("SELECT COUNT(*) FROM sale_items")
    suspend fun getItemCount(): Int
}
