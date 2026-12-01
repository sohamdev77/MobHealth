package com.mobhealth.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mobhealth.app.data.model.AppSettings
import com.mobhealth.app.data.model.BatteryHistorySample
import com.mobhealth.app.data.model.BatterySnapshot
import com.mobhealth.app.data.model.ChargingSessionRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mobhealth_store")

class MobHealthRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val CHARGING_NOTIFICATIONS = booleanPreferencesKey("charging_notifications")
        val LOW_BATTERY_ALERT = booleanPreferencesKey("low_battery_alert")
        val LOW_BATTERY_THRESHOLD = intPreferencesKey("low_battery_threshold")
        val HIGH_TEMP_ALERT = booleanPreferencesKey("high_temp_alert")
        val HIGH_TEMP_THRESHOLD = floatPreferencesKey("high_temp_threshold")
        val BACKGROUND_MONITORING = booleanPreferencesKey("background_monitoring")
        val MONITORING_INTERVAL_MIN = intPreferencesKey("monitoring_interval_min")
        val BATTERY_HISTORY_JSON = stringPreferencesKey("battery_history_json")
        val CHARGING_SESSIONS_JSON = stringPreferencesKey("charging_sessions_json")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            chargingNotificationsEnabled = prefs[Keys.CHARGING_NOTIFICATIONS] ?: false,
            lowBatteryAlertEnabled = prefs[Keys.LOW_BATTERY_ALERT] ?: true,
            lowBatteryThreshold = prefs[Keys.LOW_BATTERY_THRESHOLD] ?: 20,
            highTempAlertEnabled = prefs[Keys.HIGH_TEMP_ALERT] ?: true,
            highTempThresholdCelsius = prefs[Keys.HIGH_TEMP_THRESHOLD] ?: 42.0f,
            backgroundMonitoringEnabled = prefs[Keys.BACKGROUND_MONITORING] ?: true,
            monitoringIntervalMinutes = prefs[Keys.MONITORING_INTERVAL_MIN] ?: 15
        )
    }

    val historySamplesFlow: Flow<List<BatteryHistorySample>> = context.dataStore.data.map { prefs ->
        decodeList(prefs[Keys.BATTERY_HISTORY_JSON])
    }

    val chargingSessionsFlow: Flow<List<ChargingSessionRecord>> = context.dataStore.data.map { prefs ->
        decodeList(prefs[Keys.CHARGING_SESSIONS_JSON])
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val current = settingsFlow.first()
        val updated = transform(current)
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = updated.darkTheme
            prefs[Keys.CHARGING_NOTIFICATIONS] = updated.chargingNotificationsEnabled
            prefs[Keys.LOW_BATTERY_ALERT] = updated.lowBatteryAlertEnabled
            prefs[Keys.LOW_BATTERY_THRESHOLD] = updated.lowBatteryThreshold
            prefs[Keys.HIGH_TEMP_ALERT] = updated.highTempAlertEnabled
            prefs[Keys.HIGH_TEMP_THRESHOLD] = updated.highTempThresholdCelsius
            prefs[Keys.BACKGROUND_MONITORING] = updated.backgroundMonitoringEnabled
            prefs[Keys.MONITORING_INTERVAL_MIN] = updated.monitoringIntervalMinutes
        }
    }

    suspend fun recordBatterySnapshot(snapshot: BatterySnapshot, minSampleGapMillis: Long = 60_000L) {
        context.dataStore.edit { prefs ->
            val currentSamples = decodeList<BatteryHistorySample>(prefs[Keys.BATTERY_HISTORY_JSON]).toMutableList()
            val last = currentSamples.lastOrNull()

            val shouldAppendSample = last == null ||
                (snapshot.timestampMillis - last.timestampMillis) >= minSampleGapMillis ||
                last.levelPercent != snapshot.levelPercent ||
                last.isCharging != snapshot.isCharging

            if (shouldAppendSample) {
                currentSamples.add(
                    BatteryHistorySample(
                        timestampMillis = snapshot.timestampMillis,
                        levelPercent = snapshot.levelPercent,
                        temperatureCelsius = snapshot.temperatureCelsius,
                        voltageMv = snapshot.voltageMv,
                        isCharging = snapshot.isCharging,
                        chargingSource = snapshot.chargingSource.name,
                        currentMicroAmps = snapshot.currentNowMicroAmps
                    )
                )
                val trimmed = if (currentSamples.size > 500) {
                    currentSamples.takeLast(500)
                } else {
                    currentSamples
                }
                prefs[Keys.BATTERY_HISTORY_JSON] = json.encodeToString(trimmed)
            }

            // Update charging sessions
            val sessions = decodeList<ChargingSessionRecord>(prefs[Keys.CHARGING_SESSIONS_JSON]).toMutableList()
            val activeIndex = sessions.indexOfLast { it.isActive }

            if (snapshot.isCharging) {
                if (activeIndex >= 0) {
                    val active = sessions[activeIndex]
                    val peakTemp = listOfNotNull(active.peakTempCelsius, snapshot.temperatureCelsius).maxOrNull()
                    val avgVolt = when {
                        active.averageVoltageMv != null && snapshot.voltageMv != null ->
                            (active.averageVoltageMv + snapshot.voltageMv) / 2
                        else -> snapshot.voltageMv ?: active.averageVoltageMv
                    }
                    sessions[activeIndex] = active.copy(
                        endLevel = snapshot.levelPercent,
                        source = snapshot.chargingSource.label,
                        peakTempCelsius = peakTemp,
                        averageVoltageMv = avgVolt
                    )
                } else {
                    sessions.add(
                        ChargingSessionRecord(
                            id = UUID.randomUUID().toString(),
                            startTimeMillis = snapshot.timestampMillis,
                            endTimeMillis = null,
                            startLevel = snapshot.levelPercent,
                            endLevel = snapshot.levelPercent,
                            source = snapshot.chargingSource.label,
                            peakTempCelsius = snapshot.temperatureCelsius,
                            averageVoltageMv = snapshot.voltageMv,
                            isActive = true
                        )
                    )
                }
            } else if (activeIndex >= 0) {
                val active = sessions[activeIndex]
                sessions[activeIndex] = active.copy(
                    endTimeMillis = snapshot.timestampMillis,
                    endLevel = snapshot.levelPercent,
                    isActive = false
                )
            }

            val trimmedSessions = if (sessions.size > 100) sessions.takeLast(100) else sessions
            prefs[Keys.CHARGING_SESSIONS_JSON] = json.encodeToString(trimmedSessions)
        }
    }

    suspend fun clearHistory() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.BATTERY_HISTORY_JSON)
            prefs.remove(Keys.CHARGING_SESSIONS_JSON)
        }
    }

    private inline fun <reified T> decodeList(raw: String?): List<T> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<T>>(raw) }.getOrDefault(emptyList())
    }
}
