package com.sohamdev.mobhealth.domain.calculator

import com.sohamdev.mobhealth.domain.model.AnalyticsSummary
import com.sohamdev.mobhealth.domain.model.BatteryReading
import com.sohamdev.mobhealth.domain.model.ChargingSession

object BatteryAnalyticsCalculator {

    private const val MIN_WINDOW_MS = 5 * 60 * 1000L // 5 minutes minimum for rate estimation
    private const val MILLIS_PER_HOUR = 3_600_000f

    fun summarize(
        readings: List<BatteryReading>,
        currentLevelPercent: Int,
        isCurrentlyCharging: Boolean
    ): AnalyticsSummary {
        val sorted = readings.sortedBy { it.timestampMs }

        val temps = sorted.mapNotNull { it.temperatureCelsius }
        val minTemp = temps.minOrNull()
        val maxTemp = temps.maxOrNull()
        val avgTemp = if (temps.isNotEmpty()) temps.average().toFloat() else null

        val dischargeRate = computeAverageRatePercentPerHour(sorted, wantCharging = false)
        val chargingSpeed = computeAverageRatePercentPerHour(sorted, wantCharging = true)

        val estimatedRemainingHours = if (!isCurrentlyCharging && dischargeRate != null && dischargeRate > 0.1f) {
            (currentLevelPercent.toFloat() / dischargeRate).coerceIn(0f, 240f)
        } else {
            null
        }

        val sessions = extractChargingSessions(sorted)
        val activeSession = sessions.lastOrNull { it.isOngoing }

        return AnalyticsSummary(
            readings = sorted,
            chargingSessions = sessions.reversed(), // newest first for UI
            dischargeRatePercentPerHour = dischargeRate,
            chargingSpeedPercentPerHour = chargingSpeed,
            estimatedRemainingDischargeHours = estimatedRemainingHours,
            minTempCelsius = minTemp,
            maxTempCelsius = maxTemp,
            avgTempCelsius = avgTemp,
            activeChargingSession = activeSession
        )
    }

    /**
     * Computes contiguous segment-weighted rate (%/hr) for either discharging or charging segments.
     * For discharging, returns positive %/hr lost.
     * For charging, returns positive %/hr gained.
     */
    internal fun computeAverageRatePercentPerHour(
        sortedReadings: List<BatteryReading>,
        wantCharging: Boolean
    ): Float? {
        if (sortedReadings.size < 2) return null

        var totalDeltaPercent = 0f
        var totalDurationMs = 0L

        for (i in 1 until sortedReadings.size) {
            val prev = sortedReadings[i - 1]
            val curr = sortedReadings[i]
            if (prev.isCharging != wantCharging || curr.isCharging != wantCharging) continue

            val dt = curr.timestampMs - prev.timestampMs
            if (dt <= 0 || dt > 12 * 3_600_000L) continue // skip huge gaps (>12h)

            val delta = if (wantCharging) {
                curr.levelPercent - prev.levelPercent
            } else {
                prev.levelPercent - curr.levelPercent
            }

            if (delta >= 0) {
                totalDeltaPercent += delta
                totalDurationMs += dt
            }
        }

        if (totalDurationMs < MIN_WINDOW_MS || totalDeltaPercent <= 0f) return null
        return (totalDeltaPercent / (totalDurationMs / MILLIS_PER_HOUR))
    }

    internal fun extractChargingSessions(sortedReadings: List<BatteryReading>): List<ChargingSession> {
        if (sortedReadings.isEmpty()) return emptyList()
        val sessions = mutableListOf<ChargingSession>()

        var sessionStart: BatteryReading? = null
        var lastCharging: BatteryReading? = null
        var peakTemp: Float? = null

        for (reading in sortedReadings) {
            if (reading.isCharging) {
                if (sessionStart == null) {
                    sessionStart = reading
                    peakTemp = reading.temperatureCelsius
                } else {
                    val temp = reading.temperatureCelsius
                    if (temp != null) {
                        peakTemp = maxOf(peakTemp ?: temp, temp)
                    }
                }
                lastCharging = reading
            } else if (sessionStart != null && lastCharging != null) {
                sessions += ChargingSession(
                    startTimeMs = sessionStart.timestampMs,
                    endTimeMs = lastCharging.timestampMs,
                    startLevel = sessionStart.levelPercent,
                    endLevel = lastCharging.levelPercent,
                    source = lastCharging.chargingSource,
                    peakTempCelsius = peakTemp,
                    isOngoing = false
                )
                sessionStart = null
                lastCharging = null
                peakTemp = null
            }
        }

        if (sessionStart != null && lastCharging != null) {
            sessions += ChargingSession(
                startTimeMs = sessionStart.timestampMs,
                endTimeMs = lastCharging.timestampMs,
                startLevel = sessionStart.levelPercent,
                endLevel = lastCharging.levelPercent,
                source = lastCharging.chargingSource,
                peakTempCelsius = peakTemp,
                isOngoing = true
            )
        }

        return sessions
    }
}

