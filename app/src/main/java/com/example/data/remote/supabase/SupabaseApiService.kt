package com.example.data.remote.supabase

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class SupabaseApiService(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun getBaseUrl(): String {
        var url = SupabaseConfig.getSupabaseUrl(context).trimEnd('/')
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://$url"
        }
        return url
    }

    private fun getHeaders(): Map<String, String> {
        val key = SupabaseConfig.getSupabaseKey(context)
        return mapOf(
            "apikey" to key,
            "Authorization" to "Bearer $key",
            "Content-Type" to "application/json",
            "Prefer" to "resolution=merge-duplicates,return=minimal"
        )
    }

    /**
     * Tests if the Supabase endpoint is reachable and credentials are valid.
     */
    suspend fun testConnection(): Boolean = withContext(Dispatchers.IO) {
        try {
            // First attempt: Check customers table
            val url = "${getBaseUrl()}/rest/v1/customers?select=count"
            val requestBuilder = Request.Builder()
                .url(url)
                .get()
            getHeaders().forEach { (k, v) -> requestBuilder.addHeader(k, v) }
            val response = client.newCall(requestBuilder.build()).execute()
            if (response.isSuccessful || response.code == 200 || response.code == 206) {
                return@withContext true
            }

            // Fallback: Check auth settings or root rest schema endpoint
            val fallbackUrl = "${getBaseUrl()}/auth/v1/settings"
            val fallbackReq = Request.Builder().url(fallbackUrl).get()
            getHeaders().forEach { (k, v) -> fallbackReq.addHeader(k, v) }
            val fallbackResp = client.newCall(fallbackReq.build()).execute()
            fallbackResp.isSuccessful || fallbackResp.code == 200
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Batch upserts records into any table.
     */
    suspend fun upsertTable(tableName: String, jsonArray: JSONArray): Boolean = withContext(Dispatchers.IO) {
        try {
            if (jsonArray.length() == 0) return@withContext true
            val url = "${getBaseUrl()}/rest/v1/$tableName"
            val body = jsonArray.toString().toRequestBody(jsonMediaType)

            val requestBuilder = Request.Builder()
                .url(url)
                .post(body)

            getHeaders().forEach { (k, v) -> requestBuilder.addHeader(k, v) }

            val response = client.newCall(requestBuilder.build()).execute()
            response.isSuccessful || response.code in 200..299
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Real-time single-row upsert for instantaneous cloud push.
     */
    suspend fun upsertSingle(tableName: String, jsonObject: JSONObject): Boolean = withContext(Dispatchers.IO) {
        try {
            val array = JSONArray().apply { put(jsonObject) }
            upsertTable(tableName, array)
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Deletes a row by ID from a table.
     */
    suspend fun deleteRow(tableName: String, id: Long): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl()}/rest/v1/$tableName?id=eq.$id"
            val requestBuilder = Request.Builder()
                .url(url)
                .delete()

            getHeaders().forEach { (k, v) -> requestBuilder.addHeader(k, v) }

            val response = client.newCall(requestBuilder.build()).execute()
            response.isSuccessful || response.code in 200..299
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Fetches all records from a table.
     */
    suspend fun fetchTable(tableName: String): JSONArray? = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl()}/rest/v1/$tableName?select=*"
            val requestBuilder = Request.Builder()
                .url(url)
                .get()

            getHeaders().forEach { (k, v) -> requestBuilder.addHeader(k, v) }

            val response = client.newCall(requestBuilder.build()).execute()
            if (response.isSuccessful) {
                val bodyStr = response.body?.string() ?: "[]"
                JSONArray(bodyStr)
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Queries Supabase remotely for a customer by their unique login code.
     */
    suspend fun findCustomerByCode(loginCode: String): JSONObject? = withContext(Dispatchers.IO) {
        try {
            val encodedCode = URLEncoder.encode(loginCode.trim(), "UTF-8")
            val url = "${getBaseUrl()}/rest/v1/customers?login_code=eq.$encodedCode&select=*"
            val requestBuilder = Request.Builder().url(url).get()
            getHeaders().forEach { (k, v) -> requestBuilder.addHeader(k, v) }

            val response = client.newCall(requestBuilder.build()).execute()
            if (response.isSuccessful) {
                val bodyStr = response.body?.string() ?: "[]"
                val arr = JSONArray(bodyStr)
                if (arr.length() > 0) arr.getJSONObject(0) else null
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Queries Supabase remotely for administrative users in app_users table.
     */
    suspend fun findAppUserByCode(loginCode: String): JSONObject? = withContext(Dispatchers.IO) {
        try {
            val encodedCode = URLEncoder.encode(loginCode.trim(), "UTF-8")
            val url = "${getBaseUrl()}/rest/v1/app_users?login_code=eq.$encodedCode&select=*"
            val requestBuilder = Request.Builder().url(url).get()
            getHeaders().forEach { (k, v) -> requestBuilder.addHeader(k, v) }

            val response = client.newCall(requestBuilder.build()).execute()
            if (response.isSuccessful) {
                val bodyStr = response.body?.string() ?: "[]"
                val arr = JSONArray(bodyStr)
                if (arr.length() > 0) arr.getJSONObject(0) else null
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
