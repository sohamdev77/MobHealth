package com.sohamdev.mobhealth.domain.calculator

import com.sohamdev.mobhealth.domain.model.BatteryHealthStatus
import com.sohamdev.mobhealth.domain.model.BatteryInfo
import com.sohamdev.mobhealth.domain.model.DiagnosticCheckItem
import com.sohamdev.mobhealth.domain.model.DiagnosticScanResult
import com.sohamdev.mobhealth.domain.model.DiagnosticStatus
import com.sohamdev.mobhealth.domain.model.RamInfo
import com.sohamdev.mobhealth.domain.model.StorageInfo
import com.sohamdev.mobhealth.domain.model.ThermalInfo

object BatteryHealthCalculator {

    /**
     * Computes Battery Health (%) = (Current Full Charge Capacity / Design Capacity) * 100
     * ONLY when both hardware-reported values are strictly positive and within plausible bounds.
     * Never fabricates a percentage from status codes.
     */
    fun computeCapacityHealthPercent(
        fullChargeCapacityMah: Int?,
        designCapacityMah: Int?
    ): Float? {
        if (fullChargeCapacityMah == null || designCapacityMah == null) return null
        if (fullChargeCapacityMah <= 0 || designCapacityMah <= 0) return null
        val ratio = (fullChargeCapacityMah.toFloat() / designCapacityMah.toFloat()) * 100f
        if (ratio <= 0f || ratio > 150f) return null
        return ratio.coerceAtMost(100f)
    }

    fun evaluateDeviceScan(
        battery: BatteryInfo,
        storage: StorageInfo,
        ram: RamInfo,
        thermal: ThermalInfo,
        lowBatteryThreshold: Int,
        scannedAtMs: Long
    ): DiagnosticScanResult {
        val items = mutableListOf<DiagnosticCheckItem>()

        // 1. Battery Hardware Health
        val batteryHealthDiag = when (battery.healthStatus) {
            BatteryHealthStatus.GOOD -> DiagnosticStatus.OPTIMAL
            BatteryHealthStatus.UNKNOWN -> DiagnosticStatus.ATTENTION
            BatteryHealthStatus.COLD,
            BatteryHealthStatus.OVERHEAT,
            BatteryHealthStatus.OVER_VOLTAGE,
            BatteryHealthStatus.UNSPECIFIED_FAILURE,
            BatteryHealthStatus.DEAD -> DiagnosticStatus.WARNING
        }
        val capText = battery.capacityHealthPercent?.let {
            " • Capacity: ${"%.1f".format(it)}%"
        } ?: ""
        items += DiagnosticCheckItem(
            title = "Battery Hardware",
            value = battery.healthStatus.label,
            status = batteryHealthDiag,
            detail = "${battery.healthStatus.description}$capText"
        )

        // 2. Battery Charge Level
        val levelDiag = when {
            battery.isCharging -> DiagnosticStatus.OPTIMAL
            battery.levelPercent <= lowBatteryThreshold -> DiagnosticStatus.WARNING
            battery.levelPercent <= lowBatteryThreshold + 10 -> DiagnosticStatus.ATTENTION
            else -> DiagnosticStatus.OPTIMAL
        }
        items += DiagnosticCheckItem(
            title = "Charge Level",
            value = "${battery.levelPercent}%",
            status = levelDiag,
            detail = if (battery.isCharging) {
                "Charging via ${battery.chargingSource.label}"
            } else if (battery.levelPercent <= lowBatteryThreshold) {
                "Below your ${lowBatteryThreshold}% low-battery threshold."
            } else {
                "Sufficient charge remaining."
            }
        )

        // 3. Thermal State
        val thermalDiag = when {
            thermal.isBatteryOverheating || thermal.deviceThermalStatus.isWarning -> DiagnosticStatus.WARNING
            thermal.batteryTempCelsius != null && thermal.batteryTempCelsius >= thermal.highTempThresholdCelsius - 4f -> DiagnosticStatus.ATTENTION
            else -> DiagnosticStatus.OPTIMAL
        }
        val tempLabel = thermal.batteryTempCelsius?.let { "${"%.1f".format(it)} °C" } ?: "Unavailable"
        items += DiagnosticCheckItem(
            title = "Thermal State",
            value = "$tempLabel (${thermal.deviceThermalStatus.label})",
            status = thermalDiag,
            detail = if (thermalDiag == DiagnosticStatus.WARNING) {
                "Elevated temperature detected. Avoid heavy load or fast charging."
            } else {
                "Operating within normal thermal limits."
            }
        )

        // 4. Storage Pressure
        val storageDiag = when {
            storage.usagePercent >= 90f -> DiagnosticStatus.WARNING
            storage.usagePercent >= 80f -> DiagnosticStatus.ATTENTION
            else -> DiagnosticStatus.OPTIMAL
        }
        items += DiagnosticCheckItem(
            title = "Internal Storage",
            value = "${"%.1f".format(storage.usagePercent)}% used",
            status = storageDiag,
            detail = if (storageDiag == DiagnosticStatus.WARNING) {
                "Low free storage may degrade system responsiveness."
            } else {
                "Healthy free space available."
            }
        )

        // 5. RAM Utilization
        val ramDiag = when {
            ram.lowMemory || ram.usagePercent >= 90f -> DiagnosticStatus.WARNING
            ram.usagePercent >= 80f -> DiagnosticStatus.ATTENTION
            else -> DiagnosticStatus.OPTIMAL
        }
        items += DiagnosticCheckItem(
            title = "Memory (RAM)",
            value = "${"%.1f".format(ram.usagePercent)}% used",
            status = ramDiag,
            detail = if (ram.lowMemory) {
                "System reports low-memory pressure."
            } else {
                "Memory allocation is within normal range."
            }
        )

        val overall = when {
            items.any { it.status == DiagnosticStatus.WARNING } -> DiagnosticStatus.WARNING
            items.any { it.status == DiagnosticStatus.ATTENTION } -> DiagnosticStatus.ATTENTION
            else -> DiagnosticStatus.OPTIMAL
        }

        return DiagnosticScanResult(
            overallStatus = overall,
            items = items,
            scannedAtMs = scannedAtMs
        )
    }
}

