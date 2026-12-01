package com.mobhealth.app.data.monitor

import com.mobhealth.app.data.model.BatteryHealthCategory
import com.mobhealth.app.data.model.BatteryHealthCode
import com.mobhealth.app.data.model.ThermalWarningLevel
import kotlin.math.abs

/**
 * Pure, transparent battery & thermal assessment logic.
 * Never invents capacity percentages when hardware interfaces do not expose them.
 */
object BatteryHealthEvaluator {

    fun mapHealthCategory(
        healthCode: BatteryHealthCode,
        hardwareHealthPercent: Float?
    ): BatteryHealthCategory {
        // If genuine hardware capacity ratio is available, use it alongside system health code.
        if (healthCode == BatteryHealthCode.DEAD ||
            healthCode == BatteryHealthCode.OVER_VOLTAGE ||
            healthCode == BatteryHealthCode.UNSPECIFIED_FAILURE
        ) {
            return BatteryHealthCategory.POOR
        }

        if (healthCode == BatteryHealthCode.OVERHEAT || healthCode == BatteryHealthCode.COLD) {
            return BatteryHealthCategory.FAIR
        }

        if (hardwareHealthPercent != null) {
            return when {
                hardwareHealthPercent >= 80f -> BatteryHealthCategory.GOOD
                hardwareHealthPercent >= 65f -> BatteryHealthCategory.FAIR
                else -> BatteryHealthCategory.POOR
            }
        }

        return when (healthCode) {
            BatteryHealthCode.GOOD -> BatteryHealthCategory.GOOD
            BatteryHealthCode.UNKNOWN -> BatteryHealthCategory.UNKNOWN
            else -> BatteryHealthCategory.FAIR
        }
    }

    /**
     * Computes Battery Health (%) = (Current Full Charge Capacity / Design Capacity) * 100
     * ONLY when both values are positive and plausible.
     */
    fun computeHardwareHealthPercent(
        fullChargeCapacityMah: Int?,
        designCapacityMah: Int?
    ): Float? {
        if (fullChargeCapacityMah == null || designCapacityMah == null) return null
        if (fullChargeCapacityMah <= 0 || designCapacityMah <= 0) return null
        val ratio = (fullChargeCapacityMah.toFloat() / designCapacityMah.toFloat()) * 100f
        // Guard against nonsensical hardware/sysfs outliers (e.g. > 115% or < 10%)
        if (ratio < 10f || ratio > 115f) return null
        return ratio.coerceAtMost(100f)
    }

    /**
     * Estimates full-charge capacity in mAh from Android's charge counter (uAh) and current level (%).
     * Clearly treated as an estimate, not an authoritative OEM full-charge capacity.
     */
    fun estimateFullChargeCapacityMah(
        chargeCounterMicroAh: Int?,
        levelPercent: Int
    ): Int? {
        if (chargeCounterMicroAh == null || chargeCounterMicroAh <= 0) return null
        if (levelPercent < 15 || levelPercent > 100) return null
        val estimatedMah = (chargeCounterMicroAh / 1000.0) / (levelPercent / 100.0)
        val rounded = estimatedMah.toInt()
        return if (rounded in 500..20_000) rounded else null
    }

    /**
     * Estimates instantaneous power in Watts from voltage (mV) and current (uA).
     */
    fun estimatePowerWatts(
        voltageMv: Int?,
        currentMicroAmps: Int?
    ): Float? {
        if (voltageMv == null || currentMicroAmps == null) return null
        if (voltageMv <= 0 || currentMicroAmps == Int.MIN_VALUE) return null
        val currentMa = abs(currentMicroAmps) / 1000f
        if (currentMa < 1f || currentMa > 25_000f) return null
        val voltageV = voltageMv / 1000f
        return (currentMa * voltageV) / 1000f
    }

    fun evaluateThermalWarning(
        batteryTempCelsius: Float?,
        highTempThreshold: Float = 42.0f
    ): ThermalWarningLevel {
        if (batteryTempCelsius == null) return ThermalWarningLevel.NORMAL
        return when {
            batteryTempCelsius >= highTempThreshold + 5f -> ThermalWarningLevel.CRITICAL
            batteryTempCelsius >= highTempThreshold -> ThermalWarningLevel.HIGH
            batteryTempCelsius >= 37.5f -> ThermalWarningLevel.ELEVATED
            else -> ThermalWarningLevel.NORMAL
        }
    }
}
