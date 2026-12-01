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
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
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
import com.mobhealth.app.data.model.BatteryHealthCategory
import com.mobhealth.app.ui.MobHealthUiState
import com.mobhealth.app.ui.components.Formatters
import com.mobhealth.app.ui.components.GraphiteCard
import com.mobhealth.app.ui.components.InfoNoticeCard
import com.mobhealth.app.ui.components.LinearUsageBar
import com.mobhealth.app.ui.components.MetricRow
import com.mobhealth.app.ui.components.SectionHeader
import com.mobhealth.app.ui.components.StatusPill
import com.mobhealth.app.ui.theme.LocalMobHealthColors
import java.util.Locale
import kotlin.math.abs

@Composable
fun BatteryScreen(
    uiState: MobHealthUiState,
    onRefresh: () -> Unit
) {
    val extra = LocalMobHealthColors.current
    val battery = uiState.battery
    val sessions = uiState.analytics.chargingSessions
    val activeSession = sessions.firstOrNull { it.isActive }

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
                        text = "Battery & Charging",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Hardware telemetry & live charging monitor",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.textSecondary
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Battery",
                        tint = extra.accent
                    )
                }
            }
        }

        // Transparent Battery Health Assessment
        item {
            SectionHeader(title = "Battery Health Assessment", icon = Icons.Rounded.VerifiedUser)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                val healthColor = when (battery?.healthCategory) {
                    BatteryHealthCategory.GOOD -> extra.good
                    BatteryHealthCategory.FAIR -> extra.warning
                    BatteryHealthCategory.POOR -> extra.critical
                    else -> extra.textSecondary
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Condition",
                            style = MaterialTheme.typography.labelMedium,
                            color = extra.textSecondary
                        )
                        Text(
                            text = battery?.healthCategory?.label ?: "Unknown",
                            style = MaterialTheme.typography.headlineMedium,
                            color = healthColor
                        )
                    }
                    StatusPill(
                        text = battery?.healthCode?.label ?: "Unknown",
                        color = healthColor
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = battery?.healthCode?.description ?: "Waiting for system battery status.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extra.textSecondary
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = extra.cardBorder)
                Spacer(modifier = Modifier.height(8.dp))

                if (battery?.hardwareHealthPercent != null) {
                    MetricRow(
                        label = "Calculated Health Ratio",
                        value = "${String.format(Locale.getDefault(), "%.1f", battery.hardwareHealthPercent)}%",
                        badge = "Estimated from Charge Counter / Design Capacity",
                        badgeColor = extra.accent,
                        valueColor = healthColor
                    )
                } else {
                    InfoNoticeCard(
                        title = "Capacity Percentage Unavailable",
                        message = "Android does not expose an authoritative battery wear percentage or full-charge capacity on this device. Showing the hardware-reported health status (${battery?.healthCode?.label ?: "Unknown"}) instead of an invented percentage.",
                        accentColor = extra.info
                    )
                }
            }
        }

        // Battery Telemetry
        item {
            SectionHeader(title = "Battery Telemetry", icon = Icons.Rounded.BatteryStd)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                MetricRow(
                    label = "Charge Level",
                    value = battery?.let { "${it.levelPercent}%" } ?: "--"
                )
                MetricRow(
                    label = "Temperature",
                    value = Formatters.formatTemp(battery?.temperatureCelsius)
                )
                MetricRow(
                    label = "Voltage",
                    value = battery?.voltageMv?.let { "$it mV" } ?: "Unavailable"
                )
                MetricRow(
                    label = "Technology",
                    value = battery?.technology ?: "Unavailable"
                )
                MetricRow(
                    label = "Design Capacity",
                    value = battery?.designCapacityMah?.let { "$it mAh" } ?: "Unavailable",
                    badge = if (battery?.designCapacityMah != null) "System PowerProfile" else "Not exposed by device",
                    badgeColor = extra.textSecondary
                )
                MetricRow(
                    label = "Estimated Full Capacity",
                    value = battery?.estimatedFullChargeCapacityMah?.let { "~$it mAh" } ?: "Unavailable",
                    badge = if (battery?.estimatedFullChargeCapacityMah != null) {
                        "Estimated from charge counter"
                    } else {
                        "Charge counter unavailable"
                    },
                    badgeColor = extra.warning
                )
                MetricRow(
                    label = "Estimated Time to Full",
                    value = Formatters.formatDurationMinutes(battery?.estimatedTimeToFullMinutes),
                    badge = if (battery?.isCharging == true) "System estimate (API 28+)" else "Only available while charging"
                )
                MetricRow(
                    label = "Estimated Remaining Time",
                    value = Formatters.formatDurationMinutes(battery?.estimatedRemainingBatteryMinutes),
                    badge = if (battery?.isCharging == true) {
                        "Currently charging"
                    } else if (battery?.estimatedRemainingBatteryMinutes != null) {
                        "Estimated from local discharge history"
                    } else {
                        "Insufficient discharge history"
                    }
                )
            }
        }

        // Dedicated Charging Monitor
        item {
            SectionHeader(title = "Live Charging Monitor", icon = Icons.Rounded.Bolt)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = battery?.chargingStatus?.label ?: "Unknown",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (battery?.isCharging == true) extra.good else MaterialTheme.colorScheme.onSurface
                    )
                    StatusPill(
                        text = battery?.chargingSource?.label ?: "Unknown",
                        color = if (battery?.isCharging == true) extra.accent else extra.textSecondary
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                LinearUsageBar(
                    percent = (battery?.levelPercent ?: 0).toFloat(),
                    color = if (battery?.isCharging == true) extra.good else extra.accent
                )
                Spacer(modifier = Modifier.height(10.dp))

                val currentMaText = battery?.currentNowMicroAmps?.let { uA ->
                    val mA = abs(uA) / 1000
                    "$mA mA"
                } ?: "Unavailable"

                val powerText = battery?.estimatedPowerWatts?.let { watts ->
                    String.format(Locale.getDefault(), "~%.2f W", watts)
                } ?: "Unavailable"

                MetricRow(
                    label = "Charging Current",
                    value = currentMaText,
                    badge = if (battery?.currentNowMicroAmps != null) "Hardware sensor" else "Not exposed by device"
                )
                MetricRow(
                    label = "Estimated Power",
                    value = powerText,
                    badge = if (battery?.estimatedPowerWatts != null) "Estimated (V × I)" else "Current/voltage unavailable"
                )
                MetricRow(
                    label = "Current Battery Temp",
                    value = Formatters.formatTemp(battery?.temperatureCelsius)
                )
                MetricRow(
                    label = "Live Voltage",
                    value = battery?.voltageMv?.let { "$it mV" } ?: "Unavailable"
                )
                MetricRow(
                    label = "Active Session Duration",
                    value = if (activeSession != null) {
                        Formatters.formatDurationMinutes(activeSession.durationMinutes)
                    } else {
                        "Not charging"
                    }
                )
                if (activeSession != null) {
                    MetricRow(
                        label = "Session Progress",
                        value = "${activeSession.startLevel}% → ${battery?.levelPercent ?: activeSession.endLevel}%"
                    )
                }
            }
        }

        // Recent Charging History
        item {
            SectionHeader(title = "Recent Charging Sessions", icon = Icons.Rounded.History)
        }

        if (sessions.isEmpty()) {
            item {
                InfoNoticeCard(
                    title = "No Charging Sessions Recorded",
                    message = "Charging sessions are recorded automatically when you plug in your device while MobHealth or background monitoring is active."
                )
            }
        } else {
            items(sessions.take(5), key = { it.id }) { session ->
                GraphiteCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${session.startLevel}% → ${session.endLevel}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${Formatters.formatTimestamp(session.startTimeMillis)} • ${session.source}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extra.textSecondary
                            )
                        }
                        StatusPill(
                            text = if (session.isActive) "Active" else Formatters.formatDurationMinutes(session.durationMinutes),
                            color = if (session.isActive) extra.good else extra.accent
                        )
                    }
                }
            }
        }
    }
}
