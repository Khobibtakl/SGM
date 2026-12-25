package com.example.data.remote.supabase

import com.example.data.local.entity.*
import org.json.JSONObject

data class SupabaseSyncResult(
    val success: Boolean,
    val message: String,
    val pushedCount: Int = 0,
    val pulledCount: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

sealed class SupabaseSyncState {
    object Idle : SupabaseSyncState()
    object Syncing : SupabaseSyncState()
    data class Success(val result: SupabaseSyncResult) : SupabaseSyncState()
    data class Error(val errorMessage: String) : SupabaseSyncState()
}

sealed class RemoteLoginResult {
    data class Customer(val customer: CustomerEntity) : RemoteLoginResult()
    data class Staff(val name: String, val role: com.example.model.UserRole, val code: String) : RemoteLoginResult()
    object NotFound : RemoteLoginResult()
}

// Helper conversions between Room Entities and JSON for Supabase PostgREST
object SupabaseJsonMapper {

    fun customerToJson(c: CustomerEntity): JSONObject {
        return JSONObject().apply {
            put("id", c.id)
            put("name", c.name)
            put("username", c.username)
            put("phone", c.phone)
            put("address", c.address)
            put("login_code", c.loginCode)
            put("created_at", c.createdTimestamp)
        }
    }

    fun jsonToCustomer(json: JSONObject): CustomerEntity {
        return CustomerEntity(
            id = json.optLong("id", 0L),
            name = json.optString("name", ""),
            username = json.optString("username", ""),
            phone = json.optString("phone", ""),
            address = json.optString("address", ""),
            loginCode = json.optString("login_code", json.optString("loginCode", "SGM-1001")),
            createdTimestamp = json.optLong("created_at", json.optLong("createdTimestamp", System.currentTimeMillis()))
        )
    }

    fun saleItemToJson(s: SaleItemEntity): JSONObject {
        return JSONObject().apply {
            put("id", s.id)
            put("customer_id", s.customerId)
            put("customer_name", s.customerName)
            put("item_name", s.itemName)
            put("item_price", s.itemPrice)
            put("year", s.year)
            put("month", s.month)
            put("day", s.day)
            put("hour", s.hour)
            put("minute", s.minute)
            put("is_am", s.isAm)
            put("status", s.status)
            put("status_active", s.statusActive)
            put("details", s.details)
            put("created_at", s.createdTimestamp)
        }
    }

    fun jsonToSaleItem(json: JSONObject): SaleItemEntity {
        return SaleItemEntity(
            id = json.optLong("id", 0L),
            customerId = json.optLong("customer_id", json.optLong("customerId", 0L)),
            customerName = json.optString("customer_name", json.optString("customerName", "")),
            itemName = json.optString("item_name", json.optString("itemName", "")),
            itemPrice = json.optDouble("item_price", json.optDouble("itemPrice", 0.0)),
            year = json.optInt("year", 2026),
            month = json.optInt("month", 8),
            day = json.optInt("day", 22),
            hour = json.optInt("hour", 12),
            minute = json.optInt("minute", 0),
            isAm = json.optBoolean("is_am", json.optBoolean("isAm", true)),
            status = json.optString("status", "NONE"),
            statusActive = json.optBoolean("status_active", json.optBoolean("statusActive", false)),
            details = json.optString("details", ""),
            createdTimestamp = json.optLong("created_at", json.optLong("createdTimestamp", System.currentTimeMillis()))
        )
    }

    fun debtToJson(d: DebtRecordEntity): JSONObject {
        return JSONObject().apply {
            put("id", d.id)
            put("customer_id", d.customerId)
            put("customer_name", d.customerName)
            put("debt_amount", d.debtAmount)
            put("reason_description", d.reasonDescription)
            put("date_string", d.dateString)
            put("time_string", d.timeString)
            put("is_settled", d.isSettled)
            put("settlement_reason", d.settlementReason)
            put("timestamp", d.timestamp)
        }
    }

    fun jsonToDebt(json: JSONObject): DebtRecordEntity {
        return DebtRecordEntity(
            id = json.optLong("id", 0L),
            customerId = json.optLong("customer_id", json.optLong("customerId", 0L)),
            customerName = json.optString("customer_name", json.optString("customerName", "")),
            debtAmount = json.optDouble("debt_amount", json.optDouble("debtAmount", 0.0)),
            reasonDescription = json.optString("reason_description", json.optString("reasonDescription", "")),
            dateString = json.optString("date_string", json.optString("dateString", "")),
            timeString = json.optString("time_string", json.optString("timeString", "")),
            isSettled = json.optBoolean("is_settled", json.optBoolean("isSettled", false)),
            settlementReason = json.optString("settlement_reason", json.optString("settlementReason", "")),
            timestamp = json.optLong("timestamp", json.optLong("created_at", System.currentTimeMillis()))
        )
    }

    fun paymentToJson(p: CashPaymentEntity): JSONObject {
        return JSONObject().apply {
            put("id", p.id)
            put("customer_id", p.customerId)
            put("customer_name", p.customerName)
            put("amount", p.amount)
            put("note", p.note)
            put("date_string", p.dateString)
            put("timestamp", p.timestamp)
        }
    }

    fun jsonToPayment(json: JSONObject): CashPaymentEntity {
        return CashPaymentEntity(
            id = json.optLong("id", 0L),
            customerId = json.optLong("customer_id", json.optLong("customerId", 0L)),
            customerName = json.optString("customer_name", json.optString("customerName", "")),
            amount = json.optDouble("amount", 0.0),
            note = json.optString("note", ""),
            dateString = json.optString("date_string", json.optString("dateString", "")),
            timestamp = json.optLong("timestamp", System.currentTimeMillis())
        )
    }

    fun inventoryToJson(i: InventoryEntity): JSONObject {
        return JSONObject().apply {
            put("id", i.id)
            put("name", i.name)
            put("stock_quantity", i.stockQuantity)
            put("min_threshold", i.minThreshold)
            put("sold_count", i.soldCount)
            put("unit_price", i.unitPrice)
        }
    }

    fun jsonToInventory(json: JSONObject): InventoryEntity {
        return InventoryEntity(
            id = json.optLong("id", 0L),
            name = json.optString("name", ""),
            stockQuantity = json.optInt("stock_quantity", json.optInt("stockQuantity", 0)),
            minThreshold = json.optInt("min_threshold", json.optInt("minThreshold", 5)),
            soldCount = json.optInt("sold_count", json.optInt("soldCount", 0)),
            unitPrice = json.optDouble("unit_price", json.optDouble("unitPrice", 0.0))
        )
    }
}
