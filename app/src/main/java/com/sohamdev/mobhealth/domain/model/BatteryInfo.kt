package com.sohamdev.mobhealth.domain.model

enum class BatteryHealthStatus(val label: String, val description: String) {
    GOOD("Good", "Battery hardware is operating within normal parameters."),
    OVERHEAT("Overheat", "Battery temperature is above safe operating limits."),
    DEAD("Dead", "Battery can no longer hold a charge and needs replacement."),
    OVER_VOLTAGE("Over Voltage", "Battery voltage exceeds safe hardware limits."),
    UNSPECIFIED_FAILURE("Failure", "System reported an unspecified battery hardware failure."),
    COLD("Cold", "Battery temperature is below optimal operating range."),
    UNKNOWN("Unknown", "System could not determine battery health status.")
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

data class BatteryInfo(
    val levelPercent: Int,
    val healthStatus: BatteryHealthStatus,
    val temperatureCelsius: Float?,
    val voltageMillivolts: Int?,
    val chargingStatus: ChargingStatus,
    val chargingSource: ChargingSource,
    val technology: String?,
    val currentNowMicroAmps: Int?,
    val chargeCounterMicroAmpHours: Int?,
    val energyCounterNanoWattHours: Long?,
    val fullChargeCapacityMah: Int?,
    val designCapacityMah: Int?,
    val capacityHealthPercent: Float?,
    val estimatedChargeTimeRemainingMs: Long?,
    val powerSaveMode: Boolean,
    val timestampMs: Long
) {
    val isCharging: Boolean
        get() = chargingStatus == ChargingStatus.CHARGING || chargingStatus == ChargingStatus.FULL

    val currentMilliamps: Float?
        get() = currentNowMicroAmps?.let { it / 1000f }

    val estimatedWatts: Float?
        get() {
            val ma = currentMilliamps ?: return null
            val mv = voltageMillivolts ?: return null
            if (mv <= 0) return null
            return kotlin.math.abs(ma) * (mv / 1000f) / 1000f
        }
}

