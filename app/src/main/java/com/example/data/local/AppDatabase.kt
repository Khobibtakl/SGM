package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.*
import com.example.data.local.entity.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CustomerEntity::class,
        SaleItemEntity::class,
        CashPaymentEntity::class,
        DebtRecordEntity::class,
        InventoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun saleItemDao(): SaleItemDao
    abstract fun cashPaymentDao(): CashPaymentDao
    abstract fun debtDao(): DebtDao
    abstract fun inventoryDao(): InventoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "spin_ghar_mobile.db"
                ).addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Seed initial demo data for Spin Ghar Mobile
                        INSTANCE?.let { database ->
                            scope.launch(Dispatchers.IO) {
                                populateInitialData(database)
                            }
                        }
                    }
                }).build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun populateInitialData(db: AppDatabase) {
            val c1Id = db.customerDao().insertCustomer(
                CustomerEntity(
                    name = "Ahmad Wali Hotak",
                    username = "ahmad_wali",
                    phone = "+93 78 654 3210",
                    address = "Jalalabad, Spin Ghar Plaza #12",
                    loginCode = "SGM-1001"
                )
            )
            val c2Id = db.customerDao().insertCustomer(
                CustomerEntity(
                    name = "Mohammad Ismail Niazi",
                    username = "ismail_niazi",
                    phone = "+93 70 123 4567",
                    address = "Kabul, District 4, Taimani St 3",
                    loginCode = "SGM-1002"
                )
            )
            val c3Id = db.customerDao().insertCustomer(
                CustomerEntity(
                    name = "Zmarai Shinwari",
                    username = "zmarai_s",
                    phone = "+93 77 987 6543",
                    address = "Nangarhar, Shinwar Bazar",
                    loginCode = "SGM-1003"
                )
            )

            // Seed initial sale items
            db.saleItemDao().insertSaleItem(
                SaleItemEntity(
                    customerId = c1Id,
                    customerName = "Ahmad Wali Hotak",
                    itemName = "Samsung S24 Ultra Original Display Replacement",
                    itemPrice = 14500.0,
                    year = 2026,
                    month = 8,
                    day = 22,
                    hour = 10,
                    minute = 30,
                    isAm = true,
                    status = "PAYMENT_RECEIVED",
                    statusActive = true,
                    details = "Original OLED + Frame installation"
                )
            )
            db.saleItemDao().insertSaleItem(
                SaleItemEntity(
                    customerId = c1Id,
                    customerName = "Ahmad Wali Hotak",
                    itemName = "iPhone 15 Pro Max Battery Replacement",
                    itemPrice = 3800.0,
                    year = 2026,
                    month = 8,
                    day = 22,
                    hour = 11,
                    minute = 45,
                    isAm = true,
                    status = "DID_NOT_WORK",
                    statusActive = false,
                    details = "100% Health OEM Battery"
                )
            )
            db.saleItemDao().insertSaleItem(
                SaleItemEntity(
                    customerId = c2Id,
                    customerName = "Mohammad Ismail Niazi",
                    itemName = "Redmi Note 13 Pro Charging Board & IC",
                    itemPrice = 1200.0,
                    year = 2026,
                    month = 8,
                    day = 21,
                    hour = 4,
                    minute = 15,
                    isAm = false,
                    status = "ITEM_RETURNED",
                    statusActive = true,
                    details = "Fast Charge Supported"
                )
            )

            // Seed initial cash payments
            db.cashPaymentDao().insertPayment(
                CashPaymentEntity(
                    customerId = c1Id,
                    customerName = "Ahmad Wali Hotak",
                    amount = 5000.0,
                    note = "Advance Cash Payment",
                    dateString = "2026-08-22"
                )
            )

            // Seed initial debts
            db.debtDao().insertDebt(
                DebtRecordEntity(
                    customerId = c1Id,
                    customerName = "Ahmad Wali Hotak",
                    debtAmount = 9500.0,
                    reasonDescription = "Balance for S24 Ultra Display & Labor",
                    dateString = "2026-08-22",
                    timeString = "11:00 AM",
                    isSettled = false,
                    settlementReason = ""
                )
            )
            db.debtDao().insertDebt(
                DebtRecordEntity(
                    customerId = c3Id,
                    customerName = "Zmarai Shinwari",
                    debtAmount = 4500.0,
                    reasonDescription = "Honor 90 Back Cover and Camera Glass",
                    dateString = "2026-08-20",
                    timeString = "03:30 PM",
                    isSettled = true,
                    settlementReason = "Payment Received (Cash)"
                )
            )

            // Seed inventory
            db.inventoryDao().insertInventory(
                InventoryEntity(name = "iPhone 15 Display OLED", stockQuantity = 3, minThreshold = 5, soldCount = 14, unitPrice = 12000.0)
            )
            db.inventoryDao().insertInventory(
                InventoryEntity(name = "Samsung A54 Display Module", stockQuantity = 12, minThreshold = 5, soldCount = 28, unitPrice = 3500.0)
            )
            db.inventoryDao().insertInventory(
                InventoryEntity(name = "67W Fast Charger Turbo", stockQuantity = 2, minThreshold = 6, soldCount = 45, unitPrice = 850.0)
            )
            db.inventoryDao().insertInventory(
                InventoryEntity(name = "Type-C High Speed Cable 100W", stockQuantity = 40, minThreshold = 10, soldCount = 89, unitPrice = 250.0)
            )
            db.inventoryDao().insertInventory(
                InventoryEntity(name = "Universal OCA Glue & Glass", stockQuantity = 18, minThreshold = 5, soldCount = 9, unitPrice = 400.0)
            )
        }
    }
}
