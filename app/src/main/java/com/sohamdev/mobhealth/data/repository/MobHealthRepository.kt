package com.sohamdev.mobhealth.data.repository

import com.sohamdev.mobhealth.data.source.BatteryMonitor
import com.sohamdev.mobhealth.data.source.DeviceSystemMonitor
import com.sohamdev.mobhealth.data.source.HistoryDataStore
import com.sohamdev.mobhealth.domain.model.AppSettings
import com.sohamdev.mobhealth.domain.model.BatteryInfo
import com.sohamdev.mobhealth.domain.model.BatteryReading
import com.sohamdev.mobhealth.domain.model.DeviceSpecs
import com.sohamdev.mobhealth.domain.model.RamInfo
import com.sohamdev.mobhealth.domain.model.StorageInfo
import com.sohamdev.mobhealth.domain.model.ThermalInfo
import kotlinx.coroutines.flow.Flow

class MobHealthRepository(
    private val batteryMonitor: BatteryMonitor,
    private val systemMonitor: DeviceSystemMonitor,
    private val historyDataStore: HistoryDataStore
) {
    val settingsFlow: Flow<AppSettings> = historyDataStore.settingsFlow
    val readingsFlow: Flow<List<BatteryReading>> = historyDataStore.readingsFlow

    fun observeBatteryInfo(): Flow<BatteryInfo> = batteryMonitor.observeBatteryInfo()

    fun readBatterySnapshot(): BatteryInfo = batteryMonitor.readSnapshot()

    fun readDeviceSpecs(): DeviceSpecs = systemMonitor.readDeviceSpecs()

    fun readStorageInfo(): StorageInfo = systemMonitor.readStorageInfo()

    fun readRamInfo(): RamInfo = systemMonitor.readRamInfo()

    fun readThermalInfo(
        batteryTempCelsius: Float?,
        highTempThresholdCelsius: Float
    ): ThermalInfo = systemMonitor.readThermalInfo(batteryTempCelsius, highTempThresholdCelsius)

    suspend fun recordSample(info: BatteryInfo) {
        historyDataStore.appendReading(
            BatteryReading(
                timestampMs = info.timestampMs,
                levelPercent = info.levelPercent,
                temperatureCelsius = info.temperatureCelsius,
                voltageMillivolts = info.voltageMillivolts,
                isCharging = info.isCharging,
                chargingSource = info.chargingSource,
                currentNowMicroAmps = info.currentNowMicroAmps
            )
        )
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        historyDataStore.updateSettings(transform)
    }

    suspend fun clearHistory() {
        historyDataStore.clearHistory()
    }
}

