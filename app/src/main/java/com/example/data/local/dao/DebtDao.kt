package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.DebtRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {
    @Query("SELECT * FROM debt_records ORDER BY id DESC")
    fun getAllDebts(): Flow<List<DebtRecordEntity>>

    @Query("SELECT * FROM debt_records")
    suspend fun getAllDebtsList(): List<DebtRecordEntity>

    @Query("SELECT * FROM debt_records WHERE customerName LIKE :name ORDER BY id DESC")
    fun getDebtsByCustomerName(name: String): Flow<List<DebtRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: DebtRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebts(debts: List<DebtRecordEntity>): List<Long>

    @Update
    suspend fun updateDebt(debt: DebtRecordEntity)

    @Delete
    suspend fun deleteDebt(debt: DebtRecordEntity)

    @Query("UPDATE debt_records SET isSettled = :settled, settlementReason = :reason WHERE id = :id")
    suspend fun updateSettlement(id: Long, settled: Boolean, reason: String)

    @Query("SELECT SUM(debtAmount) FROM debt_records WHERE isSettled = 0")
    fun getTotalUnsettledDebt(): Flow<Double?>
}
