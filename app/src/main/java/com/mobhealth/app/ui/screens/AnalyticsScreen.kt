package com.mobhealth.app.ui.screens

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
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mobhealth.app.ui.MobHealthUiState
import com.mobhealth.app.ui.components.Formatters
import com.mobhealth.app.ui.components.GraphiteCard
import com.mobhealth.app.ui.components.InfoNoticeCard
import com.mobhealth.app.ui.components.MetricRow
import com.mobhealth.app.ui.components.SectionHeader
import com.mobhealth.app.ui.components.StatusPill
import com.mobhealth.app.ui.theme.LocalMobHealthColors
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.compose.component.shape.shader.fromBrush
import com.patrykandpatrick.vico.core.chart.line.LineChart
import com.patrykandpatrick.vico.core.component.shape.shader.DynamicShaders
import com.patrykandpatrick.vico.core.entry.FloatEntry
import com.patrykandpatrick.vico.core.entry.entryModelOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import java.util.Locale

@Composable
fun AnalyticsScreen(
    uiState: MobHealthUiState,
    onClearHistory: () -> Unit
) {
    val extra = LocalMobHealthColors.current
    val analytics = uiState.analytics
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Battery History?") },
            text = { Text("This will delete all locally stored battery level samples and charging session records.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    showClearDialog = false
                }) {
                    Text("Clear", color = extra.critical)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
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
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${analytics.samples.size} local readings • ${analytics.chargingSessions.size} sessions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.textSecondary
                    )
                }
                if (analytics.samples.isNotEmpty() || analytics.chargingSessions.isNotEmpty()) {
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear History",
                            tint = extra.textSecondary
                        )
                    }
                }
            }
        }

        if (!analytics.hasSufficientData) {
            item {
                InfoNoticeCard(
                    title = "Insufficient Historical Data",
                    message = analytics.dataSufficiencyMessage,
                    accentColor = extra.warning
                )
            }
        }

        // Rates & Usage Trends
        item {
            SectionHeader(title = "Power Trends", icon = Icons.Rounded.Analytics)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                MetricRow(
                    label = "Discharge Rate",
                    value = analytics.dischargeRatePercentPerHour?.let {
                        String.format(Locale.getDefault(), "%.1f%% / hr", it)
                    } ?: "Insufficient data",
                    badge = if (analytics.dischargeRatePercentPerHour != null) {
                        "Calculated from discharging intervals"
                    } else {
                        "Needs discharging samples over 5+ min"
                    }
                )
                MetricRow(
                    label = "Charging Speed",
                    value = analytics.chargingSpeedPercentPerHour?.let {
                        String.format(Locale.getDefault(), "+%.1f%% / hr", it)
                    } ?: "Insufficient data",
                    badge = if (analytics.chargingSpeedPercentPerHour != null) {
                        "Calculated from charging intervals"
                    } else {
                        "Needs charging samples over 2+ min"
                    },
                    valueColor = if (analytics.chargingSpeedPercentPerHour != null) extra.good else MaterialTheme.colorScheme.onSurface
                )
                MetricRow(
                    label = "Temperature Range",
                    value = if (analytics.minTempCelsius != null && analytics.maxTempCelsius != null) {
                        "${String.format(Locale.getDefault(), "%.1f", analytics.minTempCelsius)}°C – ${String.format(Locale.getDefault(), "%.1f", analytics.maxTempCelsius)}°C"
                    } else {
                        "Unavailable"
                    },
                    badge = analytics.avgTempCelsius?.let {
                        "Average: ${String.format(Locale.getDefault(), "%.1f", it)}°C"
                    }
                )
            }
        }

        // Battery Percentage Graph
        item {
            SectionHeader(title = "Battery Percentage Graph", icon = Icons.Rounded.Timeline)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                val recentSamples = analytics.samples.takeLast(40)
                if (recentSamples.size >= 2) {
                    val entries = recentSamples.mapIndexed { index, sample ->
                        FloatEntry(index.toFloat(), sample.levelPercent.toFloat())
                    }
                    val model = remember(recentSamples) { entryModelOf(entries) }
                    Chart(
                        chart = lineChart(
                            lines = listOf(
                                LineChart.LineSpec(
                                    lineColor = extra.accent.toArgb(),
                                    lineBackgroundShader = DynamicShaders.fromBrush(
                                        Brush.verticalGradient(
                                            listOf(
                                                extra.accent.copy(alpha = 0.35f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                )
                            )
                        ),
                        model = model,
                        startAxis = rememberStartAxis(),
                        bottomAxis = rememberBottomAxis(
                            valueFormatter = { value, _ ->
                                val idx = value.toInt().coerceIn(0, recentSamples.lastIndex)
                                Formatters.formatTimeOnly(recentSamples[idx].timestampMillis)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                } else {
                    Text(
                        text = "At least 2 recorded readings are required to render the battery percentage chart.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.textSecondary
                    )
                }
            }
        }

        // Temperature History Graph
        item {
            SectionHeader(title = "Temperature History", icon = Icons.Rounded.DeviceThermostat)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                val tempSamples = analytics.samples.filter { it.temperatureCelsius != null }.takeLast(40)
                if (tempSamples.size >= 2) {
                    val entries = tempSamples.mapIndexed { index, sample ->
                        FloatEntry(index.toFloat(), sample.temperatureCelsius ?: 0f)
                    }
                    val model = remember(tempSamples) { entryModelOf(entries) }
                    Chart(
                        chart = lineChart(
                            lines = listOf(
                                LineChart.LineSpec(
                                    lineColor = extra.warning.toArgb(),
                                    lineBackgroundShader = DynamicShaders.fromBrush(
                                        Brush.verticalGradient(
                                            listOf(
                                                extra.warning.copy(alpha = 0.3f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                )
                            )
                        ),
                        model = model,
                        startAxis = rememberStartAxis(),
                        bottomAxis = rememberBottomAxis(
                            valueFormatter = { value, _ ->
                                val idx = value.toInt().coerceIn(0, tempSamples.lastIndex)
                                Formatters.formatTimeOnly(tempSamples[idx].timestampMillis)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    )
                } else {
                    Text(
                        text = "At least 2 temperature readings are required to render the temperature history chart.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.textSecondary
                    )
                }
            }
        }

        // Daily Battery Statistics
        item {
            SectionHeader(title = "Daily Battery Statistics", icon = Icons.Rounded.BatteryChargingFull)
        }

        if (analytics.dailyStats.isEmpty()) {
            item {
                GraphiteCard {
                    Text(
                        text = "No daily statistics available yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.textSecondary
                    )
                }
            }
        } else {
            items(analytics.dailyStats, key = { it.dayLabel }) { stat ->
                GraphiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stat.dayLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${stat.sampleCount} samples • Range ${stat.minLevel}%–${stat.maxLevel}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extra.textSecondary
                            )
                        }
                        StatusPill(
                            text = Formatters.formatTemp(stat.avgTempCelsius),
                            color = extra.accent
                        )
                    }
                }
            }
        }

        // Charging Session History
        item {
            SectionHeader(title = "Charging Session History", icon = Icons.Rounded.BatteryChargingFull)
        }

        if (analytics.chargingSessions.isEmpty()) {
            item {
                GraphiteCard {
                    Text(
                        text = "No charging sessions recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.textSecondary
                    )
                }
            }
        } else {
            items(analytics.chargingSessions.take(15), key = { it.id }) { session ->
                GraphiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${session.startLevel}% → ${session.endLevel}% (${session.source})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${Formatters.formatTimestamp(session.startTimeMillis)} • Peak ${Formatters.formatTemp(session.peakTempCelsius)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extra.textSecondary
                            )
                        }
                        StatusPill(
                            text = if (session.isActive) "Active" else Formatters.formatDurationMinutes(session.durationMinutes),
                            color = if (session.isActive) extra.good else extra.info
                        )
                    }
                }
            }
        }
    }
}
