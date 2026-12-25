package com.example.data.remote.supabase

import android.content.Context
import android.content.SharedPreferences

object SupabaseConfig {
    private const val PREFS_NAME = "spin_ghar_supabase_prefs"
    private const val KEY_URL = "supabase_url"
    private const val KEY_KEY = "supabase_anon_key"
    private const val KEY_AUTO_SYNC = "supabase_auto_sync"
    private const val KEY_LAST_SYNC = "supabase_last_sync_timestamp"

    // Default Supabase project configuration
    const val DEFAULT_SUPABASE_URL = "https://sgqajgcnhaukkscjtumz.supabase.co"
    const val DEFAULT_PUBLISHABLE_KEY = "sb_publishable_RwOIVmoQZuGTJ9evyLkXIg_OsCUyEFy"
    const val DEFAULT_ANON_KEY = DEFAULT_PUBLISHABLE_KEY

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getSupabaseUrl(context: Context): String {
        return getPrefs(context).getString(KEY_URL, DEFAULT_SUPABASE_URL)?.ifBlank { DEFAULT_SUPABASE_URL } ?: DEFAULT_SUPABASE_URL
    }

    fun setSupabaseUrl(context: Context, url: String) {
        getPrefs(context).edit().putString(KEY_URL, url.trim()).apply()
    }

    fun getSupabaseKey(context: Context): String {
        return getPrefs(context).getString(KEY_KEY, DEFAULT_ANON_KEY)?.ifBlank { DEFAULT_ANON_KEY } ?: DEFAULT_ANON_KEY
    }

    fun setSupabaseKey(context: Context, key: String) {
        getPrefs(context).edit().putString(KEY_KEY, key.trim()).apply()
    }

    fun isAutoSyncEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_AUTO_SYNC, true)
    }

    fun setAutoSyncEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_SYNC, enabled).apply()
    }

    fun getLastSyncTimestamp(context: Context): Long {
        return getPrefs(context).getLong(KEY_LAST_SYNC, 0L)
    }

    fun setLastSyncTimestamp(context: Context, timestamp: Long) {
        getPrefs(context).edit().putLong(KEY_LAST_SYNC, timestamp).apply()
    }
}
