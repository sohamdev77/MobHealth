package com.mobhealth.app

import com.mobhealth.app.data.model.BatteryHealthCategory
import com.mobhealth.app.data.model.BatteryHealthCode
import com.mobhealth.app.data.model.ThermalWarningLevel
import com.mobhealth.app.data.monitor.BatteryHealthEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryHealthEvaluatorTest {

    @Test
    fun `mapHealthCategory returns POOR for critical hardware fault codes`() {
        assertEquals(
            BatteryHealthCategory.POOR,
            BatteryHealthEvaluator.mapHealthCategory(BatteryHealthCode.DEAD, 95f)
        )
        assertEquals(
            BatteryHealthCategory.POOR,
            BatteryHealthEvaluator.mapHealthCategory(BatteryHealthCode.OVER_VOLTAGE, null)
        )
        assertEquals(
            BatteryHealthCategory.POOR,
            BatteryHealthEvaluator.mapHealthCategory(BatteryHealthCode.UNSPECIFIED_FAILURE, null)
        )
    }

    @Test
    fun `mapHealthCategory returns UNKNOWN when hardware status and capacity are unavailable`() {
        assertEquals(
            BatteryHealthCategory.UNKNOWN,
            BatteryHealthEvaluator.mapHealthCategory(BatteryHealthCode.UNKNOWN, null)
        )
    }

    @Test
    fun `computeHardwareHealthPercent calculates accurate ratio and guards invalid values`() {
        val percent = BatteryHealthEvaluator.computeHardwareHealthPercent(
            fullChargeCapacityMah = 4250,
            designCapacityMah = 5000
        )
        assertNotNull(percent)
        assertEquals(85.0f, percent!!, 0.01f)

        assertNull(BatteryHealthEvaluator.computeHardwareHealthPercent(null, 5000))
        assertNull(BatteryHealthEvaluator.computeHardwareHealthPercent(4000, 0))
        assertNull(BatteryHealthEvaluator.computeHardwareHealthPercent(9000, 1000))
    }

    @Test
    fun `estimateFullChargeCapacityMah computes mAh only for valid level and counter`() {
        // 2,250,000 uAh at 50% -> ~4500 mAh
        val estimated = BatteryHealthEvaluator.estimateFullChargeCapacityMah(
            chargeCounterMicroAh = 2_250_000,
            levelPercent = 50
        )
        assertEquals(4500, estimated)

        // Too low level (<15%) should return null to avoid wild extrapolation
        assertNull(BatteryHealthEvaluator.estimateFullChargeCapacityMah(200_000, 5))
        assertNull(BatteryHealthEvaluator.estimateFullChargeCapacityMah(null, 80))
    }

    @Test
    fun `estimatePowerWatts computes watts from voltage and current`() {
        // 4200 mV (4.2 V) * 2,000,000 uA (2000 mA) = 8.4 W
        val watts = BatteryHealthEvaluator.estimatePowerWatts(
            voltageMv = 4200,
            currentMicroAmps = 2_000_000
        )
        assertNotNull(watts)
        assertEquals(8.4f, watts!!, 0.01f)

        assertNull(BatteryHealthEvaluator.estimatePowerWatts(4200, Int.MIN_VALUE))
        assertNull(BatteryHealthEvaluator.estimatePowerWatts(null, 1_000_000))
    }

    @Test
    fun `evaluateThermalWarning classifies temperature thresholds accurately`() {
        assertEquals(ThermalWarningLevel.NORMAL, BatteryHealthEvaluator.evaluateThermalWarning(31.5f, 42f))
        assertEquals(ThermalWarningLevel.ELEVATED, BatteryHealthEvaluator.evaluateThermalWarning(38.0f, 42f))
        assertEquals(ThermalWarningLevel.HIGH, BatteryHealthEvaluator.evaluateThermalWarning(42.5f, 42f))
        assertEquals(ThermalWarningLevel.CRITICAL, BatteryHealthEvaluator.evaluateThermalWarning(47.5f, 42f))
        assertEquals(ThermalWarningLevel.NORMAL, BatteryHealthEvaluator.evaluateThermalWarning(null, 42f))
    }
}
