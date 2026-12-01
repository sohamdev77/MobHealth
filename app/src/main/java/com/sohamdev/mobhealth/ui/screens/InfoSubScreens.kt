package com.sohamdev.mobhealth.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sohamdev.mobhealth.BuildConfig
import com.sohamdev.mobhealth.data.source.NotificationHelper
import com.sohamdev.mobhealth.ui.components.GraphiteCard
import com.sohamdev.mobhealth.ui.components.MetricRow
import com.sohamdev.mobhealth.ui.components.SectionHeader
import com.sohamdev.mobhealth.ui.components.StatusBadge
import com.sohamdev.mobhealth.ui.theme.MobHealthColors

@Composable
fun PermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var hasNotif by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotif = granted
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubScreenTopBar(title = "Permissions", onBack = onBack)
        }
        item {
            GraphiteCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(title = "Notifications (POST_NOTIFICATIONS)")
                    StatusBadge(
                        text = if (hasNotif) "Granted" else "Not Granted",
                        color = if (hasNotif) MobHealthColors.OptimalGreen else MobHealthColors.AttentionAmber
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Optional on Android 13+. Used solely to deliver local low-battery, high-temperature, and charging status alerts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!hasNotif && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("Grant Permission")
                        }
                    }
                    OutlinedButton(onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    }) {
                        Text("System Settings")
                    }
                }
            }
        }
        item {
            GraphiteCard {
                SectionHeader(title = "Permissions Not Requested")
                Text(
                    text = "MobHealth does not request Location, Contacts, SMS, Phone, Camera, Microphone, or Internet permissions. All hardware diagnostics run strictly on-device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubScreenTopBar(title = "Privacy Policy", onBack = onBack)
        }
        item {
            GraphiteCard {
                SectionHeader(title = "100% On-Device Processing")
                Text(
                    text = "MobHealth operates entirely offline on your device. Battery telemetry, thermal readings, storage metrics, RAM usage, and device specifications are never uploaded to external servers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                SectionHeader(title = "Local Storage Only")
                Text(
                    text = "Historical battery samples and alert preferences are stored locally in Android DataStore on your device. You can clear all collected history at any time from Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                SectionHeader(title = "No Account & No Tracking")
                Text(
                    text = "MobHealth requires no sign-in or account, contains no analytics SDKs, and collects zero personal information.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubScreenTopBar(title = "About MobHealth", onBack = onBack)
        }
        item {
            GraphiteCard {
                SectionHeader(
                    title = "MobHealth",
                    subtitle = "Android Device Health & Diagnostic Monitor"
                )
                Spacer(modifier = Modifier.height(8.dp))
                MetricRow(label = "Version", value = BuildConfig.VERSION_NAME)
                MetricRow(label = "Build Code", value = "${BuildConfig.VERSION_CODE}")
                MetricRow(label = "Architecture", value = "MVVM + Jetpack Compose")
                MetricRow(label = "License", value = "MIT Open Source")
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "MobHealth uses native Android BatteryManager, PowerManager, ActivityManager, and StatFs APIs. When OEM hardware interfaces restrict metrics such as design capacity or charging current, MobHealth reports them as unavailable rather than fabricating values.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SubScreenTopBar(title: String, onBack: () -> Unit) {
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
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium
        )
    }
}

