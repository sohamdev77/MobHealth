package com.mobhealth.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mobhealth.app.ui.MobHealthViewModel
import com.mobhealth.app.ui.screens.AnalyticsScreen
import com.mobhealth.app.ui.screens.BatteryScreen
import com.mobhealth.app.ui.screens.DeviceScreen
import com.mobhealth.app.ui.screens.OverviewScreen
import com.mobhealth.app.ui.screens.SettingsScreen
import com.mobhealth.app.ui.theme.LocalMobHealthColors
import com.mobhealth.app.ui.theme.MobHealthTheme

sealed class MobHealthTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Overview : MobHealthTab("overview", "Overview", Icons.Rounded.Dashboard)
    data object Battery : MobHealthTab("battery", "Battery", Icons.Rounded.BatteryChargingFull)
    data object Analytics : MobHealthTab("analytics", "Analytics", Icons.Rounded.Analytics)
    data object Device : MobHealthTab("device", "Device", Icons.Rounded.Smartphone)
    data object Settings : MobHealthTab("settings", "Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MobHealthViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MobHealthTheme(darkTheme = uiState.settings.darkTheme) {
                MobHealthRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun MobHealthRoot(viewModel: MobHealthViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val extra = LocalMobHealthColors.current

    val tabs = listOf(
        MobHealthTab.Overview,
        MobHealthTab.Battery,
        MobHealthTab.Analytics,
        MobHealthTab.Device,
        MobHealthTab.Settings
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = extra.accent,
                            selectedTextColor = extra.accent,
                            indicatorColor = extra.accent.copy(alpha = 0.14f),
                            unselectedIconColor = extra.textSecondary,
                            unselectedTextColor = extra.textSecondary
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = MobHealthTab.Overview.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(MobHealthTab.Overview.route) {
                OverviewScreen(
                    uiState = uiState,
                    onRefresh = { viewModel.refreshAll() },
                    onRunScan = { viewModel.runDiagnosticScan() },
                    onNavigateToBattery = {
                        navController.navigate(MobHealthTab.Battery.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToDevice = {
                        navController.navigate(MobHealthTab.Device.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(MobHealthTab.Battery.route) {
                BatteryScreen(
                    uiState = uiState,
                    onRefresh = { viewModel.refreshAll() }
                )
            }
            composable(MobHealthTab.Analytics.route) {
                AnalyticsScreen(
                    uiState = uiState,
                    onClearHistory = { viewModel.clearHistory() }
                )
            }
            composable(MobHealthTab.Device.route) {
                DeviceScreen(
                    uiState = uiState,
                    onRefresh = { viewModel.refreshAll() }
                )
            }
            composable(MobHealthTab.Settings.route) {
                SettingsScreen(
                    uiState = uiState,
                    onUpdateSettings = { transform -> viewModel.updateSettings(transform) }
                )
            }
        }
    }
}
