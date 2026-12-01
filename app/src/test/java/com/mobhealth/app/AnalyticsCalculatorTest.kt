package com.mobhealth.app

import com.mobhealth.app.data.model.BatteryHistorySample
import com.mobhealth.app.data.monitor.AnalyticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsCalculatorTest {

    @Test
    fun `summarize reports insufficient data when samples are empty or sparse`() {
        val empty = AnalyticsCalculator.summarize(emptyList(), emptyList())
        assertFalse(empty.hasSufficientData)
        assertNull(empty.dischargeRatePercentPerHour)
        assertNull(empty.chargingSpeedPercentPerHour)

        val now = 1_700_000_000_000L
        val twoSamples = listOf(
            BatteryHistorySample(now, 80, 32f, 4100, false),
            BatteryHistorySample(now + 60_000L, 79, 32.5f, 4090, false)
        )
        val sparse = AnalyticsCalculator.summarize(twoSamples, emptyList())
        assertFalse(sparse.hasSufficientData)
    }

    @Test
    fun `summarize computes discharge rate and temperature stats accurately`() {
        val t0 = 1_700_000_000_000L
        val samples = listOf(
            BatteryHistorySample(t0, 90, 30.0f, 4150, false),
            BatteryHistorySample(t0 + 30 * 60_000L, 85, 32.0f, 4100, false),
            BatteryHistorySample(t0 + 60 * 60_000L, 80, 34.0f, 4050, false)
        )

        val summary = AnalyticsCalculator.summarize(samples, emptyList())
        assertTrue(summary.hasSufficientData)
        assertNotNull(summary.dischargeRatePercentPerHour)
        assertEquals(10.0f, summary.dischargeRatePercentPerHour!!, 0.1f)
        assertEquals(30.0f, summary.minTempCelsius!!, 0.01f)
        assertEquals(34.0f, summary.maxTempCelsius!!, 0.01f)
        assertEquals(32.0f, summary.avgTempCelsius!!, 0.01f)
    }

    @Test
    fun `summarize computes charging speed accurately`() {
        val t0 = 1_700_000_000_000L
        val samples = listOf(
            BatteryHistorySample(t0, 20, 33.0f, 4000, true, "AC"),
            BatteryHistorySample(t0 + 15 * 60_000L, 35, 35.0f, 4200, true, "AC"),
            BatteryHistorySample(t0 + 30 * 60_000L, 50, 36.0f, 4250, true, "AC")
        )

        val summary = AnalyticsCalculator.summarize(samples, emptyList())
        assertTrue(summary.hasSufficientData)
        assertNotNull(summary.chargingSpeedPercentPerHour)
        assertEquals(60.0f, summary.chargingSpeedPercentPerHour!!, 0.1f)
    }
}
