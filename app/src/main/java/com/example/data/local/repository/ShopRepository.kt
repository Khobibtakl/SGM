package com.example.data.local.repository

import com.example.data.local.AppDatabase
import com.example.data.local.entity.*
import kotlinx.coroutines.flow.Flow

class ShopRepository(private val db: AppDatabase) {

    // Customers
    val allCustomers: Flow<List<CustomerEntity>> = db.customerDao().getAllCustomers()
    suspend fun getAllCustomersList() = db.customerDao().getAllCustomersList()
    suspend fun getCustomerById(id: Long) = db.customerDao().getCustomerById(id)
    suspend fun getCustomerByLoginCode(code: String) = db.customerDao().getCustomerByLoginCode(code)
    suspend fun insertCustomer(customer: CustomerEntity) = db.customerDao().insertCustomer(customer)
    suspend fun insertCustomers(customers: List<CustomerEntity>) = db.customerDao().insertCustomers(customers)
    suspend fun updateCustomer(customer: CustomerEntity) = db.customerDao().updateCustomer(customer)
    suspend fun deleteCustomer(customer: CustomerEntity) = db.customerDao().deleteCustomer(customer)

    // Sale Items
    val allSaleItems: Flow<List<SaleItemEntity>> = db.saleItemDao().getAllSaleItems()
    suspend fun getAllSaleItemsList() = db.saleItemDao().getAllSaleItemsList()
    fun getSaleItemsByCustomer(customerId: Long) = db.saleItemDao().getSaleItemsByCustomer(customerId)
    fun getSaleItemsByDate(year: Int, month: Int, day: Int) = db.saleItemDao().getSaleItemsByDate(year, month, day)
    suspend fun insertSaleItem(item: SaleItemEntity) = db.saleItemDao().insertSaleItem(item)
    suspend fun insertSaleItems(items: List<SaleItemEntity>) = db.saleItemDao().insertSaleItems(items)
    suspend fun updateSaleItem(item: SaleItemEntity) = db.saleItemDao().updateSaleItem(item)
    suspend fun deleteSaleItem(item: SaleItemEntity) = db.saleItemDao().deleteSaleItem(item)
    suspend fun updateSaleItemStatus(id: Long, status: String, active: Boolean) =
        db.saleItemDao().updateStatus(id, status, active)
    fun getTotalSpentByCustomer(customerId: Long) = db.saleItemDao().getTotalSpentByCustomer(customerId)

    // Payments
    val allPayments: Flow<List<CashPaymentEntity>> = db.cashPaymentDao().getAllPayments()
    suspend fun getAllPaymentsList() = db.cashPaymentDao().getAllPaymentsList()
    fun getPaymentsByCustomer(customerId: Long) = db.cashPaymentDao().getPaymentsByCustomer(customerId)
    suspend fun insertPayment(payment: CashPaymentEntity) = db.cashPaymentDao().insertPayment(payment)
    suspend fun insertPayments(payments: List<CashPaymentEntity>) = db.cashPaymentDao().insertPayments(payments)
    suspend fun deletePayment(payment: CashPaymentEntity) = db.cashPaymentDao().deletePayment(payment)
    fun getTotalPaidByCustomer(customerId: Long) = db.cashPaymentDao().getTotalPaidByCustomer(customerId)

    // Debts
    val allDebts: Flow<List<DebtRecordEntity>> = db.debtDao().getAllDebts()
    suspend fun getAllDebtsList() = db.debtDao().getAllDebtsList()
    suspend fun insertDebt(debt: DebtRecordEntity) = db.debtDao().insertDebt(debt)
    suspend fun insertDebts(debts: List<DebtRecordEntity>) = db.debtDao().insertDebts(debts)
    suspend fun updateDebt(debt: DebtRecordEntity) = db.debtDao().updateDebt(debt)
    suspend fun deleteDebt(debt: DebtRecordEntity) = db.debtDao().deleteDebt(debt)
    suspend fun updateSettlement(id: Long, settled: Boolean, reason: String) =
        db.debtDao().updateSettlement(id, settled, reason)
    val totalUnsettledDebt: Flow<Double?> = db.debtDao().getTotalUnsettledDebt()

    // Inventory
    val allInventory: Flow<List<InventoryEntity>> = db.inventoryDao().getAllInventory()
    suspend fun getAllInventoryList() = db.inventoryDao().getAllInventoryList()
    val lowStockInventory: Flow<List<InventoryEntity>> = db.inventoryDao().getLowStockItems()
    val topSoldInventory: Flow<List<InventoryEntity>> = db.inventoryDao().getTopSoldItems()
    val leastSoldInventory: Flow<List<InventoryEntity>> = db.inventoryDao().getLeastSoldItems()
    suspend fun insertInventory(item: InventoryEntity) = db.inventoryDao().insertInventory(item)
    suspend fun insertInventories(items: List<InventoryEntity>) = db.inventoryDao().insertInventories(items)
    suspend fun updateInventory(item: InventoryEntity) = db.inventoryDao().updateInventory(item)
    suspend fun deleteInventory(item: InventoryEntity) = db.inventoryDao().deleteInventory(item)
}
