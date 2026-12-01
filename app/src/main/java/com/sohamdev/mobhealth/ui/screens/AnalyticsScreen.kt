package com.sohamdev.mobhealth.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sohamdev.mobhealth.ui.components.ChartPoint
import com.sohamdev.mobhealth.ui.components.GraphiteCard
import com.sohamdev.mobhealth.ui.components.InfoNoteBanner
import com.sohamdev.mobhealth.ui.components.MetricLineChart
import com.sohamdev.mobhealth.ui.components.MetricRow
import com.sohamdev.mobhealth.ui.components.SectionHeader
import com.sohamdev.mobhealth.ui.components.StatusBadge
import com.sohamdev.mobhealth.ui.components.formatDurationMs
import com.sohamdev.mobhealth.ui.components.formatHoursFloat
import com.sohamdev.mobhealth.ui.components.formatTimestamp
import com.sohamdev.mobhealth.ui.theme.MobHealthColors
import com.sohamdev.mobhealth.ui.viewmodel.MobHealthUiState
import java.util.Locale

@Composable
fun AnalyticsScreen(
    state: MobHealthUiState,
    onRecordSample: () -> Unit
) {
    val analytics = state.analytics
    val levelPoints = analytics.readings.map {
        ChartPoint(timestampMs = it.timestampMs, value = it.levelPercent.toFloat())
    }
    val tempPoints = analytics.readings.mapNotNull { r ->
        r.temperatureCelsius?.let { ChartPoint(timestampMs = r.timestampMs, value = it) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Battery Analytics",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "${analytics.readings.size} local samples collected",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRecordSample) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Record sample now",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Rates & Estimates Summary
        item {
            GraphiteCard {
                SectionHeader(title = "Usage & Charge Rates")
                Spacer(modifier = Modifier.height(6.dp))
                MetricRow(
                    label = "Discharge Rate",
                    value = analytics.dischargeRatePercentPerHour?.let {
                        String.format(Locale.US, "%.1f %%/hr", it)
                    } ?: "Insufficient data"
                )
                MetricRow(
                    label = "Charging Speed",
                    value = analytics.chargingSpeedPercentPerHour?.let {
                        String.format(Locale.US, "%.1f %%/hr", it)
                    } ?: "Insufficient data"
                )
                MetricRow(
                    label = "Est. Remaining Time",
                    value = analytics.estimatedRemainingDischargeHours?.let {
                        "~${formatHoursFloat(it)}"
                    } ?: if (state.battery.isCharging) "Charging" else "Insufficient data"
                )
                if (analytics.dischargeRatePercentPerHour == null && analytics.chargingSpeedPercentPerHour == null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoNoteBanner(
                        text = "Rate calculations require at least 5 minutes of collected readings with a measurable battery level change. Background sampling runs every 15 minutes.",
                        icon = Icons.Rounded.Info
                    )
                }
            }
        }

        // Battery Percentage Graph
        item {
            GraphiteCard {
                SectionHeader(
                    title = "Battery Level History",
                    subtitle = "Observed charge percentage over time"
                )
                Spacer(modifier = Modifier.height(10.dp))
                MetricLineChart(
                    points = levelPoints,
                    lineColor = MaterialTheme.colorScheme.primary,
                    unitSuffix = "%",
                    fixedMin = 0f,
                    fixedMax = 100f
                )
            }
        }

        // Temperature History Graph
        item {
            GraphiteCard {
                SectionHeader(
                    title = "Temperature History",
                    subtitle = "Battery thermal sensor readings (°C)"
                )
                Spacer(modifier = Modifier.height(10.dp))
                MetricLineChart(
                    points = tempPoints,
                    lineColor = MobHealthColors.AttentionAmber,
                    unitSuffix = " °C"
                )
                if (analytics.minTempCelsius != null && analytics.maxTempCelsius != null && analytics.avgTempCelsius != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    MetricRow(
                        label = "Min / Avg / Max",
                        value = String.format(
                            Locale.US,
                            "%.1f / %.1f / %.1f °C",
                            analytics.minTempCelsius,
                            analytics.avgTempCelsius,
                            analytics.maxTempCelsius
                        )
                    )
                }
            }
        }

        // Charging Sessions
        item {
            SectionHeader(
                title = "Charging Sessions",
                subtitle = "Detected charge cycles from local history"
            )
        }

        if (analytics.chargingSessions.isEmpty()) {
            item {
                GraphiteCard {
                    Text(
                        text = "No completed or active charging sessions logged yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(analytics.chargingSessions.take(10)) { session ->
                GraphiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${session.startLevel}% → ${session.endLevel}% (${session.source.label})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium
                        )
                        StatusBadge(
                            text = if (session.isOngoing) "Ongoing" else "+${session.levelGained}%",
                            color = if (session.isOngoing) MobHealthColors.CyanAccent else MobHealthColors.OptimalGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    MetricRow(label = "Started", value = formatTimestamp(session.startTimeMs))
                    MetricRow(label = "Duration", value = formatDurationMs(session.durationMs))
                }
            }
        }
    }
}

