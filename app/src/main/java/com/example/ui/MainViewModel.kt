package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entity.*
import com.example.data.local.repository.ShopRepository
import com.example.data.remote.supabase.RemoteLoginResult
import com.example.data.remote.supabase.SupabaseConfig
import com.example.data.remote.supabase.SupabaseSyncManager
import com.example.data.remote.supabase.SupabaseSyncResult
import com.example.data.remote.supabase.SupabaseSyncState
import com.example.model.*
import com.example.service.NetworkMonitor
import com.example.service.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application, viewModelScope)
    private val repository = ShopRepository(db)
    private val supabaseManager = SupabaseSyncManager(application, repository)
    private val networkMonitor = NetworkMonitor(application)

    val supabaseSyncState: StateFlow<SupabaseSyncState> = supabaseManager.syncState
    val isDeviceOnline: StateFlow<Boolean> = networkMonitor.isOnline

    // App Preferences
    private val _currentLanguage = MutableStateFlow(AppLanguage.PASHTO)
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    private val _currentTheme = MutableStateFlow(AppThemeOption.BENTO_ELECTRIC_BLUE)
    val currentTheme: StateFlow<AppThemeOption> = _currentTheme.asStateFlow()

    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // Auth & Navigation
    private val _currentUser = MutableStateFlow<CurrentUser?>(null)
    val currentUser: StateFlow<CurrentUser?> = _currentUser.asStateFlow()

    private val _splashProgress = MutableStateFlow(0f)
    val splashProgress: StateFlow<Float> = _splashProgress.asStateFlow()

    private val _isSplashFinished = MutableStateFlow(false)
    val isSplashFinished: StateFlow<Boolean> = _isSplashFinished.asStateFlow()

    private val _currentTab = MutableStateFlow(0)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    private val _inAppNotification = MutableStateFlow<String?>(null)
    val inAppNotification: StateFlow<String?> = _inAppNotification.asStateFlow()

    private val _isOnlineSync = MutableStateFlow(true)
    val isOnlineSync: StateFlow<Boolean> = _isOnlineSync.asStateFlow()

    // Data streams
    val customers: StateFlow<List<CustomerEntity>> = repository.allCustomers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val saleItems: StateFlow<List<SaleItemEntity>> = repository.allSaleItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cashPayments: StateFlow<List<CashPaymentEntity>> = repository.allPayments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debts: StateFlow<List<DebtRecordEntity>> = repository.allDebts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventory: StateFlow<List<InventoryEntity>> = repository.allInventory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockInventory: StateFlow<List<InventoryEntity>> = repository.lowStockInventory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topSoldInventory: StateFlow<List<InventoryEntity>> = repository.topSoldInventory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val leastSoldInventory: StateFlow<List<InventoryEntity>> = repository.leastSoldInventory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        NotificationHelper.initNotificationChannel(application)
        startSplashProgress()

        // Auto-sync when connection is restored
        networkMonitor.setOnNetworkRestoredListener {
            if (_isOnlineSync.value) {
                viewModelScope.launch {
                    showNotification(StringsProvider.get("online_status_synced", currentLanguage.value))
                    supabaseManager.syncAllToSupabase()
                    supabaseManager.syncCustomersSilently()
                }
            }
        }

        // Silent customer credentials download on startup (Requirement 3 & 5)
        viewModelScope.launch {
            delay(1200)
            if (networkMonitor.checkInitialConnectivity() && _isOnlineSync.value) {
                supabaseManager.syncCustomersSilently()
            }
        }
    }

    private fun startSplashProgress() {
        viewModelScope.launch {
            for (i in 1..100) {
                delay(20)
                _splashProgress.value = i / 100f
            }
            delay(150)
            _isSplashFinished.value = true
        }
    }

    fun setSplashProgressManual(progress: Float) {
        _splashProgress.value = progress
        if (progress >= 0.99f) {
            _isSplashFinished.value = true
        }
    }

    fun setLanguage(language: AppLanguage) {
        _currentLanguage.value = language
    }

    fun setTheme(theme: AppThemeOption) {
        _currentTheme.value = theme
    }

    fun toggleDarkMode() {
        _isDarkMode.value = !_isDarkMode.value
    }

    fun setDarkMode(dark: Boolean) {
        _isDarkMode.value = dark
    }

    fun setTab(tab: Int) {
        _currentTab.value = tab
    }

    fun toggleSyncMode() {
        _isOnlineSync.value = !_isOnlineSync.value
        showNotification(if (_isOnlineSync.value) "Online Sync Active" else "Offline Storage Mode")
    }

    // Login operations with Dual Local & Online Supabase Verification
    suspend fun loginWithCredentials(name: String, code: String): Boolean {
        val trimmedName = name.trim()
        val trimmedCode = code.trim()

        if (trimmedCode.isEmpty()) return false

        // 1. ADMIN (مدير)
        // Code: Mushfiq556528, Name: Speen Ghar Mobile Center (or Mushfiq / Admin)
        if (trimmedCode == "Mushfiq556528") {
            _currentUser.value = CurrentUser(
                name = if (trimmedName.isNotBlank()) trimmedName else "Speen Ghar Mobile Center",
                role = UserRole.ADMIN,
                loginCode = "Mushfiq556528"
            )
            _currentTab.value = 0
            return true
        }

        // 2. ASSISTANT MANAGER (مرستيال مدير)
        // Code: SGM556528, Name: SGM (or Manager)
        if (trimmedCode == "SGM556528") {
            _currentUser.value = CurrentUser(
                name = if (trimmedName.isNotBlank()) trimmedName else "SGM",
                role = UserRole.MANAGER,
                loginCode = "SGM556528"
            )
            _currentTab.value = 0
            return true
        }

        // 3. REGISTERED CUSTOMERS (پیرودونکي) - Local Room DB Check (Instant Offline)
        val foundCustomer = customers.value.firstOrNull {
            it.loginCode.equals(trimmedCode, ignoreCase = true) ||
            (it.name.equals(trimmedName, ignoreCase = true) && it.loginCode.equals(trimmedCode, ignoreCase = true))
        }
        if (foundCustomer != null) {
            _currentUser.value = CurrentUser(
                id = foundCustomer.id,
                name = foundCustomer.name,
                role = UserRole.CUSTOMER,
                loginCode = foundCustomer.loginCode,
                phone = foundCustomer.phone
            )
            _currentTab.value = 0
            return true
        }

        // 4. Remote Supabase Database Verification (Requirement 2)
        if (isDeviceOnline.value) {
            val remoteResult = supabaseManager.verifyRemoteLogin(trimmedName, trimmedCode)
            when (remoteResult) {
                is RemoteLoginResult.Customer -> {
                    _currentUser.value = CurrentUser(
                        id = remoteResult.customer.id,
                        name = remoteResult.customer.name,
                        role = UserRole.CUSTOMER,
                        loginCode = remoteResult.customer.loginCode,
                        phone = remoteResult.customer.phone
                    )
                    _currentTab.value = 0
                    return true
                }
                is RemoteLoginResult.Staff -> {
                    _currentUser.value = CurrentUser(
                        name = remoteResult.name,
                        role = remoteResult.role,
                        loginCode = remoteResult.code
                    )
                    _currentTab.value = 0
                    return true
                }
                RemoteLoginResult.NotFound -> {
                    // fall through
                }
            }
        }

        return false
    }

    fun loginDemo(role: UserRole) {
        _currentTab.value = 0
        when (role) {
            UserRole.ADMIN -> _currentUser.value = CurrentUser(name = "Speen Ghar Mobile Center", role = UserRole.ADMIN, loginCode = "Mushfiq556528")
            UserRole.MANAGER -> _currentUser.value = CurrentUser(name = "SGM", role = UserRole.MANAGER, loginCode = "SGM556528")
            UserRole.CUSTOMER -> {
                val firstCust = customers.value.firstOrNull()
                _currentUser.value = CurrentUser(
                    id = firstCust?.id ?: 1L,
                    name = firstCust?.name ?: "Ahmad Wali Hotak",
                    role = UserRole.CUSTOMER,
                    loginCode = firstCust?.loginCode ?: "SGM-1001",
                    phone = firstCust?.phone ?: "+93 78 654 3210"
                )
            }
        }
    }

    fun logout() {
        _currentUser.value = null
        _currentTab.value = 0
    }

    // 1. Add Item & Daily List Operations
    fun addSaleItem(
        customerId: Long,
        customerName: String,
        itemName: String,
        itemPrice: Double,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        isAm: Boolean,
        details: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val item = SaleItemEntity(
                customerId = customerId,
                customerName = customerName,
                itemName = itemName,
                itemPrice = itemPrice,
                year = year,
                month = month,
                day = day,
                hour = hour,
                minute = minute,
                isAm = isAm,
                details = details
            )
            val generatedId = repository.insertSaleItem(item)
            val savedItem = item.copy(id = generatedId)

            // Auto upload to Supabase when online (Requirement 4)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.pushSaleItem(savedItem)
            }

            val timeStr = "$hour:${if (minute < 10) "0$minute" else "$minute"} ${if (isAm) "AM" else "PM"}"
            NotificationHelper.showItemAddedNotification(
                getApplication(),
                itemName,
                customerName,
                itemPrice,
                timeStr
            )
            showNotification(StringsProvider.get("item_added_success", currentLanguage.value))
        }
    }

    fun updateSaleItem(item: SaleItemEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSaleItem(item)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.pushSaleItem(item)
            }
            showNotification("Item updated successfully!")
        }
    }

    fun updateItemStatus(itemId: Long, status: ItemStatus, active: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSaleItemStatus(itemId, status.code, active)
            val item = repository.getAllSaleItemsList().firstOrNull { it.id == itemId }
            if (item != null && isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.pushSaleItem(item)
            }
            showNotification("${status.getTitle(currentLanguage.value)}: ${if (active) "Active" else "Inactive"}")
        }
    }

    fun deleteSaleItem(item: SaleItemEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSaleItem(item)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.deleteSaleItem(item.id)
            }
            showNotification("Item deleted.")
        }
    }

    // Cash Payment Deduction (نغد رسېد)
    fun recordCashPayment(
        customerId: Long,
        customerName: String,
        amount: Double,
        note: String,
        dateString: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val payment = CashPaymentEntity(
                customerId = customerId,
                customerName = customerName,
                amount = amount,
                note = note,
                dateString = dateString
            )
            val generatedId = repository.insertPayment(payment)
            val savedPayment = payment.copy(id = generatedId)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.pushPayment(savedPayment)
            }
            showNotification(StringsProvider.get("payment_added_success", currentLanguage.value))
        }
    }

    fun deletePayment(payment: CashPaymentEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePayment(payment)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.deletePayment(payment.id)
            }
            showNotification("Payment receipt deleted.")
        }
    }

    // 2. Debtors / Loans Operations
    fun addDebtRecord(
        customerName: String,
        debtAmount: Double,
        reasonDescription: String,
        dateString: String,
        timeString: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val matchedCustomerId = customers.value.firstOrNull {
                it.name.equals(customerName.trim(), ignoreCase = true)
            }?.id ?: 0L
            val debt = DebtRecordEntity(
                customerId = matchedCustomerId,
                customerName = customerName.trim(),
                debtAmount = debtAmount,
                reasonDescription = reasonDescription,
                dateString = dateString,
                timeString = timeString
            )
            val generatedId = repository.insertDebt(debt)
            val savedDebt = debt.copy(id = generatedId)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.pushDebt(savedDebt)
            }
            NotificationHelper.showDebtNotification(
                getApplication(),
                customerName,
                debtAmount,
                reasonDescription
            )
            showNotification(StringsProvider.get("debt_added_success", currentLanguage.value))
        }
    }

    fun updateDebtRecord(debt: DebtRecordEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateDebt(debt)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.pushDebt(debt)
            }
            showNotification("Debt record updated successfully!")
        }
    }

    fun updateDebtSettlement(id: Long, settled: Boolean, reason: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSettlement(id, settled, reason)
            val debt = repository.getAllDebtsList().firstOrNull { it.id == id }
            if (debt != null && isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.pushDebt(debt)
            }
        }
    }

    fun deleteDebt(debt: DebtRecordEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteDebt(debt)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.deleteDebt(debt.id)
            }
            showNotification("Debt record deleted.")
        }
    }

    // 3. Customer Management
    fun registerNewCustomer(
        name: String,
        phone: String,
        address: String,
        loginCode: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleanCode = loginCode.trim()
            val duplicate = customers.value.any { it.loginCode.equals(cleanCode, ignoreCase = true) }
            if (duplicate) {
                showNotification(StringsProvider.get("duplicate_code_error", currentLanguage.value))
                return@launch
            }
            val customer = CustomerEntity(
                name = name.trim(),
                username = name.trim().lowercase().replace(" ", "_"),
                phone = phone.trim(),
                address = address.trim(),
                loginCode = cleanCode
            )
            val generatedId = repository.insertCustomer(customer)
            val savedCustomer = customer.copy(id = generatedId)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.pushCustomer(savedCustomer)
            }
            showNotification("Customer '${customer.name}' ($cleanCode) registered!")
        }
    }

    fun updateCustomer(customer: CustomerEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateCustomer(customer)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.pushCustomer(customer)
            }
            showNotification("Customer updated successfully.")
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCustomer(customer)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.deleteCustomer(customer.id)
            }
        }
    }

    // 4. Inventory
    fun addInventoryItem(name: String, quantity: Int, minThreshold: Int, price: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            val item = InventoryEntity(
                name = name,
                stockQuantity = quantity,
                minThreshold = minThreshold,
                unitPrice = price
            )
            val generatedId = repository.insertInventory(item)
            val savedItem = item.copy(id = generatedId)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.pushInventory(savedItem)
            }
        }
    }

    fun updateInventoryItem(item: InventoryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateInventory(item)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.pushInventory(item)
            }
            showNotification("Inventory updated: ${item.name}")
        }
    }

    fun deleteInventoryItem(item: InventoryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteInventory(item)
            if (isDeviceOnline.value && _isOnlineSync.value) {
                supabaseManager.deleteInventory(item.id)
            }
            showNotification("Inventory item deleted.")
        }
    }

    // Full Backup & Restore system with Mobile Storage support
    fun createFullBackupJson(): String {
        val root = JSONObject()
        root.put("timestamp", System.currentTimeMillis())
        root.put("app", "Spin Ghar Mobile")
        root.put("theme", currentTheme.value.name)
        root.put("language", currentLanguage.value.name)
        root.put("darkMode", isDarkMode.value)

        val custArray = JSONArray()
        customers.value.forEach { c ->
            val obj = JSONObject()
            obj.put("id", c.id)
            obj.put("name", c.name)
            obj.put("username", c.username)
            obj.put("phone", c.phone)
            obj.put("address", c.address)
            obj.put("loginCode", c.loginCode)
            custArray.put(obj)
        }
        root.put("customers", custArray)

        val itemsArray = JSONArray()
        saleItems.value.forEach { s ->
            val obj = JSONObject()
            obj.put("id", s.id)
            obj.put("customerId", s.customerId)
            obj.put("customerName", s.customerName)
            obj.put("itemName", s.itemName)
            obj.put("itemPrice", s.itemPrice)
            obj.put("year", s.year)
            obj.put("month", s.month)
            obj.put("day", s.day)
            obj.put("hour", s.hour)
            obj.put("minute", s.minute)
            obj.put("isAm", s.isAm)
            obj.put("status", s.status)
            obj.put("statusActive", s.statusActive)
            obj.put("details", s.details)
            itemsArray.put(obj)
        }
        root.put("sale_items", itemsArray)

        val debtsArray = JSONArray()
        debts.value.forEach { d ->
            val obj = JSONObject()
            obj.put("id", d.id)
            obj.put("customerId", d.customerId)
            obj.put("customerName", d.customerName)
            obj.put("debtAmount", d.debtAmount)
            obj.put("reasonDescription", d.reasonDescription)
            obj.put("dateString", d.dateString)
            obj.put("timeString", d.timeString)
            obj.put("isSettled", d.isSettled)
            obj.put("settlementReason", d.settlementReason)
            debtsArray.put(obj)
        }
        root.put("debts", debtsArray)

        val paymentsArray = JSONArray()
        cashPayments.value.forEach { p ->
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("customerId", p.customerId)
            obj.put("customerName", p.customerName)
            obj.put("amount", p.amount)
            obj.put("note", p.note)
            obj.put("dateString", p.dateString)
            paymentsArray.put(obj)
        }
        root.put("cash_payments", paymentsArray)

        val invArray = JSONArray()
        inventory.value.forEach { inv ->
            val obj = JSONObject()
            obj.put("id", inv.id)
            obj.put("name", inv.name)
            obj.put("stockQuantity", inv.stockQuantity)
            obj.put("minThreshold", inv.minThreshold)
            obj.put("soldCount", inv.soldCount)
            obj.put("unitPrice", inv.unitPrice)
            invArray.put(obj)
        }
        root.put("inventory", invArray)

        return root.toString(2)
    }

    fun saveBackupToStorage(context: android.content.Context): String? {
        return try {
            val jsonContent = createFullBackupJson()
            val timeStamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
            val fileName = "SpinGharMobile_Backup_$timeStamp.json"
            
            // Write to internal/external app files directory for persistence & easy sharing
            val dir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
            if (!dir.exists()) dir.mkdirs()
            val backupFile = java.io.File(dir, fileName)
            backupFile.writeText(jsonContent)

            showNotification("Backup saved to storage: ${backupFile.name}")
            backupFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            showNotification("Backup failed: ${e.localizedMessage}")
            null
        }
    }

    fun restoreFromJson(jsonString: String): Boolean {
        return try {
            val root = JSONObject(jsonString)
            
            // Restore theme & preferences if present
            root.optString("theme", "").let { themeName ->
                if (themeName.isNotBlank()) {
                    AppThemeOption.values().firstOrNull { it.name == themeName }?.let { setTheme(it) }
                }
            }
            root.optString("language", "").let { langName ->
                if (langName.isNotBlank()) {
                    AppLanguage.values().firstOrNull { it.name == langName }?.let { setLanguage(it) }
                }
            }
            if (root.has("darkMode")) {
                setDarkMode(root.optBoolean("darkMode", true))
            }

            val custArray = root.optJSONArray("customers")
            val itemsArray = root.optJSONArray("sale_items")
            val debtsArray = root.optJSONArray("debts")
            val paymentsArray = root.optJSONArray("cash_payments")
            val invArray = root.optJSONArray("inventory")

            viewModelScope.launch(Dispatchers.IO) {
                if (custArray != null) {
                    for (i in 0 until custArray.length()) {
                        val obj = custArray.getJSONObject(i)
                        repository.insertCustomer(
                            CustomerEntity(
                                name = obj.getString("name"),
                                username = obj.optString("username", ""),
                                phone = obj.getString("phone"),
                                address = obj.getString("address"),
                                loginCode = obj.getString("loginCode")
                            )
                        )
                    }
                }
                if (itemsArray != null) {
                    for (i in 0 until itemsArray.length()) {
                        val obj = itemsArray.getJSONObject(i)
                        repository.insertSaleItem(
                            SaleItemEntity(
                                customerId = obj.optLong("customerId", 0L),
                                customerName = obj.optString("customerName", "Customer"),
                                itemName = obj.getString("itemName"),
                                itemPrice = obj.optDouble("itemPrice", 0.0),
                                year = obj.optInt("year", 2026),
                                month = obj.optInt("month", 1),
                                day = obj.optInt("day", 1),
                                hour = obj.optInt("hour", 12),
                                minute = obj.optInt("minute", 0),
                                isAm = obj.optBoolean("isAm", true),
                                status = obj.optString("status", "pending"),
                                statusActive = obj.optBoolean("statusActive", false),
                                details = obj.optString("details", "")
                            )
                        )
                    }
                }
                if (debtsArray != null) {
                    for (i in 0 until debtsArray.length()) {
                        val obj = debtsArray.getJSONObject(i)
                        repository.insertDebt(
                            DebtRecordEntity(
                                customerId = obj.optLong("customerId", 0L),
                                customerName = obj.getString("customerName"),
                                debtAmount = obj.getDouble("debtAmount"),
                                reasonDescription = obj.optString("reasonDescription", ""),
                                dateString = obj.optString("dateString", ""),
                                timeString = obj.optString("timeString", ""),
                                isSettled = obj.optBoolean("isSettled", false),
                                settlementReason = obj.optString("settlementReason", "")
                            )
                        )
                    }
                }
                if (paymentsArray != null) {
                    for (i in 0 until paymentsArray.length()) {
                        val obj = paymentsArray.getJSONObject(i)
                        repository.insertPayment(
                            CashPaymentEntity(
                                customerId = obj.optLong("customerId", 0L),
                                customerName = obj.optString("customerName", ""),
                                amount = obj.getDouble("amount"),
                                note = obj.optString("note", ""),
                                dateString = obj.optString("dateString", "")
                            )
                        )
                    }
                }
                if (invArray != null) {
                    for (i in 0 until invArray.length()) {
                        val obj = invArray.getJSONObject(i)
                        repository.insertInventory(
                            InventoryEntity(
                                name = obj.getString("name"),
                                stockQuantity = obj.optInt("stockQuantity", 0),
                                minThreshold = obj.optInt("minThreshold", 5),
                                soldCount = obj.optInt("soldCount", 0),
                                unitPrice = obj.optDouble("unitPrice", 0.0)
                            )
                        )
                    }
                }
                showNotification("Database & settings restored successfully!")
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            showNotification("Restore error: ${e.localizedMessage}")
            false
        }
    }

    // Supabase Cloud Actions
    fun syncToSupabase(onComplete: ((SupabaseSyncResult) -> Unit)? = null) {
        viewModelScope.launch {
            val result = supabaseManager.syncAllToSupabase()
            if (result.success) {
                showNotification("Cloud Sync Success: ${result.pushedCount} records synced")
            } else {
                showNotification("Sync Failed: ${result.message}")
            }
            onComplete?.invoke(result)
        }
    }

    fun syncFromSupabase(onComplete: ((SupabaseSyncResult) -> Unit)? = null) {
        viewModelScope.launch {
            val result = supabaseManager.syncAllFromSupabase()
            if (result.success) {
                showNotification("Cloud Fetch Success: ${result.pulledCount} records updated")
            } else {
                showNotification("Fetch Failed: ${result.message}")
            }
            onComplete?.invoke(result)
        }
    }

    fun testSupabaseConnection(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = supabaseManager.testSupabaseConnection()
            onResult(ok)
        }
    }

    private fun showNotification(msg: String) {
        _inAppNotification.value = msg
        viewModelScope.launch {
            delay(3500)
            if (_inAppNotification.value == msg) {
                _inAppNotification.value = null
            }
        }
    }
}
