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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sohamdev.mobhealth.ui.components.GraphiteCard
import com.sohamdev.mobhealth.ui.components.InfoNoteBanner
import com.sohamdev.mobhealth.ui.components.MetricRow
import com.sohamdev.mobhealth.ui.components.SectionHeader
import com.sohamdev.mobhealth.ui.components.StatusBadge
import com.sohamdev.mobhealth.ui.components.UsageProgressBar
import com.sohamdev.mobhealth.ui.components.formatDurationMs
import com.sohamdev.mobhealth.ui.components.formatTimestamp
import com.sohamdev.mobhealth.ui.theme.MobHealthColors
import com.sohamdev.mobhealth.ui.viewmodel.MobHealthUiState
import java.util.Locale

@Composable
fun ChargingMonitorScreen(
    state: MobHealthUiState,
    onBack: () -> Unit
) {
    val battery = state.battery
    val activeSession = state.analytics.activeChargingSession

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Column {
                    Text(
                        text = "Charging Monitor",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Live power delivery & session tracking",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Live Charging Card
        item {
            GraphiteCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${battery.levelPercent}%",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    StatusBadge(
                        text = battery.chargingStatus.label,
                        color = if (battery.isCharging) MobHealthColors.CyanAccent else MobHealthColors.TextSecondaryDark
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                UsageProgressBar(percent = battery.levelPercent.toFloat())
                Spacer(modifier = Modifier.height(12.dp))
                MetricRow(label = "Charging Source", value = battery.chargingSource.label)
                MetricRow(
                    label = "Battery Temperature",
                    value = battery.temperatureCelsius?.let { String.format(Locale.US, "%.1f °C", it) }
                        ?: "Unavailable"
                )
                MetricRow(
                    label = "Voltage",
                    value = battery.voltageMillivolts?.let { "$it mV" } ?: "Unavailable"
                )
                MetricRow(
                    label = "Current (Hardware)",
                    value = battery.currentMilliamps?.let { String.format(Locale.US, "%.0f mA", it) }
                        ?: "Unavailable on this device"
                )
                MetricRow(
                    label = "Estimated Power",
                    value = battery.estimatedWatts?.let { String.format(Locale.US, "%.2f W", it) }
                        ?: "Unavailable"
                )
                if (activeSession != null) {
                    MetricRow(
                        label = "Session Duration",
                        value = formatDurationMs(activeSession.durationMs)
                    )
                    MetricRow(
                        label = "Session Gain",
                        value = "+${activeSession.levelGained}% (from ${activeSession.startLevel}%)"
                    )
                }
                if (battery.currentMilliamps == null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    InfoNoteBanner(
                        text = "Charging current and wattage are not exposed by this device's BatteryManager HAL.",
                        icon = Icons.Rounded.Info
                    )
                }
            }
        }

        // Charging History
        item {
            SectionHeader(
                title = "Charging History",
                subtitle = "Recorded from background and active sessions"
            )
        }

        if (state.analytics.chargingSessions.isEmpty()) {
            item {
                GraphiteCard {
                    Text(
                        text = "No charging sessions recorded yet. Connect a charger while MobHealth is installed to log session history.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.analytics.chargingSessions) { session ->
                GraphiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${session.source.label} • ${session.startLevel}% → ${session.endLevel}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        StatusBadge(
                            text = if (session.isOngoing) "Active" else "+${session.levelGained}%",
                            color = if (session.isOngoing) MobHealthColors.CyanAccent else MobHealthColors.OptimalGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(6.dp))
                    MetricRow(label = "Started", value = formatTimestamp(session.startTimeMs))
                    MetricRow(label = "Duration", value = formatDurationMs(session.durationMs))
                    MetricRow(
                        label = "Peak Temperature",
                        value = session.peakTempCelsius?.let { String.format(Locale.US, "%.1f °C", it) }
                            ?: "Unavailable"
                    )
                }
            }
        }
    }
}

