package com.example.data.remote.supabase

import android.content.Context
import com.example.data.local.entity.*
import com.example.data.local.repository.ShopRepository
import com.example.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SupabaseSyncManager(
    private val context: Context,
    private val repository: ShopRepository
) {
    val apiService = SupabaseApiService(context)

    private val _syncState = MutableStateFlow<SupabaseSyncState>(SupabaseSyncState.Idle)
    val syncState: StateFlow<SupabaseSyncState> = _syncState.asStateFlow()

    private val cacheFileName = "customers_offline_cache.json"

    suspend fun testSupabaseConnection(): Boolean {
        return apiService.testConnection()
    }

    /**
     * Push all local Room tables to Supabase PostgREST tables.
     */
    suspend fun syncAllToSupabase(): SupabaseSyncResult = withContext(Dispatchers.IO) {
        _syncState.value = SupabaseSyncState.Syncing
        try {
            var totalPushed = 0

            // 1. Push Customers
            val customers = repository.getAllCustomersList()
            if (customers.isNotEmpty()) {
                val array = JSONArray()
                customers.forEach { array.put(SupabaseJsonMapper.customerToJson(it)) }
                apiService.upsertTable("customers", array)
                totalPushed += customers.size
            }

            // 2. Push Sale Items
            val saleItems = repository.getAllSaleItemsList()
            if (saleItems.isNotEmpty()) {
                val array = JSONArray()
                saleItems.forEach { array.put(SupabaseJsonMapper.saleItemToJson(it)) }
                apiService.upsertTable("sale_items", array)
                totalPushed += saleItems.size
            }

            // 3. Push Debts
            val debts = repository.getAllDebtsList()
            if (debts.isNotEmpty()) {
                val array = JSONArray()
                debts.forEach { array.put(SupabaseJsonMapper.debtToJson(it)) }
                apiService.upsertTable("debt_records", array)
                totalPushed += debts.size
            }

            // 4. Push Cash Payments
            val payments = repository.getAllPaymentsList()
            if (payments.isNotEmpty()) {
                val array = JSONArray()
                payments.forEach { array.put(SupabaseJsonMapper.paymentToJson(it)) }
                apiService.upsertTable("cash_payments", array)
                totalPushed += payments.size
            }

            // 5. Push Inventory
            val inventory = repository.getAllInventoryList()
            if (inventory.isNotEmpty()) {
                val array = JSONArray()
                inventory.forEach { array.put(SupabaseJsonMapper.inventoryToJson(it)) }
                apiService.upsertTable("inventory_items", array)
                totalPushed += inventory.size
            }

            val now = System.currentTimeMillis()
            SupabaseConfig.setLastSyncTimestamp(context, now)

            val result = SupabaseSyncResult(
                success = true,
                message = "Successfully synced $totalPushed records to Supabase Cloud",
                pushedCount = totalPushed,
                timestamp = now
            )
            _syncState.value = SupabaseSyncState.Success(result)
            result
        } catch (e: Exception) {
            e.printStackTrace()
            val errMsg = e.localizedMessage ?: "Unknown network error connecting to Supabase"
            _syncState.value = SupabaseSyncState.Error(errMsg)
            SupabaseSyncResult(
                success = false,
                message = errMsg
            )
        }
    }

    /**
     * Pull data from Supabase PostgREST tables into local Room DB.
     */
    suspend fun syncAllFromSupabase(): SupabaseSyncResult = withContext(Dispatchers.IO) {
        _syncState.value = SupabaseSyncState.Syncing
        try {
            var totalPulled = 0

            // 1. Pull Customers
            val custArray = apiService.fetchTable("customers")
            if (custArray != null && custArray.length() > 0) {
                val list = mutableListOf<CustomerEntity>()
                for (i in 0 until custArray.length()) {
                    list.add(SupabaseJsonMapper.jsonToCustomer(custArray.getJSONObject(i)))
                }
                repository.insertCustomers(list)
                saveCustomersToOfflineCache(list)
                totalPulled += list.size
            }

            // 2. Pull Sale Items
            val itemsArray = apiService.fetchTable("sale_items")
            if (itemsArray != null && itemsArray.length() > 0) {
                val list = mutableListOf<SaleItemEntity>()
                for (i in 0 until itemsArray.length()) {
                    list.add(SupabaseJsonMapper.jsonToSaleItem(itemsArray.getJSONObject(i)))
                }
                repository.insertSaleItems(list)
                totalPulled += list.size
            }

            // 3. Pull Debts
            val debtsArray = apiService.fetchTable("debt_records")
            if (debtsArray != null && debtsArray.length() > 0) {
                val list = mutableListOf<DebtRecordEntity>()
                for (i in 0 until debtsArray.length()) {
                    list.add(SupabaseJsonMapper.jsonToDebt(debtsArray.getJSONObject(i)))
                }
                repository.insertDebts(list)
                totalPulled += list.size
            }

            // 4. Pull Payments
            val paymentsArray = apiService.fetchTable("cash_payments")
            if (paymentsArray != null && paymentsArray.length() > 0) {
                val list = mutableListOf<CashPaymentEntity>()
                for (i in 0 until paymentsArray.length()) {
                    list.add(SupabaseJsonMapper.jsonToPayment(paymentsArray.getJSONObject(i)))
                }
                repository.insertPayments(list)
                totalPulled += list.size
            }

            // 5. Pull Inventory
            val invArray = apiService.fetchTable("inventory_items")
            if (invArray != null && invArray.length() > 0) {
                val list = mutableListOf<InventoryEntity>()
                for (i in 0 until invArray.length()) {
                    list.add(SupabaseJsonMapper.jsonToInventory(invArray.getJSONObject(i)))
                }
                repository.insertInventories(list)
                totalPulled += list.size
            }

            val now = System.currentTimeMillis()
            SupabaseConfig.setLastSyncTimestamp(context, now)

            val result = SupabaseSyncResult(
                success = true,
                message = "Successfully fetched and updated $totalPulled records from Supabase",
                pulledCount = totalPulled,
                timestamp = now
            )
            _syncState.value = SupabaseSyncState.Success(result)
            result
        } catch (e: Exception) {
            e.printStackTrace()
            val errMsg = e.localizedMessage ?: "Failed to fetch from Supabase"
            _syncState.value = SupabaseSyncState.Error(errMsg)
            SupabaseSyncResult(
                success = false,
                message = errMsg
            )
        }
    }

    /**
     * Requirement 5: Silently fetch customer records from Supabase and cache them
     * locally so that customers can log in even when completely offline.
     */
    suspend fun syncCustomersSilently(): Int = withContext(Dispatchers.IO) {
        try {
            val custArray = apiService.fetchTable("customers")
            if (custArray != null && custArray.length() > 0) {
                val list = mutableListOf<CustomerEntity>()
                for (i in 0 until custArray.length()) {
                    list.add(SupabaseJsonMapper.jsonToCustomer(custArray.getJSONObject(i)))
                }
                repository.insertCustomers(list)
                saveCustomersToOfflineCache(list)
                list.size
            } else {
                // If offline or network failed, ensure Room has cached customers from hidden file if empty
                loadCustomersFromOfflineCache()
                0
            }
        } catch (e: Exception) {
            loadCustomersFromOfflineCache()
            0
        }
    }

    private fun saveCustomersToOfflineCache(customers: List<CustomerEntity>) {
        try {
            val file = File(context.filesDir, cacheFileName)
            val array = JSONArray()
            customers.forEach { c ->
                val obj = JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("username", c.username)
                    put("phone", c.phone)
                    put("address", c.address)
                    put("loginCode", c.loginCode)
                }
                array.put(obj)
            }
            file.writeText(array.toString())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun loadCustomersFromOfflineCache() {
        try {
            val file = File(context.filesDir, cacheFileName)
            if (file.exists()) {
                val text = file.readText()
                val array = JSONArray(text)
                val list = mutableListOf<CustomerEntity>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        CustomerEntity(
                            id = obj.optLong("id", 0L),
                            name = obj.optString("name", ""),
                            username = obj.optString("username", ""),
                            phone = obj.optString("phone", ""),
                            address = obj.optString("address", ""),
                            loginCode = obj.optString("loginCode", "")
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    repository.insertCustomers(list)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Requirement 4: Real-time automatic individual push methods.
     */
    suspend fun pushSaleItem(item: SaleItemEntity) = withContext(Dispatchers.IO) {
        apiService.upsertSingle("sale_items", SupabaseJsonMapper.saleItemToJson(item))
    }

    suspend fun deleteSaleItem(id: Long) = withContext(Dispatchers.IO) {
        apiService.deleteRow("sale_items", id)
    }

    suspend fun pushPayment(payment: CashPaymentEntity) = withContext(Dispatchers.IO) {
        apiService.upsertSingle("cash_payments", SupabaseJsonMapper.paymentToJson(payment))
    }

    suspend fun deletePayment(id: Long) = withContext(Dispatchers.IO) {
        apiService.deleteRow("cash_payments", id)
    }

    suspend fun pushDebt(debt: DebtRecordEntity) = withContext(Dispatchers.IO) {
        apiService.upsertSingle("debt_records", SupabaseJsonMapper.debtToJson(debt))
    }

    suspend fun deleteDebt(id: Long) = withContext(Dispatchers.IO) {
        apiService.deleteRow("debt_records", id)
    }

    suspend fun pushCustomer(customer: CustomerEntity) = withContext(Dispatchers.IO) {
        apiService.upsertSingle("customers", SupabaseJsonMapper.customerToJson(customer))
    }

    suspend fun deleteCustomer(id: Long) = withContext(Dispatchers.IO) {
        apiService.deleteRow("customers", id)
    }

    suspend fun pushInventory(item: InventoryEntity) = withContext(Dispatchers.IO) {
        apiService.upsertSingle("inventory_items", SupabaseJsonMapper.inventoryToJson(item))
    }

    suspend fun deleteInventory(id: Long) = withContext(Dispatchers.IO) {
        apiService.deleteRow("inventory_items", id)
    }

    /**
     * Requirement 2: Live online verification for customer or staff credentials from Supabase.
     */
    suspend fun verifyRemoteLogin(name: String, code: String): RemoteLoginResult = withContext(Dispatchers.IO) {
        val trimmedCode = code.trim()
        val trimmedName = name.trim()

        // 1. Check if admin or manager in remote app_users table
        val appUserJson = apiService.findAppUserByCode(trimmedCode)
        if (appUserJson != null) {
            val userRoleStr = appUserJson.optString("role", "CUSTOMER").uppercase()
            val userName = appUserJson.optString("name", if (userRoleStr == "ADMIN") "Speen Ghar Mobile Center" else "SGM")
            val role = when (userRoleStr) {
                "ADMIN" -> UserRole.ADMIN
                "MANAGER" -> UserRole.MANAGER
                else -> UserRole.CUSTOMER
            }
            return@withContext RemoteLoginResult.Staff(name = userName, role = role, code = trimmedCode)
        }

        // 2. Check remote customers table
        val custJson = apiService.findCustomerByCode(trimmedCode)
        if (custJson != null) {
            val customer = SupabaseJsonMapper.jsonToCustomer(custJson)
            // Immediately store to local Room DB for future offline access
            repository.insertCustomer(customer)
            return@withContext RemoteLoginResult.Customer(customer)
        }

        RemoteLoginResult.NotFound
    }
}
