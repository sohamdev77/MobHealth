package com.mobhealth.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mobhealth.app.data.model.BatteryHealthCategory
import com.mobhealth.app.data.model.ThermalWarningLevel
import com.mobhealth.app.ui.MobHealthUiState
import com.mobhealth.app.ui.components.CircularBatteryGauge
import com.mobhealth.app.ui.components.Formatters
import com.mobhealth.app.ui.components.GraphiteCard
import com.mobhealth.app.ui.components.MetricRow
import com.mobhealth.app.ui.components.RingProgressIndicator
import com.mobhealth.app.ui.components.SectionHeader
import com.mobhealth.app.ui.components.StatusPill
import com.mobhealth.app.ui.theme.LocalMobHealthColors

@Composable
fun OverviewScreen(
    uiState: MobHealthUiState,
    onRefresh: () -> Unit,
    onRunScan: () -> Unit,
    onNavigateToBattery: () -> Unit,
    onNavigateToDevice: () -> Unit
) {
    val extra = LocalMobHealthColors.current
    val battery = uiState.battery
    val storage = uiState.storage
    val ram = uiState.ram
    val thermal = uiState.thermal
    val specs = uiState.deviceSpecs

    val infiniteTransition = rememberInfiniteTransition(label = "refresh_spin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(900, easing = LinearEasing)),
        label = "refresh_rotation"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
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
                        text = specs?.let { "${it.manufacturer} ${it.model}" } ?: "Device Diagnostics",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.textSecondary
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Diagnostics",
                        tint = extra.accent,
                        modifier = if (uiState.isRefreshing) Modifier.rotate(rotation) else Modifier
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
                    CircularBatteryGauge(
                        levelPercent = battery?.levelPercent ?: 0,
                        isCharging = battery?.isCharging == true,
                        statusLabel = battery?.chargingStatus?.label ?: "Reading...",
                        subtitle = battery?.chargingSource?.let {
                            if (battery.isCharging) "Source: ${it.label}" else "On Battery"
                        } ?: "Checking power"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val healthColor = when (battery?.healthCategory) {
                        BatteryHealthCategory.GOOD -> extra.good
                        BatteryHealthCategory.FAIR -> extra.warning
                        BatteryHealthCategory.POOR -> extra.critical
                        else -> extra.textSecondary
                    }
                    val tempColor = when (thermal?.thermalWarning) {
                        ThermalWarningLevel.CRITICAL, ThermalWarningLevel.HIGH -> extra.critical
                        ThermalWarningLevel.ELEVATED -> extra.warning
                        else -> extra.accent
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatusPill(
                            text = "Health: ${battery?.healthCategory?.label ?: "Unknown"}",
                            color = healthColor
                        )
                        StatusPill(
                            text = Formatters.formatTemp(battery?.temperatureCelsius),
                            color = tempColor
                        )
                    }
                }
            }
        }

        // Quick Diagnostic Grid: Storage & RAM
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GraphiteCard(
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToDevice
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storage,
                            contentDescription = null,
                            tint = extra.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Storage",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RingProgressIndicator(
                            percent = storage?.usagePercent ?: 0f,
                            color = if ((storage?.usagePercent ?: 0f) >= 90f) extra.critical else extra.accent
                        )
                        Column {
                            Text(
                                text = storage?.let { Formatters.formatBytes(it.usedBytes) } ?: "--",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = storage?.let { "of ${Formatters.formatBytes(it.totalBytes)}" } ?: "Loading",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.textSecondary
                            )
                        }
                    }
                }

                GraphiteCard(
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToDevice
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = extra.info,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "RAM",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RingProgressIndicator(
                            percent = ram?.utilizationPercent ?: 0f,
                            color = if (ram?.lowMemory == true) extra.critical else extra.info
                        )
                        Column {
                            Text(
                                text = ram?.let { Formatters.formatBytes(it.usedBytes) } ?: "--",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = ram?.let { "of ${Formatters.formatBytes(it.totalBytes)}" } ?: "Loading",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Quick Diagnostic Metrics Card
        item {
            SectionHeader(title = "Quick Diagnostics", icon = Icons.Rounded.Smartphone)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                MetricRow(
                    label = "Device Model",
                    value = specs?.let { "${it.manufacturer} ${it.model}" } ?: "Loading..."
                )
                MetricRow(
                    label = "Android OS",
                    value = specs?.let { "Android ${it.androidVersion} (API ${it.sdkVersion})" } ?: "Loading..."
                )
                MetricRow(
                    label = "Battery Voltage",
                    value = battery?.voltageMv?.let { "$it mV" } ?: "Unavailable"
                )
                MetricRow(
                    label = "Thermal Status",
                    value = thermal?.deviceThermalStatus?.label ?: "Unavailable",
                    valueColor = when (thermal?.thermalWarning) {
                        ThermalWarningLevel.CRITICAL, ThermalWarningLevel.HIGH -> extra.critical
                        ThermalWarningLevel.ELEVATED -> extra.warning
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }

        // Manual Device Health Scan
        item {
            SectionHeader(title = "System Health Scan", icon = Icons.Rounded.Security)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                Text(
                    text = "Run an on-demand diagnostic check across battery, thermal sensors, storage, and memory.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extra.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRunScan,
                    enabled = !uiState.isScanning,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extra.accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (uiState.isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Scanning Hardware...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run Device Health Scan", fontWeight = FontWeight.SemiBold)
                    }
                }

                AnimatedVisibility(visible = uiState.lastScanResult != null) {
                    uiState.lastScanResult?.let { scan ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = scan.overallSummary,
                                style = MaterialTheme.typography.titleMedium,
                                color = extra.good
                            )
                            Text(
                                text = "• ${scan.batteryStatus}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "• ${scan.thermalStatus}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "• ${scan.storageStatus}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "• ${scan.memoryStatus}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Scanned at ${Formatters.formatTimestamp(scan.timestampMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
