package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

private val Context.maxoDataStore: DataStore<Preferences> by preferencesDataStore(name = "maxo_preferences")

data class MaxoPreferences(
    val monthlyQuotaGb: Int = 50,
    val totalRxBytes: Long = 0L,
    val totalTxBytes: Long = 0L,
    val showLiveNotification: Boolean = true,
    val particlesEnabled: Boolean = true,
    val bypassLan: Boolean = false,
    val customDns: String = "1.1.1.1",
    val lastResetMonthKey: String = ""
) {
    val totalUsedBytes: Long get() = totalRxBytes + totalTxBytes
    val monthlyQuotaBytes: Long get() = monthlyQuotaGb.toLong() * 1024L * 1024L * 1024L
}

class PreferencesManager(private val context: Context) {
    private object Keys {
        val MONTHLY_QUOTA_GB = intPreferencesKey("monthly_quota_gb")
        val TOTAL_RX_BYTES = longPreferencesKey("total_rx_bytes")
        val TOTAL_TX_BYTES = longPreferencesKey("total_tx_bytes")
        val SHOW_LIVE_NOTIFICATION = booleanPreferencesKey("show_live_notification")
        val PARTICLES_ENABLED = booleanPreferencesKey("particles_enabled")
        val BYPASS_LAN = booleanPreferencesKey("bypass_lan")
        val CUSTOM_DNS = stringPreferencesKey("custom_dns")
        val LAST_RESET_MONTH = stringPreferencesKey("last_reset_month")
    }

    private fun currentMonthKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}"
    }

    val preferences: Flow<MaxoPreferences> = context.maxoDataStore.data.map { prefs ->
        val monthKey = currentMonthKey()
        val storedMonth = prefs[Keys.LAST_RESET_MONTH] ?: monthKey
        val shouldReset = storedMonth != monthKey
        MaxoPreferences(
            monthlyQuotaGb = prefs[Keys.MONTHLY_QUOTA_GB] ?: 50,
            totalRxBytes = if (shouldReset) 0L else (prefs[Keys.TOTAL_RX_BYTES] ?: 0L),
            totalTxBytes = if (shouldReset) 0L else (prefs[Keys.TOTAL_TX_BYTES] ?: 0L),
            showLiveNotification = prefs[Keys.SHOW_LIVE_NOTIFICATION] ?: true,
            particlesEnabled = prefs[Keys.PARTICLES_ENABLED] ?: true,
            bypassLan = prefs[Keys.BYPASS_LAN] ?: false,
            customDns = prefs[Keys.CUSTOM_DNS] ?: "1.1.1.1",
            lastResetMonthKey = storedMonth
        )
    }

    suspend fun addTrafficDelta(rxDelta: Long, txDelta: Long) {
        if (rxDelta <= 0L && txDelta <= 0L) return
        val monthKey = currentMonthKey()
        context.maxoDataStore.edit { prefs ->
            val storedMonth = prefs[Keys.LAST_RESET_MONTH] ?: monthKey
            if (storedMonth != monthKey) {
                prefs[Keys.TOTAL_RX_BYTES] = rxDelta.coerceAtLeast(0L)
                prefs[Keys.TOTAL_TX_BYTES] = txDelta.coerceAtLeast(0L)
                prefs[Keys.LAST_RESET_MONTH] = monthKey
            } else {
                prefs[Keys.TOTAL_RX_BYTES] = (prefs[Keys.TOTAL_RX_BYTES] ?: 0L) + rxDelta.coerceAtLeast(0L)
                prefs[Keys.TOTAL_TX_BYTES] = (prefs[Keys.TOTAL_TX_BYTES] ?: 0L) + txDelta.coerceAtLeast(0L)
            }
        }
    }

    suspend fun resetUsage() {
        val monthKey = currentMonthKey()
        context.maxoDataStore.edit { prefs ->
            prefs[Keys.TOTAL_RX_BYTES] = 0L
            prefs[Keys.TOTAL_TX_BYTES] = 0L
            prefs[Keys.LAST_RESET_MONTH] = monthKey
        }
    }

    suspend fun setMonthlyQuotaGb(gb: Int) {
        context.maxoDataStore.edit { prefs ->
            prefs[Keys.MONTHLY_QUOTA_GB] = gb.coerceIn(10, 500)
        }
    }

    suspend fun setShowLiveNotification(enabled: Boolean) {
        context.maxoDataStore.edit { it[Keys.SHOW_LIVE_NOTIFICATION] = enabled }
    }

    suspend fun setParticlesEnabled(enabled: Boolean) {
        context.maxoDataStore.edit { it[Keys.PARTICLES_ENABLED] = enabled }
    }

    suspend fun setBypassLan(enabled: Boolean) {
        context.maxoDataStore.edit { it[Keys.BYPASS_LAN] = enabled }
    }

    suspend fun setCustomDns(dns: String) {
        val trimmed = dns.trim()
        if (trimmed.isNotEmpty()) {
            context.maxoDataStore.edit { it[Keys.CUSTOM_DNS] = trimmed }
        }
    }
}
