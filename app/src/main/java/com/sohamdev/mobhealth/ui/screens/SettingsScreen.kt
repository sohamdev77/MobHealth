package com.sohamdev.mobhealth.ui.screens

import android.Manifest
import android.os.Build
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sohamdev.mobhealth.BuildConfig
import com.sohamdev.mobhealth.data.source.NotificationHelper
import com.sohamdev.mobhealth.ui.components.GraphiteCard
import com.sohamdev.mobhealth.ui.components.SectionHeader
import com.sohamdev.mobhealth.ui.viewmodel.MobHealthUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: MobHealthUiState,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleChargingNotifications: (Boolean) -> Unit,
    onUpdateLowBatteryWarning: (Boolean, Int) -> Unit,
    onUpdateHighTempWarning: (Boolean, Float) -> Unit,
    onClearHistory: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val settings = state.settings

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleChargingNotifications(granted)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Preferences, alerts & privacy controls",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Appearance
        item {
            GraphiteCard {
                SectionHeader(title = "Appearance")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dark Theme",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Deep black diagnostic theme",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.isDarkTheme,
                        onCheckedChange = onToggleDarkTheme
                    )
                }
            }
        }

        // Notifications & Warnings
        item {
            GraphiteCard {
                SectionHeader(title = "Alerts & Thresholds")
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Charging Notifications", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Notify when charging session is active",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.chargingNotificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleChargingNotifications(enabled)
                            }
                        }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.height(1.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Low Battery Warning", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Alert below ${settings.lowBatteryThreshold}%",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.lowBatteryWarningEnabled,
                        onCheckedChange = { onUpdateLowBatteryWarning(it, settings.lowBatteryThreshold) }
                    )
                }
                if (settings.lowBatteryWarningEnabled) {
                    Slider(
                        value = settings.lowBatteryThreshold.toFloat(),
                        onValueChange = { onUpdateLowBatteryWarning(true, it.roundToInt()) },
                        valueRange = 5f..40f,
                        steps = 6
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.height(1.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("High Temperature Warning", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Alert above ${settings.highTempThresholdCelsius.roundToInt()} °C",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.highTempWarningEnabled,
                        onCheckedChange = { onUpdateHighTempWarning(it, settings.highTempThresholdCelsius) }
                    )
                }
                if (settings.highTempWarningEnabled) {
                    Slider(
                        value = settings.highTempThresholdCelsius,
                        onValueChange = { onUpdateHighTempWarning(true, it.roundToInt().toFloat()) },
                        valueRange = 36f..50f,
                        steps = 13
                    )
                }
            }
        }

        // Data Management
        item {
            GraphiteCard {
                SectionHeader(title = "Local Data")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Stored Battery Samples", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${state.analytics.readings.size} readings stored locally",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onClearHistory) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null
                        )
                        Text("Clear")
                    }
                }
            }
        }

        // Info & Legal Navigation
        item {
            GraphiteCard(onClick = onOpenPermissions) {
                SettingsLinkRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Permission Management",
                    subtitle = "Review required & optional Android permissions"
                )
            }
        }

        item {
            GraphiteCard(onClick = onOpenPrivacyPolicy) {
                SettingsLinkRow(
                    icon = Icons.Rounded.Policy,
                    title = "Privacy Policy",
                    subtitle = "100% on-device diagnostics, zero telemetry"
                )
            }
        }

        item {
            GraphiteCard(onClick = onOpenAbout) {
                SettingsLinkRow(
                    icon = Icons.Rounded.Info,
                    title = "About MobHealth",
                    subtitle = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                )
            }
        }
    }
}

@Composable
private fun SettingsLinkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(0.dp).fillMaxWidth(0.04f))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

