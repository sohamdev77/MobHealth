package com.sohamdev.mobhealth.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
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
import com.sohamdev.mobhealth.domain.model.BatteryHealthStatus
import com.sohamdev.mobhealth.ui.components.GraphiteCard
import com.sohamdev.mobhealth.ui.components.InfoNoteBanner
import com.sohamdev.mobhealth.ui.components.MetricRow
import com.sohamdev.mobhealth.ui.components.SectionHeader
import com.sohamdev.mobhealth.ui.components.StatusBadge
import com.sohamdev.mobhealth.ui.components.UsageProgressBar
import com.sohamdev.mobhealth.ui.components.formatDurationMs
import com.sohamdev.mobhealth.ui.components.formatHoursFloat
import com.sohamdev.mobhealth.ui.theme.MobHealthColors
import com.sohamdev.mobhealth.ui.viewmodel.MobHealthUiState
import java.util.Locale

@Composable
fun BatteryScreen(
    state: MobHealthUiState,
    onRefresh: () -> Unit,
    onOpenChargingMonitor: () -> Unit
) {
    val battery = state.battery
    val healthColor = when (battery.healthStatus) {
        BatteryHealthStatus.GOOD -> MobHealthColors.OptimalGreen
        BatteryHealthStatus.UNKNOWN -> MobHealthColors.AttentionAmber
        else -> MobHealthColors.WarningRed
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
                        text = "Battery Health",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Live hardware diagnostics & capacity scoring",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh battery info",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Transparent Battery Health Scoring Card
        item {
            GraphiteCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(title = "Health Assessment")
                    StatusBadge(text = battery.healthStatus.label, color = healthColor)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = battery.healthStatus.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (battery.capacityHealthPercent != null) {
                    Text(
                        text = "Hardware Capacity Health: ${String.format(Locale.US, "%.1f", battery.capacityHealthPercent)}%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    UsageProgressBar(percent = battery.capacityHealthPercent, color = healthColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    MetricRow(
                        label = "Full Charge Capacity",
                        value = "${battery.fullChargeCapacityMah} mAh"
                    )
                    MetricRow(
                        label = "Design Capacity",
                        value = "${battery.designCapacityMah} mAh"
                    )
                } else {
                    InfoNoteBanner(
                        text = "Accurate battery capacity percentage is unavailable because this device does not expose both current full-charge capacity and design capacity to apps. Displaying system-reported health status (${battery.healthStatus.label}) instead of estimating.",
                        icon = Icons.Rounded.Info
                    )
                    if (battery.designCapacityMah != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        MetricRow(
                            label = "Reported Design Capacity",
                            value = "${battery.designCapacityMah} mAh"
                        )
                    }
                }
            }
        }

        // Live Telemetry Card
        item {
            GraphiteCard {
                SectionHeader(title = "Live Telemetry")
                Spacer(modifier = Modifier.height(4.dp))
                MetricRow(label = "Battery Level", value = "${battery.levelPercent}%")
                MetricRow(label = "Charging Status", value = battery.chargingStatus.label)
                MetricRow(label = "Power Source", value = battery.chargingSource.label)
                MetricRow(
                    label = "Temperature",
                    value = battery.temperatureCelsius?.let { String.format(Locale.US, "%.1f °C", it) }
                        ?: "Unavailable"
                )
                MetricRow(
                    label = "Voltage",
                    value = battery.voltageMillivolts?.let { "$it mV" } ?: "Unavailable"
                )
                MetricRow(
                    label = "Current Draw",
                    value = battery.currentMilliamps?.let { String.format(Locale.US, "%.0f mA", it) }
                        ?: "Unavailable"
                )
                MetricRow(
                    label = "Technology",
                    value = battery.technology ?: "Unavailable"
                )
                MetricRow(
                    label = "Charge Counter",
                    value = battery.chargeCounterMicroAmpHours?.let { "${it / 1000} mAh" }
                        ?: "Unavailable"
                )
                MetricRow(
                    label = "Power Saver Mode",
                    value = if (battery.powerSaveMode) "Active" else "Off"
                )
            }
        }

        // Estimates Card (Clearly distinguishing hardware-reported vs estimated)
        item {
            GraphiteCard {
                SectionHeader(
                    title = "Time Estimates",
                    subtitle = "Distinguishing hardware-reported values from calculated estimates"
                )
                Spacer(modifier = Modifier.height(6.dp))
                MetricRow(
                    label = "Time to Full (System API)",
                    value = when {
                        !battery.isCharging -> "Not charging"
                        battery.estimatedChargeTimeRemainingMs != null ->
                            formatDurationMs(battery.estimatedChargeTimeRemainingMs)
                        else -> "Unavailable on this device"
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.height(1.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )
                MetricRow(
                    label = "Remaining Time (Estimated)",
                    value = when {
                        battery.isCharging -> "Charging"
                        state.analytics.estimatedRemainingDischargeHours != null ->
                            "~${formatHoursFloat(state.analytics.estimatedRemainingDischargeHours)}"
                        else -> "Collecting discharge samples…"
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onOpenChargingMonitor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Dedicated Charging Monitor")
                }
            }
        }
    }
}

