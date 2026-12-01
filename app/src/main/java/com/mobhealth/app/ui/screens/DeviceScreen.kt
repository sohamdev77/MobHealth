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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mobhealth.app.data.model.ThermalWarningLevel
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

@Composable
fun DeviceScreen(
    uiState: MobHealthUiState,
    onRefresh: () -> Unit
) {
    val extra = LocalMobHealthColors.current
    val specs = uiState.deviceSpecs
    val storage = uiState.storage
    val ram = uiState.ram
    val thermal = uiState.thermal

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
                        text = "Device & Hardware",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Specifications, storage, RAM & thermal sensors",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.textSecondary
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Hardware Info",
                        tint = extra.accent
                    )
                }
            }
        }

        // Thermal Monitor
        item {
            SectionHeader(title = "Device Temperature & Thermal", icon = Icons.Rounded.DeviceThermostat)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                val warnColor = when (thermal?.thermalWarning) {
                    ThermalWarningLevel.CRITICAL, ThermalWarningLevel.HIGH -> extra.critical
                    ThermalWarningLevel.ELEVATED -> extra.warning
                    else -> extra.good
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Formatters.formatTemp(thermal?.batteryTempCelsius),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill(
                        text = thermal?.thermalWarning?.label ?: "Normal",
                        color = warnColor
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                MetricRow(
                    label = "Device Thermal Status",
                    value = thermal?.deviceThermalStatus?.label ?: "Unavailable",
                    badge = "Android PowerManager Thermal API (API 29+)"
                )
                MetricRow(
                    label = "Thermal Headroom (10s forecast)",
                    value = thermal?.thermalHeadroom?.let {
                        String.format(Locale.getDefault(), "%.2f", it)
                    } ?: "Unavailable",
                    badge = if (thermal?.thermalHeadroom != null) "1.0 = throttling threshold" else "Requires API 30+ & OEM support"
                )
            }
        }

        // Storage Health
        item {
            SectionHeader(title = "Storage Health", icon = Icons.Rounded.Storage)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                val usage = storage?.usagePercent ?: 0f
                val storageColor = if (usage >= 90f) extra.critical else extra.accent
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${String.format(Locale.getDefault(), "%.1f", usage)}% Used",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = storage?.let { "${Formatters.formatBytes(it.availableBytes)} free" } ?: "--",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearUsageBar(percent = usage, color = storageColor)
                Spacer(modifier = Modifier.height(10.dp))
                MetricRow(
                    label = "Total Storage",
                    value = storage?.let { Formatters.formatBytes(it.totalBytes) } ?: "Unavailable"
                )
                MetricRow(
                    label = "Used Storage",
                    value = storage?.let { Formatters.formatBytes(it.usedBytes) } ?: "Unavailable"
                )
                MetricRow(
                    label = "Available Storage",
                    value = storage?.let { Formatters.formatBytes(it.availableBytes) } ?: "Unavailable"
                )
                MetricRow(
                    label = "Internal Mount Path",
                    value = storage?.internalPath ?: "/data"
                )
                MetricRow(
                    label = "MobHealth App Storage",
                    value = storage?.appDataBytes?.let { Formatters.formatBytes(it) } ?: "Unavailable"
                )
                Spacer(modifier = Modifier.height(8.dp))
                InfoNoticeCard(
                    title = "Flash / UFS Wear Metrics",
                    message = "Android does not expose eMMC/UFS flash memory wear-leveling or remaining TBW counters to standard applications.",
                    accentColor = extra.info
                )
            }
        }

        // RAM Monitor
        item {
            SectionHeader(title = "RAM Monitor", icon = Icons.Rounded.Memory)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                val ramPct = ram?.utilizationPercent ?: 0f
                val ramColor = if (ram?.lowMemory == true || ramPct >= 90f) extra.critical else extra.info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${String.format(Locale.getDefault(), "%.1f", ramPct)}% Utilized",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill(
                        text = if (ram?.lowMemory == true) "Low Memory" else "Healthy",
                        color = if (ram?.lowMemory == true) extra.critical else extra.good
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearUsageBar(percent = ramPct, color = ramColor)
                Spacer(modifier = Modifier.height(10.dp))
                MetricRow(
                    label = "Total RAM",
                    value = ram?.let { Formatters.formatBytes(it.totalBytes) } ?: "Unavailable"
                )
                MetricRow(
                    label = "Used RAM",
                    value = ram?.let { Formatters.formatBytes(it.usedBytes) } ?: "Unavailable"
                )
                MetricRow(
                    label = "Available RAM",
                    value = ram?.let { Formatters.formatBytes(it.availableBytes) } ?: "Unavailable"
                )
                MetricRow(
                    label = "Low Memory Threshold",
                    value = ram?.let { Formatters.formatBytes(it.thresholdBytes) } ?: "Unavailable"
                )
            }
        }

        // Device Specifications
        item {
            SectionHeader(title = "Device Specifications", icon = Icons.Rounded.Smartphone)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                MetricRow("Manufacturer", specs?.manufacturer ?: "--")
                MetricRow("Model", specs?.model ?: "--")
                MetricRow("Brand / Device", specs?.let { "${it.brand} / ${it.device}" } ?: "--")
                MetricRow("Android Version", specs?.androidVersion ?: "--")
                MetricRow("SDK Level", specs?.sdkVersion?.toString() ?: "--")
                MetricRow("Build Number", specs?.buildNumber ?: "--")
                MetricRow("Security Patch", specs?.securityPatch ?: "Unavailable")
                MetricRow("Processor", specs?.processorInfo ?: "--")
                MetricRow("CPU Cores", specs?.cpuCores?.toString() ?: "--")
                MetricRow("Supported ABIs", specs?.supportedAbis?.joinToString(", ") ?: "--")
                MetricRow("Screen Resolution", specs?.screenResolution ?: "--")
                MetricRow("Screen Density", specs?.screenDensityBucket ?: "--")
                MetricRow("Kernel Version", specs?.kernelVersion ?: "--")
                MetricRow("System Uptime", specs?.let { Formatters.formatUptime(it.uptimeMillis) } ?: "--")
            }
        }
    }
}
