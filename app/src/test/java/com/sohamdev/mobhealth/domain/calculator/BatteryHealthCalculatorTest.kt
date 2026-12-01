package com.sohamdev.mobhealth.domain.calculator

import com.sohamdev.mobhealth.domain.model.BatteryHealthStatus
import com.sohamdev.mobhealth.domain.model.BatteryInfo
import com.sohamdev.mobhealth.domain.model.ChargingSource
import com.sohamdev.mobhealth.domain.model.ChargingStatus
import com.sohamdev.mobhealth.domain.model.DeviceThermalStatus
import com.sohamdev.mobhealth.domain.model.DiagnosticStatus
import com.sohamdev.mobhealth.domain.model.RamInfo
import com.sohamdev.mobhealth.domain.model.StorageInfo
import com.sohamdev.mobhealth.domain.model.ThermalInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryHealthCalculatorTest {

    @Test
    fun `computeCapacityHealthPercent returns null when either capacity is missing or invalid`() {
        assertNull(BatteryHealthCalculator.computeCapacityHealthPercent(null, 5000))
        assertNull(BatteryHealthCalculator.computeCapacityHealthPercent(4500, null))
        assertNull(BatteryHealthCalculator.computeCapacityHealthPercent(0, 5000))
        assertNull(BatteryHealthCalculator.computeCapacityHealthPercent(4500, -100))
        assertNull(BatteryHealthCalculator.computeCapacityHealthPercent(9000, 4000)) // > 150%
    }

    @Test
    fun `computeCapacityHealthPercent calculates exact percentage within bounds`() {
        val result = BatteryHealthCalculator.computeCapacityHealthPercent(4400, 5000)
        assertEquals(88.0f, result!!, 0.01f)
    }

    @Test
    fun `evaluateDeviceScan reports optimal when all metrics healthy`() {
        val scan = BatteryHealthCalculator.evaluateDeviceScan(
            battery = sampleBattery(level = 82, health = BatteryHealthStatus.GOOD),
            storage = StorageInfo(100_000L, 50_000L, 50_000L, 50f),
            ram = RamInfo(8_000L, 4_000L, 4_000L, 50f, lowMemory = false, thresholdBytes = 500L),
            thermal = ThermalInfo(31.5f, DeviceThermalStatus.NONE, 42f, isBatteryOverheating = false),
            lowBatteryThreshold = 20,
            scannedAtMs = 1_000L
        )
        assertEquals(DiagnosticStatus.OPTIMAL, scan.overallStatus)
        assertEquals(5, scan.items.size)
    }

    @Test
    fun `evaluateDeviceScan reports warning when overheating or low battery`() {
        val scan = BatteryHealthCalculator.evaluateDeviceScan(
            battery = sampleBattery(level = 12, health = BatteryHealthStatus.OVERHEAT),
            storage = StorageInfo(100_000L, 50_000L, 50_000L, 50f),
            ram = RamInfo(8_000L, 4_000L, 4_000L, 50f, lowMemory = false, thresholdBytes = 500L),
            thermal = ThermalInfo(45.0f, DeviceThermalStatus.SEVERE, 42f, isBatteryOverheating = true),
            lowBatteryThreshold = 20,
            scannedAtMs = 1_000L
        )
        assertEquals(DiagnosticStatus.WARNING, scan.overallStatus)
    }

    private fun sampleBattery(level: Int, health: BatteryHealthStatus) = BatteryInfo(
        levelPercent = level,
        healthStatus = health,
        temperatureCelsius = 31f,
        voltageMillivolts = 3900,
        chargingStatus = ChargingStatus.DISCHARGING,
        chargingSource = ChargingSource.NONE,
        technology = "Li-ion",
        currentNowMicroAmps = -350_000,
        chargeCounterMicroAmpHours = 3_500_000,
        energyCounterNanoWattHours = null,
        fullChargeCapacityMah = null,
        designCapacityMah = null,
        capacityHealthPercent = null,
        estimatedChargeTimeRemainingMs = null,
        powerSaveMode = false,
        timestampMs = 1_000L
    )
}

