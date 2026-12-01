package com.sohamdev.mobhealth.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sohamdev.mobhealth.domain.model.BatteryHealthStatus
import com.sohamdev.mobhealth.domain.model.DiagnosticStatus
import com.sohamdev.mobhealth.ui.components.BatteryCircularGauge
import com.sohamdev.mobhealth.ui.components.GraphiteCard
import com.sohamdev.mobhealth.ui.components.MetricRow
import com.sohamdev.mobhealth.ui.components.StatusBadge
import com.sohamdev.mobhealth.ui.components.UsageProgressBar
import com.sohamdev.mobhealth.ui.components.formatBytes
import com.sohamdev.mobhealth.ui.components.formatTimestamp
import com.sohamdev.mobhealth.ui.components.statusColorForTemp
import com.sohamdev.mobhealth.ui.theme.MobHealthColors
import com.sohamdev.mobhealth.ui.viewmodel.MobHealthUiState
import java.util.Locale

@Composable
fun OverviewScreen(
    state: MobHealthUiState,
    onRefresh: () -> Unit,
    onRunScan: () -> Unit,
    onDismissScan: () -> Unit,
    onOpenChargingMonitor: () -> Unit,
    onNavigateToBattery: () -> Unit,
    onNavigateToDevice: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "refresh_spin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing)
        ),
        label = "spin"
    )

    val healthColor = when (state.battery.healthStatus) {
        BatteryHealthStatus.GOOD -> MobHealthColors.OptimalGreen
        BatteryHealthStatus.UNKNOWN -> MobHealthColors.AttentionAmber
        else -> MobHealthColors.WarningRed
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MobHealth",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${state.specs.manufacturer} ${state.specs.model}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh device telemetry",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.rotate(if (state.isRefreshing) rotation else 0f)
                    )
                }
            }
        }

        // Hero Battery Gauge Card
        item {
            GraphiteCard(onClick = onNavigateToBattery) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BatteryCircularGauge(
                        levelPercent = state.battery.levelPercent,
                        subtitle = if (state.battery.isCharging) {
                            "${state.battery.chargingStatus.label} • ${state.battery.chargingSource.label}"
                        } else {
                            state.battery.chargingStatus.label
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(
                            text = "Health: ${state.battery.healthStatus.label}",
                            color = healthColor
                        )
                        val tempText = state.battery.temperatureCelsius?.let {
                            String.format(Locale.US, "%.1f °C", it)
                        } ?: "Temp N/A"
                        StatusBadge(
                            text = tempText,
                            color = statusColorForTemp(
                                state.battery.temperatureCelsius,
                                state.settings.highTempThresholdCelsius
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRunScan,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Health Scan")
                        }
                        OutlinedButton(
                            onClick = onOpenChargingMonitor,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Charging")
                        }
                    }
                }
            }
        }

        // Manual Diagnostic Scan Result (when triggered)
        item {
            AnimatedVisibility(visible = state.scanResult != null) {
                state.scanResult?.let { scan ->
                    val statusColor = when (scan.overallStatus) {
                        DiagnosticStatus.OPTIMAL -> MobHealthColors.OptimalGreen
                        DiagnosticStatus.ATTENTION -> MobHealthColors.AttentionAmber
                        DiagnosticStatus.WARNING -> MobHealthColors.WarningRed
                    }
                    val statusLabel = when (scan.overallStatus) {
                        DiagnosticStatus.OPTIMAL -> "All Systems Optimal"
                        DiagnosticStatus.ATTENTION -> "Attention Recommended"
                        DiagnosticStatus.WARNING -> "Action Required"
                    }
                    GraphiteCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Diagnostic Scan",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = formatTimestamp(scan.scannedAtMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(text = statusLabel, color = statusColor)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(8.dp))
                        scan.items.forEach { item ->
                            val itemColor = when (item.status) {
                                DiagnosticStatus.OPTIMAL -> MobHealthColors.OptimalGreen
                                DiagnosticStatus.ATTENTION -> MobHealthColors.AttentionAmber
                                DiagnosticStatus.WARNING -> MobHealthColors.WarningRed
                            }
                            val icon = when (item.status) {
                                DiagnosticStatus.OPTIMAL -> Icons.Rounded.CheckCircle
                                DiagnosticStatus.ATTENTION -> Icons.Rounded.WarningAmber
                                DiagnosticStatus.WARNING -> Icons.Rounded.ErrorOutline
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = itemColor,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = item.value,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = itemColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = item.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = onDismissScan) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
        }

        // Quick Diagnostic Cards: Storage & RAM
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GraphiteCard(
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToDevice
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Storage",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${"%.0f".format(state.storage.usagePercent)}%",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    UsageProgressBar(percent = state.storage.usagePercent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${formatBytes(state.storage.availableBytes)} free",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                GraphiteCard(
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToDevice
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "RAM",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${"%.0f".format(state.ram.usagePercent)}%",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    UsageProgressBar(percent = state.ram.usagePercent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${formatBytes(state.ram.availableBytes)} free",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Thermal & System Snapshot Card
        item {
            GraphiteCard(onClick = onNavigateToDevice) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Thermostat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Thermal & System",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    StatusBadge(
                        text = state.thermal.deviceThermalStatus.label,
                        color = if (state.thermal.deviceThermalStatus.isWarning) {
                            MobHealthColors.WarningRed
                        } else {
                            MobHealthColors.OptimalGreen
                        }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                MetricRow(
                    label = "Android OS",
                    value = "Android ${state.specs.androidVersion} (API ${state.specs.sdkInt})"
                )
                MetricRow(
                    label = "Voltage",
                    value = state.battery.voltageMillivolts?.let { "$it mV" } ?: "Unavailable"
                )
                MetricRow(
                    label = "Battery Technology",
                    value = state.battery.technology ?: "Unavailable"
                )
            }
        }
    }
}

