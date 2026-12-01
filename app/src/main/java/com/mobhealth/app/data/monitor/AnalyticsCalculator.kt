package com.mobhealth.app.data.monitor

import com.mobhealth.app.data.model.AnalyticsSummary
import com.mobhealth.app.data.model.BatteryHistorySample
import com.mobhealth.app.data.model.ChargingSessionRecord
import com.mobhealth.app.data.model.DailyBatteryStat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Computes real analytics from collected battery samples and charging sessions.
 * Clearly reports when historical data is insufficient rather than fabricating trends.
 */
object AnalyticsCalculator {

    private const val MIN_SAMPLES_FOR_TRENDS = 3
    private const val MIN_SPAN_MILLIS = 5 * 60_000L // 5 minutes

    fun summarize(
        samples: List<BatteryHistorySample>,
        sessions: List<ChargingSessionRecord>
    ): AnalyticsSummary {
        val sorted = samples.sortedBy { it.timestampMillis }
        val temps = sorted.mapNotNull { it.temperatureCelsius }

        val minTemp = temps.minOrNull()
        val maxTemp = temps.maxOrNull()
        val avgTemp = if (temps.isNotEmpty()) temps.average().toFloat() else null

        val dischargeRate = computeDischargeRate(sorted)
        val chargingSpeed = computeChargingSpeed(sorted)
        val dailyStats = computeDailyStats(sorted)

        val spanMillis = if (sorted.size >= 2) {
            sorted.last().timestampMillis - sorted.first().timestampMillis
        } else {
            0L
        }

        val hasSufficientData = sorted.size >= MIN_SAMPLES_FOR_TRENDS && spanMillis >= MIN_SPAN_MILLIS
        val message = when {
            sorted.isEmpty() -> "No historical readings recorded yet. Keep MobHealth active or enable background monitoring to collect real battery trends."
            sorted.size < MIN_SAMPLES_FOR_TRENDS -> "Collected ${sorted.size} reading(s). At least $MIN_SAMPLES_FOR_TRENDS readings over 5+ minutes are needed to compute reliable discharge and charging trends."
            spanMillis < MIN_SPAN_MILLIS -> "Readings span less than 5 minutes. More time is needed for accurate rate calculations."
            else -> "Based on ${sorted.size} local readings."
        }

        return AnalyticsSummary(
            samples = sorted,
            chargingSessions = sessions.sortedByDescending { it.startTimeMillis },
            dischargeRatePercentPerHour = dischargeRate,
            chargingSpeedPercentPerHour = chargingSpeed,
            minTempCelsius = minTemp,
            maxTempCelsius = maxTemp,
            avgTempCelsius = avgTemp,
            dailyStats = dailyStats,
            hasSufficientData = hasSufficientData,
            dataSufficiencyMessage = message
        )
    }

    internal fun computeDischargeRate(sortedSamples: List<BatteryHistorySample>): Float? {
        if (sortedSamples.size < 2) return null
        var totalDrop = 0f
        var totalHours = 0f

        for (i in 1 until sortedSamples.size) {
            val prev = sortedSamples[i - 1]
            val curr = sortedSamples[i]
            if (!prev.isCharging && !curr.isCharging) {
                val dtHours = (curr.timestampMillis - prev.timestampMillis) / 3_600_000f
                val drop = prev.levelPercent - curr.levelPercent
                if (dtHours > 0f && drop >= 0) {
                    totalDrop += drop
                    totalHours += dtHours
                }
            }
        }

        if (totalHours < (5f / 60f) || totalDrop <= 0f) return null
        return (totalDrop / totalHours).coerceIn(0.1f, 100f)
    }

    internal fun computeChargingSpeed(sortedSamples: List<BatteryHistorySample>): Float? {
        if (sortedSamples.size < 2) return null
        var totalGain = 0f
        var totalHours = 0f

        for (i in 1 until sortedSamples.size) {
            val prev = sortedSamples[i - 1]
            val curr = sortedSamples[i]
            if (prev.isCharging && curr.isCharging) {
                val dtHours = (curr.timestampMillis - prev.timestampMillis) / 3_600_000f
                val gain = curr.levelPercent - prev.levelPercent
                if (dtHours > 0f && gain >= 0) {
                    totalGain += gain
                    totalHours += dtHours
                }
            }
        }

        if (totalHours < (2f / 60f) || totalGain <= 0f) return null
        return (totalGain / totalHours).coerceIn(0.1f, 200f)
    }

    private fun computeDailyStats(sortedSamples: List<BatteryHistorySample>): List<DailyBatteryStat> {
        if (sortedSamples.isEmpty()) return emptyList()
        val formatter = SimpleDateFormat("MMM d", Locale.getDefault())
        return sortedSamples
            .groupBy { formatter.format(Date(it.timestampMillis)) }
            .entries
            .toList()
            .takeLast(7)
            .map { (day, daySamples) ->
                val levels = daySamples.map { it.levelPercent }
                val dayTemps = daySamples.mapNotNull { it.temperatureCelsius }
                DailyBatteryStat(
                    dayLabel = day,
                    minLevel = levels.minOrNull() ?: 0,
                    maxLevel = levels.maxOrNull() ?: 0,
                    avgTempCelsius = if (dayTemps.isNotEmpty()) dayTemps.average().toFloat() else null,
                    sampleCount = daySamples.size
                )
            }
    }
}
