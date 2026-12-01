package com.mobhealth.app.data.model

import kotlinx.serialization.Serializable

enum class BatteryHealthCode(val label: String, val description: String) {
    GOOD("Good", "System reports normal battery operating condition."),
    OVERHEAT("Overheat", "Battery temperature exceeds safe operating thresholds."),
    DEAD("Dead", "System reports the battery is no longer functional."),
    OVER_VOLTAGE("Over Voltage", "Battery voltage exceeds safe limits."),
    UNSPECIFIED_FAILURE("Unspecified Failure", "Hardware reported an unspecified battery fault."),
    COLD("Cold", "Battery temperature is below optimal operating range."),
    UNKNOWN("Unknown", "Battery health status is not reported by hardware.")
}

enum class BatteryHealthCategory(val label: String) {
    GOOD("Good"),
    FAIR("Fair"),
    POOR("Poor"),
    UNKNOWN("Unknown")
}

enum class ChargingStatus(val label: String) {
    CHARGING("Charging"),
    DISCHARGING("Discharging"),
    FULL("Full"),
    NOT_CHARGING("Not Charging"),
    UNKNOWN("Unknown")
}

enum class ChargingSource(val label: String) {
    AC("AC Adapter"),
    USB("USB Port"),
    WIRELESS("Wireless"),
    DOCK("Dock"),
    NONE("Battery"),
    UNKNOWN("Unknown")
}

enum class DeviceThermalStatus(val label: String) {
    NONE("Normal"),
    LIGHT("Light"),
    MODERATE("Moderate"),
    SEVERE("Severe"),
    CRITICAL("Critical"),
    EMERGENCY("Emergency"),
    SHUTDOWN("Shutdown Imminent"),
    UNAVAILABLE("Unavailable (API < 29)")
}

enum class ThermalWarningLevel(val label: String) {
    NORMAL("Normal"),
    ELEVATED("Elevated"),
    HIGH("High"),
    CRITICAL("Critical")
}

data class BatterySnapshot(
    val levelPercent: Int,
    val healthCode: BatteryHealthCode,
    val healthCategory: BatteryHealthCategory,
    val temperatureCelsius: Float?,
    val voltageMv: Int?,
    val chargingStatus: ChargingStatus,
    val chargingSource: ChargingSource,
    val technology: String?,
    val currentNowMicroAmps: Int?,
    val chargeCounterMicroAh: Int?,
    val energyCounterNwh: Long?,
    val designCapacityMah: Int?,
    val estimatedFullChargeCapacityMah: Int?,
    val hardwareHealthPercent: Float?,
    val estimatedPowerWatts: Float?,
    val estimatedTimeToFullMinutes: Long?,
    val estimatedRemainingBatteryMinutes: Long?,
    val timestampMillis: Long
) {
    val isCharging: Boolean
        get() = chargingStatus == ChargingStatus.CHARGING || chargingStatus == ChargingStatus.FULL
}

data class StorageSnapshot(
    val totalBytes: Long,
    val usedBytes: Long,
    val availableBytes: Long,
    val usagePercent: Float,
    val internalPath: String,
    val appDataBytes: Long?,
    val flashWearSupported: Boolean = false
)

data class RamSnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val utilizationPercent: Float,
    val lowMemory: Boolean,
    val thresholdBytes: Long
)

data class ThermalSnapshot(
    val batteryTempCelsius: Float?,
    val deviceThermalStatus: DeviceThermalStatus,
    val thermalWarning: ThermalWarningLevel,
    val thermalHeadroom: Float?
)

data class DeviceSpecsSnapshot(
    val manufacturer: String,
    val model: String,
    val brand: String,
    val device: String,
    val hardware: String,
    val board: String,
    val androidVersion: String,
    val sdkVersion: Int,
    val buildNumber: String,
    val securityPatch: String?,
    val processorInfo: String,
    val cpuCores: Int,
    val supportedAbis: List<String>,
    val screenResolution: String,
    val screenDensityDpi: Int,
    val screenDensityBucket: String,
    val kernelVersion: String,
    val uptimeMillis: Long
)

@Serializable
data class BatteryHistorySample(
    val timestampMillis: Long,
    val levelPercent: Int,
    val temperatureCelsius: Float? = null,
    val voltageMv: Int? = null,
    val isCharging: Boolean = false,
    val chargingSource: String = "NONE",
    val currentMicroAmps: Int? = null
)

@Serializable
data class ChargingSessionRecord(
    val id: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long? = null,
    val startLevel: Int,
    val endLevel: Int,
    val source: String,
    val peakTempCelsius: Float? = null,
    val averageVoltageMv: Int? = null,
    val isActive: Boolean = true
) {
    val durationMinutes: Long
        get() = (((endTimeMillis ?: System.currentTimeMillis()) - startTimeMillis).coerceAtLeast(0L)) / 60_000L
}

data class DailyBatteryStat(
    val dayLabel: String,
    val minLevel: Int,
    val maxLevel: Int,
    val avgTempCelsius: Float?,
    val sampleCount: Int
)

data class AnalyticsSummary(
    val samples: List<BatteryHistorySample>,
    val chargingSessions: List<ChargingSessionRecord>,
    val dischargeRatePercentPerHour: Float?,
    val chargingSpeedPercentPerHour: Float?,
    val minTempCelsius: Float?,
    val maxTempCelsius: Float?,
    val avgTempCelsius: Float?,
    val dailyStats: List<DailyBatteryStat>,
    val hasSufficientData: Boolean,
    val dataSufficiencyMessage: String
)

data class AppSettings(
    val darkTheme: Boolean = true,
    val chargingNotificationsEnabled: Boolean = false,
    val lowBatteryAlertEnabled: Boolean = true,
    val lowBatteryThreshold: Int = 20,
    val highTempAlertEnabled: Boolean = true,
    val highTempThresholdCelsius: Float = 42.0f,
    val backgroundMonitoringEnabled: Boolean = true,
    val monitoringIntervalMinutes: Int = 15
)

data class DiagnosticScanResult(
    val timestampMillis: Long,
    val batteryStatus: String,
    val thermalStatus: String,
    val storageStatus: String,
    val memoryStatus: String,
    val overallSummary: String
)
