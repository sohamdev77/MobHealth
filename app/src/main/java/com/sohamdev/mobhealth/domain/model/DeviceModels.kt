package com.sohamdev.mobhealth.domain.model

data class DeviceSpecs(
    val manufacturer: String,
    val model: String,
    val device: String,
    val brand: String,
    val androidVersion: String,
    val sdkInt: Int,
    val buildNumber: String,
    val securityPatch: String,
    val hardware: String,
    val supportedAbis: List<String>,
    val cpuCoreCount: Int,
    val cpuDetails: String?,
    val kernelVersion: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val screenDensityDpi: Int,
    val screenDensityLabel: String
)

data class StorageInfo(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val usagePercent: Float
)

data class RamInfo(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val usagePercent: Float,
    val lowMemory: Boolean,
    val thresholdBytes: Long
)

enum class DeviceThermalStatus(val label: String, val isWarning: Boolean) {
    NONE("Nominal", false),
    LIGHT("Light", false),
    MODERATE("Moderate", false),
    SEVERE("Severe", true),
    CRITICAL("Critical", true),
    EMERGENCY("Emergency", true),
    SHUTDOWN("Shutdown Imminent", true),
    UNAVAILABLE("Unavailable", false)
}

data class ThermalInfo(
    val batteryTempCelsius: Float?,
    val deviceThermalStatus: DeviceThermalStatus,
    val highTempThresholdCelsius: Float,
    val isBatteryOverheating: Boolean
)

