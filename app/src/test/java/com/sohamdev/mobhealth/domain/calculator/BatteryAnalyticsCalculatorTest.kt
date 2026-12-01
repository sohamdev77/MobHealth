package com.sohamdev.mobhealth.domain.calculator

import com.sohamdev.mobhealth.domain.model.BatteryReading
import com.sohamdev.mobhealth.domain.model.ChargingSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryAnalyticsCalculatorTest {

    @Test
    fun `summarize returns null rates when history is insufficient`() {
        val summary = BatteryAnalyticsCalculator.summarize(
            readings = listOf(
                BatteryReading(1_000L, 80, 30f, 4000, false, ChargingSource.NONE, null)
            ),
            currentLevelPercent = 80,
            isCurrentlyCharging = false
        )
        assertFalse(summary.hasSufficientHistory)
        assertNull(summary.dischargeRatePercentPerHour)
        assertNull(summary.chargingSpeedPercentPerHour)
        assertNull(summary.estimatedRemainingDischargeHours)
    }

    @Test
    fun `summarize computes discharge rate and remaining hours accurately`() {
        val t0 = 0L
        val t1 = 3_600_000L // 1 hour later
        val readings = listOf(
            BatteryReading(t0, 80, 30f, 4000, false, ChargingSource.NONE, -400_000),
            BatteryReading(t1, 70, 32f, 3950, false, ChargingSource.NONE, -400_000)
        )
        val summary = BatteryAnalyticsCalculator.summarize(
            readings = readings,
            currentLevelPercent = 70,
            isCurrentlyCharging = false
        )
        assertTrue(summary.hasSufficientHistory)
        assertEquals(10.0f, summary.dischargeRatePercentPerHour!!, 0.05f)
        assertEquals(7.0f, summary.estimatedRemainingDischargeHours!!, 0.05f)
        assertEquals(30f, summary.minTempCelsius!!, 0.01f)
        assertEquals(32f, summary.maxTempCelsius!!, 0.01f)
    }

    @Test
    fun `summarize extracts charging sessions and charging speed`() {
        val readings = listOf(
            BatteryReading(0L, 40, 29f, 3800, true, ChargingSource.AC, 1_500_000),
            BatteryReading(1_800_000L, 65, 34f, 4100, true, ChargingSource.AC, 1_400_000), // +25% in 0.5h = 50%/hr
            BatteryReading(2_400_000L, 64, 31f, 4050, false, ChargingSource.NONE, -300_000)
        )
        val summary = BatteryAnalyticsCalculator.summarize(
            readings = readings,
            currentLevelPercent = 64,
            isCurrentlyCharging = false
        )
        assertNotNull(summary.chargingSpeedPercentPerHour)
        assertEquals(50.0f, summary.chargingSpeedPercentPerHour!!, 0.1f)
        assertEquals(1, summary.chargingSessions.size)
        val session = summary.chargingSessions.first()
        assertEquals(40, session.startLevel)
        assertEquals(65, session.endLevel)
        assertFalse(session.isOngoing)
        assertEquals(34f, session.peakTempCelsius!!, 0.01f)
    }
}

