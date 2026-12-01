package com.mobhealth.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mobhealth.app.BuildConfig
import com.mobhealth.app.data.model.AppSettings
import com.mobhealth.app.notifications.NotificationHelper
import com.mobhealth.app.ui.MobHealthUiState
import com.mobhealth.app.ui.components.GraphiteCard
import com.mobhealth.app.ui.components.MetricRow
import com.mobhealth.app.ui.components.SectionHeader
import com.mobhealth.app.ui.components.StatusPill
import com.mobhealth.app.ui.theme.LocalMobHealthColors
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: MobHealthUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val context = LocalContext.current
    val extra = LocalMobHealthColors.current
    val settings = uiState.settings

    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About MobHealth") },
            text = {
                Text(
                    "MobHealth v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n\n" +
                        "MobHealth is a lightweight, transparent Android device health and hardware diagnostic utility. " +
                        "All telemetry is read directly from official Android system APIs and stored locally on your device.\n\n" +
                        "Where hardware manufacturers restrict capacity or flash-wear metrics, MobHealth clearly indicates unavailable or estimated values rather than fabricating numbers."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "MobHealth is designed with strict privacy by default:\n\n" +
                        "• Zero data collection: No telemetry, analytics, or device identifiers leave your smartphone.\n" +
                        "• Local storage only: Battery and charging history are saved locally via Android DataStore.\n" +
                        "• Minimal permissions: Only optional notification permission (Android 13+) is requested for alerts.\n" +
                        "• No account required: Works completely offline."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Got it")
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
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Preferences, alerts, permissions & privacy",
                style = MaterialTheme.typography.bodyMedium,
                color = extra.textSecondary
            )
        }

        // Theme
        item {
            SectionHeader(title = "Appearance", icon = Icons.Rounded.Palette)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                SettingToggleRow(
                    title = "Dark Theme",
                    subtitle = "Deep black & graphite diagnostic interface",
                    checked = settings.darkTheme,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(darkTheme = enabled) }
                    }
                )
            }
        }

        // Monitoring & Alerts
        item {
            SectionHeader(title = "Monitoring & Alerts", icon = Icons.Rounded.Notifications)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                SettingToggleRow(
                    title = "Background Monitoring",
                    subtitle = "Sample battery & temperature every ${settings.monitoringIntervalMinutes} min via WorkManager",
                    checked = settings.backgroundMonitoringEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(backgroundMonitoringEnabled = enabled) }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Charging Notifications",
                    subtitle = "Show live charging summary in notifications",
                    checked = settings.chargingNotificationsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onUpdateSettings { it.copy(chargingNotificationsEnabled = enabled) }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Low Battery Warning",
                    subtitle = "Alert when battery drops below ${settings.lowBatteryThreshold}%",
                    checked = settings.lowBatteryAlertEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(lowBatteryAlertEnabled = enabled) }
                    }
                )
                if (settings.lowBatteryAlertEnabled) {
                    Slider(
                        value = settings.lowBatteryThreshold.toFloat(),
                        onValueChange = { value ->
                            onUpdateSettings { it.copy(lowBatteryThreshold = value.roundToInt()) }
                        },
                        valueRange = 10f..30f,
                        steps = 3,
                        colors = SliderDefaults.colors(
                            thumbColor = extra.accent,
                            activeTrackColor = extra.accent
                        )
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "High Temperature Warning",
                    subtitle = "Alert at ${settings.highTempThresholdCelsius.roundToInt()}°C or higher",
                    checked = settings.highTempAlertEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(highTempAlertEnabled = enabled) }
                    }
                )
                if (settings.highTempAlertEnabled) {
                    Slider(
                        value = settings.highTempThresholdCelsius,
                        onValueChange = { value ->
                            onUpdateSettings { it.copy(highTempThresholdCelsius = value.roundToInt().toFloat()) }
                        },
                        valueRange = 38f..48f,
                        steps = 9,
                        colors = SliderDefaults.colors(
                            thumbColor = extra.warning,
                            activeTrackColor = extra.warning
                        )
                    )
                }
            }
        }

        // Permission Management
        item {
            SectionHeader(title = "Permission Management", icon = Icons.Rounded.Security)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Notifications (POST_NOTIFICATIONS)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Used only for optional charging, low battery, and thermal alerts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extra.textSecondary
                        )
                    }
                    StatusPill(
                        text = if (hasNotifPermission) "Granted" else "Not Granted",
                        color = if (hasNotifPermission) extra.good else extra.warning
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        TextButton(onClick = {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }) {
                            Text("Grant Permission", color = extra.accent)
                        }
                    }
                    TextButton(onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    }) {
                        Text("App Settings", color = extra.accent)
                    }
                }
            }
        }

        // About & Privacy
        item {
            SectionHeader(title = "About & Privacy", icon = Icons.Rounded.Info)
            Spacer(modifier = Modifier.height(6.dp))
            GraphiteCard(onClick = { showAboutDialog = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "About MobHealth",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extra.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = extra.accent
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            GraphiteCard(onClick = { showPrivacyDialog = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Privacy Policy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "100% local diagnostics • Zero external telemetry",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extra.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.PrivacyTip,
                        contentDescription = null,
                        tint = extra.good
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            GraphiteCard {
                MetricRow("Package", BuildConfig.APPLICATION_ID)
                MetricRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                MetricRow("Min / Target SDK", "API 26 / API 34")
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val extra = LocalMobHealthColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = extra.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = extra.accent
            )
        )
    }
}
