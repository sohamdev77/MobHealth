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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.sohamdev.mobhealth.ui.components.UsageProgressBar
import com.sohamdev.mobhealth.ui.components.formatBytes
import com.sohamdev.mobhealth.ui.components.statusColorForTemp
import com.sohamdev.mobhealth.ui.theme.MobHealthColors
import com.sohamdev.mobhealth.ui.viewmodel.MobHealthUiState
import java.util.Locale

@Composable
fun DeviceScreen(
    state: MobHealthUiState,
    onRefresh: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Specs", "Storage", "RAM", "Thermal")

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "  Device & System",
                    style = MaterialTheme.typography.headlineMedium
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh system info",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    val specs = state.specs
                    item {
                        GraphiteCard {
                            SectionHeader(title = "Hardware Identity")
                            MetricRow(label = "Manufacturer", value = specs.manufacturer)
                            MetricRow(label = "Model", value = specs.model)
                            MetricRow(label = "Device Codename", value = specs.device)
                            MetricRow(label = "Brand", value = specs.brand)
                            MetricRow(label = "Hardware", value = specs.hardware)
                            MetricRow(label = "CPU Cores", value = "${specs.cpuCoreCount}")
                            MetricRow(
                                label = "Supported ABIs",
                                value = specs.supportedAbis.joinToString(", ").ifBlank { "Unavailable" }
                            )
                            MetricRow(
                                label = "Processor Info",
                                value = specs.cpuDetails ?: "Restricted by OS"
                            )
                        }
                    }
                    item {
                        GraphiteCard {
                            SectionHeader(title = "Software & Build")
                            MetricRow(label = "Android Version", value = specs.androidVersion)
                            MetricRow(label = "SDK Level", value = "API ${specs.sdkInt}")
                            MetricRow(label = "Build Number", value = specs.buildNumber)
                            MetricRow(label = "Security Patch", value = specs.securityPatch)
                            MetricRow(label = "Kernel Version", value = specs.kernelVersion)
                        }
                    }
                    item {
                        GraphiteCard {
                            SectionHeader(title = "Display")
                            MetricRow(
                                label = "Resolution",
                                value = "${specs.screenWidthPx} × ${specs.screenHeightPx} px"
                            )
                            MetricRow(
                                label = "Density",
                                value = "${specs.screenDensityDpi} dpi (${specs.screenDensityLabel})"
                            )
                        }
                    }
                }

                1 -> {
                    val storage = state.storage
                    item {
                        GraphiteCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeader(title = "Internal Storage")
                                Text(
                                    text = "${"%.1f".format(storage.usagePercent)}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            UsageProgressBar(
                                percent = storage.usagePercent,
                                color = if (storage.usagePercent >= 90f) MobHealthColors.WarningRed else MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            MetricRow(label = "Total Capacity", value = formatBytes(storage.totalBytes))
                            MetricRow(label = "Used Space", value = formatBytes(storage.usedBytes))
                            MetricRow(label = "Available Space", value = formatBytes(storage.availableBytes))
                            Spacer(modifier = Modifier.height(8.dp))
                            InfoNoteBanner(
                                text = "Android does not expose UFS/eMMC flash memory wear or SMART health attributes to third-party apps. Only capacity and free-space telemetry are reported.",
                                icon = Icons.Rounded.Info
                            )
                        }
                    }
                }

                2 -> {
                    val ram = state.ram
                    item {
                        GraphiteCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeader(title = "Memory (RAM)")
                                StatusBadge(
                                    text = if (ram.lowMemory) "Low Memory" else "Normal",
                                    color = if (ram.lowMemory) MobHealthColors.WarningRed else MobHealthColors.OptimalGreen
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            UsageProgressBar(
                                percent = ram.usagePercent,
                                color = if (ram.lowMemory || ram.usagePercent >= 90f) MobHealthColors.WarningRed else MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            MetricRow(label = "Total RAM", value = formatBytes(ram.totalBytes))
                            MetricRow(label = "Used RAM", value = formatBytes(ram.usedBytes))
                            MetricRow(label = "Available RAM", value = formatBytes(ram.availableBytes))
                            MetricRow(label = "Utilization", value = "${"%.1f".format(ram.usagePercent)}%")
                            MetricRow(label = "Low Memory Threshold", value = formatBytes(ram.thresholdBytes))
                        }
                    }
                }

                3 -> {
                    val thermal = state.thermal
                    val tempPoints = state.analytics.readings.mapNotNull { r ->
                        r.temperatureCelsius?.let { ChartPoint(r.timestampMs, it) }
                    }
                    item {
                        GraphiteCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeader(title = "Thermal Monitor")
                                StatusBadge(
                                    text = thermal.deviceThermalStatus.label,
                                    color = if (thermal.deviceThermalStatus.isWarning) {
                                        MobHealthColors.WarningRed
                                    } else {
                                        MobHealthColors.OptimalGreen
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            MetricRow(
                                label = "Battery Temperature",
                                value = thermal.batteryTempCelsius?.let {
                                    String.format(Locale.US, "%.1f °C", it)
                                } ?: "Unavailable",
                                valueColor = statusColorForTemp(
                                    thermal.batteryTempCelsius,
                                    thermal.highTempThresholdCelsius
                                )
                            )
                            MetricRow(
                                label = "System Thermal Status",
                                value = thermal.deviceThermalStatus.label
                            )
                            MetricRow(
                                label = "Warning Threshold",
                                value = String.format(Locale.US, "%.0f °C", thermal.highTempThresholdCelsius)
                            )
                            if (thermal.isBatteryOverheating || thermal.deviceThermalStatus.isWarning) {
                                Spacer(modifier = Modifier.height(8.dp))
                                InfoNoteBanner(
                                    text = "Thermal warning active: device temperature is elevated. Pause gaming or fast charging to cool down.",
                                    icon = Icons.Rounded.Info,
                                    tint = MobHealthColors.WarningRed
                                )
                            }
                        }
                    }
                    item {
                        GraphiteCard {
                            SectionHeader(
                                title = "Temperature Trend",
                                subtitle = "Recent battery temperature readings"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            MetricLineChart(
                                points = tempPoints,
                                lineColor = MobHealthColors.AttentionAmber,
                                unitSuffix = " °C"
                            )
                        }
                    }
                }
            }
        }
    }
}

