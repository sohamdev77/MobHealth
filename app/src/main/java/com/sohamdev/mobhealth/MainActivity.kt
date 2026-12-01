package com.sohamdev.mobhealth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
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
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sohamdev.mobhealth.ui.screens.AboutScreen
import com.sohamdev.mobhealth.ui.screens.AnalyticsScreen
import com.sohamdev.mobhealth.ui.screens.BatteryScreen
import com.sohamdev.mobhealth.ui.screens.ChargingMonitorScreen
import com.sohamdev.mobhealth.ui.screens.DeviceScreen
import com.sohamdev.mobhealth.ui.screens.OverviewScreen
import com.sohamdev.mobhealth.ui.screens.PermissionsScreen
import com.sohamdev.mobhealth.ui.screens.PrivacyPolicyScreen
import com.sohamdev.mobhealth.ui.screens.SettingsScreen
import com.sohamdev.mobhealth.ui.theme.MobHealthTheme
import com.sohamdev.mobhealth.ui.viewmodel.MobHealthViewModel

sealed class MobHealthRoute(val route: String) {
    data object Overview : MobHealthRoute("overview")
    data object Battery : MobHealthRoute("battery")
    data object Analytics : MobHealthRoute("analytics")
    data object Device : MobHealthRoute("device")
    data object Settings : MobHealthRoute("settings")
    data object ChargingMonitor : MobHealthRoute("charging_monitor")
    data object Permissions : MobHealthRoute("permissions")
    data object PrivacyPolicy : MobHealthRoute("privacy_policy")
    data object About : MobHealthRoute("about")
}

private data class BottomNavItem(
    val route: MobHealthRoute,
    val label: String,
    val icon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem(MobHealthRoute.Overview, "Overview", Icons.Rounded.Dashboard),
    BottomNavItem(MobHealthRoute.Battery, "Battery", Icons.Rounded.BatteryStd),
    BottomNavItem(MobHealthRoute.Analytics, "Analytics", Icons.Rounded.Analytics),
    BottomNavItem(MobHealthRoute.Device, "Device", Icons.Rounded.PhoneAndroid),
    BottomNavItem(MobHealthRoute.Settings, "Settings", Icons.Rounded.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MobHealthApplication
        setContent {
            val viewModel: MobHealthViewModel = viewModel(
                factory = MobHealthViewModel.Factory(app.repository)
            )
            MobHealthRoot(viewModel = viewModel)
        }
    }
}

@Composable
fun MobHealthRoot(viewModel: MobHealthViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val showBottomBar = bottomNavItems.any { item ->
        currentDestination?.hierarchy?.any { it.route == item.route.route } == true
    }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    MobHealthTheme(darkTheme = state.settings.isDarkTheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        bottomNavItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route.route
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(item.route.route) },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = MobHealthRoute.Overview.route
                ) {
                    composable(MobHealthRoute.Overview.route) {
                        OverviewScreen(
                            state = state,
                            onRefresh = viewModel::refreshAll,
                            onRunScan = viewModel::runDiagnosticScan,
                            onDismissScan = viewModel::dismissScanResult,
                            onOpenChargingMonitor = {
                                navController.navigate(MobHealthRoute.ChargingMonitor.route)
                            },
                            onNavigateToBattery = { navigateTab(MobHealthRoute.Battery.route) },
                            onNavigateToDevice = { navigateTab(MobHealthRoute.Device.route) }
                        )
                    }
                    composable(MobHealthRoute.Battery.route) {
                        BatteryScreen(
                            state = state,
                            onRefresh = viewModel::refreshAll,
                            onOpenChargingMonitor = {
                                navController.navigate(MobHealthRoute.ChargingMonitor.route)
                            }
                        )
                    }
                    composable(MobHealthRoute.Analytics.route) {
                        AnalyticsScreen(
                            state = state,
                            onRecordSample = viewModel::refreshAll
                        )
                    }
                    composable(MobHealthRoute.Device.route) {
                        DeviceScreen(
                            state = state,
                            onRefresh = viewModel::refreshAll
                        )
                    }
                    composable(MobHealthRoute.Settings.route) {
                        SettingsScreen(
                            state = state,
                            onToggleDarkTheme = viewModel::setDarkTheme,
                            onToggleChargingNotifications = viewModel::setChargingNotifications,
                            onUpdateLowBatteryWarning = viewModel::setLowBatteryWarning,
                            onUpdateHighTempWarning = viewModel::setHighTempWarning,
                            onClearHistory = viewModel::clearHistory,
                            onOpenPermissions = {
                                navController.navigate(MobHealthRoute.Permissions.route)
                            },
                            onOpenPrivacyPolicy = {
                                navController.navigate(MobHealthRoute.PrivacyPolicy.route)
                            },
                            onOpenAbout = {
                                navController.navigate(MobHealthRoute.About.route)
                            }
                        )
                    }
                    composable(MobHealthRoute.ChargingMonitor.route) {
                        ChargingMonitorScreen(
                            state = state,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(MobHealthRoute.Permissions.route) {
                        PermissionsScreen(onBack = { navController.popBackStack() })
                    }
                    composable(MobHealthRoute.PrivacyPolicy.route) {
                        PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                    }
                    composable(MobHealthRoute.About.route) {
                        AboutScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}

