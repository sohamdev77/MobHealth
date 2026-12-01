package com.sohamdev.mobhealth.data.source

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sohamdev.mobhealth.domain.model.AppSettings
import com.sohamdev.mobhealth.domain.model.BatteryReading
import com.sohamdev.mobhealth.domain.model.ChargingSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.mobHealthDataStore: DataStore<Preferences> by preferencesDataStore(name = "mobhealth_prefs")

class HistoryDataStore(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val CHARGING_NOTIFICATIONS = booleanPreferencesKey("charging_notifications")
        val LOW_BATTERY_WARNING = booleanPreferencesKey("low_battery_warning")
        val LOW_BATTERY_THRESHOLD = intPreferencesKey("low_battery_threshold")
        val HIGH_TEMP_WARNING = booleanPreferencesKey("high_temp_warning")
        val HIGH_TEMP_THRESHOLD = floatPreferencesKey("high_temp_threshold")
        val BATTERY_HISTORY_JSON = stringPreferencesKey("battery_history_json")
    }

    val settingsFlow: Flow<AppSettings> = context.mobHealthDataStore.data.map { prefs ->
        AppSettings(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            chargingNotificationsEnabled = prefs[Keys.CHARGING_NOTIFICATIONS] ?: false,
            lowBatteryWarningEnabled = prefs[Keys.LOW_BATTERY_WARNING] ?: true,
            lowBatteryThreshold = prefs[Keys.LOW_BATTERY_THRESHOLD] ?: 20,
            highTempWarningEnabled = prefs[Keys.HIGH_TEMP_WARNING] ?: true,
            highTempThresholdCelsius = prefs[Keys.HIGH_TEMP_THRESHOLD] ?: 42f
        )
    }

    val readingsFlow: Flow<List<BatteryReading>> = context.mobHealthDataStore.data.map { prefs ->
        parseReadings(prefs[Keys.BATTERY_HISTORY_JSON])
    }

    suspend fun getSettingsOnce(): AppSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.mobHealthDataStore.edit { prefs ->
            val current = AppSettings(
                isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
                chargingNotificationsEnabled = prefs[Keys.CHARGING_NOTIFICATIONS] ?: false,
                lowBatteryWarningEnabled = prefs[Keys.LOW_BATTERY_WARNING] ?: true,
                lowBatteryThreshold = prefs[Keys.LOW_BATTERY_THRESHOLD] ?: 20,
                highTempWarningEnabled = prefs[Keys.HIGH_TEMP_WARNING] ?: true,
                highTempThresholdCelsius = prefs[Keys.HIGH_TEMP_THRESHOLD] ?: 42f
            )
            val updated = transform(current)
            prefs[Keys.DARK_THEME] = updated.isDarkTheme
            prefs[Keys.CHARGING_NOTIFICATIONS] = updated.chargingNotificationsEnabled
            prefs[Keys.LOW_BATTERY_WARNING] = updated.lowBatteryWarningEnabled
            prefs[Keys.LOW_BATTERY_THRESHOLD] = updated.lowBatteryThreshold
            prefs[Keys.HIGH_TEMP_WARNING] = updated.highTempWarningEnabled
            prefs[Keys.HIGH_TEMP_THRESHOLD] = updated.highTempThresholdCelsius
        }
    }

    suspend fun appendReading(reading: BatteryReading) {
        context.mobHealthDataStore.edit { prefs ->
            val existing = parseReadings(prefs[Keys.BATTERY_HISTORY_JSON]).toMutableList()
            val last = existing.lastOrNull()
            // Avoid spamming duplicate readings within 60 seconds unless level or charging state changed
            if (last != null &&
                (reading.timestampMs - last.timestampMs) < 60_000L &&
                last.levelPercent == reading.levelPercent &&
                last.isCharging == reading.isCharging
            ) {
                return@edit
            }
            existing += reading
            val trimmed = if (existing.size > MAX_STORED_READINGS) {
                existing.takeLast(MAX_STORED_READINGS)
            } else {
                existing
            }
            prefs[Keys.BATTERY_HISTORY_JSON] = serializeReadings(trimmed)
        }
    }

    suspend fun clearHistory() {
        context.mobHealthDataStore.edit { prefs ->
            prefs.remove(Keys.BATTERY_HISTORY_JSON)
        }
    }

    private fun serializeReadings(readings: List<BatteryReading>): String {
        val arr = JSONArray()
        for (r in readings) {
            val obj = JSONObject().apply {
                put("t", r.timestampMs)
                put("l", r.levelPercent)
                r.temperatureCelsius?.let { put("temp", it.toDouble()) }
                r.voltageMillivolts?.let { put("mv", it) }
                put("chg", r.isCharging)
                put("src", r.chargingSource.name)
                r.currentNowMicroAmps?.let { put("ua", it) }
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseReadings(json: String?): List<BatteryReading> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val srcName = obj.optString("src", ChargingSource.UNKNOWN.name)
                    val src = runCatching { ChargingSource.valueOf(srcName) }
                        .getOrDefault(ChargingSource.UNKNOWN)
                    add(
                        BatteryReading(
                            timestampMs = obj.getLong("t"),
                            levelPercent = obj.getInt("l"),
                            temperatureCelsius = if (obj.has("temp")) obj.getDouble("temp").toFloat() else null,
                            voltageMillivolts = if (obj.has("mv")) obj.getInt("mv") else null,
                            isCharging = obj.optBoolean("chg", false),
                            chargingSource = src,
                            currentNowMicroAmps = if (obj.has("ua")) obj.getInt("ua") else null
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val MAX_STORED_READINGS = 288
    }
}

