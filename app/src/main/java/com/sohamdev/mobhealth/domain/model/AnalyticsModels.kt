package com.sohamdev.mobhealth.domain.model

data class BatteryReading(
    val timestampMs: Long,
    val levelPercent: Int,
    val temperatureCelsius: Float?,
    val voltageMillivolts: Int?,
    val isCharging: Boolean,
    val chargingSource: ChargingSource,
    val currentNowMicroAmps: Int?
)

data class ChargingSession(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val startLevel: Int,
    val endLevel: Int,
    val source: ChargingSource,
    val peakTempCelsius: Float?,
    val isOngoing: Boolean
) {
    val durationMs: Long get() = (endTimeMs - startTimeMs).coerceAtLeast(0L)
    val levelGained: Int get() = (endLevel - startLevel).coerceAtLeast(0)
}

data class AnalyticsSummary(
    val readings: List<BatteryReading>,
    val chargingSessions: List<ChargingSession>,
    val dischargeRatePercentPerHour: Float?,
    val chargingSpeedPercentPerHour: Float?,
    val estimatedRemainingDischargeHours: Float?,
    val minTempCelsius: Float?,
    val maxTempCelsius: Float?,
    val avgTempCelsius: Float?,
    val activeChargingSession: ChargingSession?
) {
    val hasSufficientHistory: Boolean
        get() = readings.size >= 2
}

enum class DiagnosticStatus {
    OPTIMAL,
    ATTENTION,
    WARNING
}

data class DiagnosticCheckItem(
    val title: String,
    val value: String,
    val status: DiagnosticStatus,
    val detail: String
)

data class DiagnosticScanResult(
    val overallStatus: DiagnosticStatus,
    val items: List<DiagnosticCheckItem>,
    val scannedAtMs: Long
)

data class AppSettings(
    val isDarkTheme: Boolean = true,
    val chargingNotificationsEnabled: Boolean = false,
    val lowBatteryWarningEnabled: Boolean = true,
    val lowBatteryThreshold: Int = 20,
    val highTempWarningEnabled: Boolean = true,
    val highTempThresholdCelsius: Float = 42f
)

