package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.CashPaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CashPaymentDao {
    @Query("SELECT * FROM cash_payments ORDER BY timestamp DESC")
    fun getAllPayments(): Flow<List<CashPaymentEntity>>

    @Query("SELECT * FROM cash_payments")
    suspend fun getAllPaymentsList(): List<CashPaymentEntity>

    @Query("SELECT * FROM cash_payments WHERE customerId = :customerId ORDER BY timestamp DESC")
    fun getPaymentsByCustomer(customerId: Long): Flow<List<CashPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: CashPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<CashPaymentEntity>): List<Long>

    @Delete
    suspend fun deletePayment(payment: CashPaymentEntity)

    @Query("SELECT SUM(amount) FROM cash_payments WHERE customerId = :customerId")
    fun getTotalPaidByCustomer(customerId: Long): Flow<Double?>
}
