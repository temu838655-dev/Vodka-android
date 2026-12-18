package com.vodka.android.core.nav

import androidx.annotation.StringRes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vodka.android.R
import com.vodka.android.core.hwprobe.HardwareViewModel
import com.vodka.android.core.model.UiState
import com.vodka.android.core.report.rememberFeasibilityActions
import com.vodka.android.core.report.rememberReportActions
import com.vodka.android.core.theme.VodkaColors
import com.vodka.android.feature.compat.CompatScreen
import com.vodka.android.feature.cpu.CpuTranslatorScreen
import com.vodka.android.feature.dashboard.DashboardScreen
import com.vodka.android.feature.device.DeviceScreen
import com.vodka.android.feature.feasibility.FeasibilityScreen
import com.vodka.android.feature.feasibility.FeasibilityViewModel
import com.vodka.android.feature.gpu.GpuScreen
import com.vodka.android.feature.library.LibraryScreen
import com.vodka.android.feature.logs.LogsScreen
import com.vodka.android.feature.perf.PerfScreen
import com.vodka.android.feature.runtime.RuntimeScreen
import com.vodka.android.feature.settings.SettingsScreen
import com.vodka.android.feature.vulkan.VulkanScreen

private data class TabSpec(
    val route: Route,
    @StringRes val label: Int,
    val icon: ImageVector,
)

private val tabSpecs = listOf(
    TabSpec(Route.Dashboard, R.string.nav_dashboard, Icons.Default.Home),
    TabSpec(Route.Device, R.string.nav_device, Icons.Default.Info),
    TabSpec(Route.Compat, R.string.nav_compat, Icons.Default.CheckCircle),
    TabSpec(Route.Library, R.string.nav_library, Icons.AutoMirrored.Filled.List),
    TabSpec(Route.Settings, R.string.nav_settings, Icons.Default.Settings),
)

@Composable
fun VodkaApp(
    hardwareViewModel: HardwareViewModel = viewModel(),
    feasibilityViewModel: FeasibilityViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val state by hardwareViewModel.state.collectAsStateWithLifecycle()
    val feasibilityState by feasibilityViewModel.state.collectAsStateWithLifecycle()
    val feasibilityActions = rememberFeasibilityActions((feasibilityState as? UiState.Success)?.data)
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val report = (state as? UiState.Success)?.data
    val reportActions = rememberReportActions(report)

    val retry = { hardwareViewModel.refresh(forceVulkan = false) }
    val probeAgain = { hardwareViewModel.refresh(forceVulkan = true) }
    val goBack: () -> Unit = { navController.popBackStack() }

    Scaffold(
        containerColor = VodkaColors.Background,
        bottomBar = {
            if (currentRoute != null && Route.tabs.any { it.path == currentRoute }) {
                NavigationBar(
                    containerColor = VodkaColors.Surface,
                    tonalElevation = 0.dp,
                ) {
                    tabSpecs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route.path,
                            onClick = { navController.navigateTo(tab.route) },
                            icon = { Icon(imageVector = tab.icon, contentDescription = null) },
                            label = {
                                Text(
                                    text = stringResource(tab.label),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            alwaysShowLabel = true,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.Dashboard.path,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(160)) },
        ) {
            composable(Route.Dashboard.path) {
                DashboardScreen(
                    state = state,
                    onRetry = retry,
                    onOpen = { navController.navigateTo(it) },
                )
            }
            composable(Route.Device.path) {
                DeviceScreen(
                    state = state,
                    onRetry = retry,
                    onRefresh = retry,
                    actions = reportActions,
                )
            }
            composable(Route.Gpu.path) {
                GpuScreen(state = state, onRetry = retry, onProbeAgain = probeAgain, onBack = goBack)
            }
            composable(Route.Vulkan.path) {
                VulkanScreen(state = state, onRetry = retry, onProbeAgain = probeAgain, onBack = goBack)
            }
            composable(Route.CpuTranslator.path) {
                CpuTranslatorScreen(
                    state = state,
                    onRetry = retry,
                    onOpenFeasibility = { navController.navigateTo(Route.Feasibility) },
                    onBack = goBack,
                )
            }
            composable(Route.Feasibility.path) {
                FeasibilityScreen(
                    state = feasibilityState,
                    actions = feasibilityActions,
                    onRun = { feasibilityViewModel.run() },
                    onBack = goBack,
                )
            }
            composable(Route.Runtime.path) {
                RuntimeScreen(
                    onOpenCompat = { navController.navigateTo(Route.Compat) },
                    onBack = goBack,
                )
            }
            composable(Route.Compat.path) {
                CompatScreen(state = state, onRetry = retry)
            }
            composable(Route.Library.path) {
                LibraryScreen()
            }
            composable(Route.Perf.path) {
                PerfScreen(onBack = goBack)
            }
            composable(Route.Logs.path) {
                LogsScreen(onBack = goBack)
            }
            composable(Route.Settings.path) {
                SettingsScreen(
                    report = report,
                    actions = reportActions,
                    onRefresh = retry,
                    onProbeAgain = probeAgain,
                    onOpenLogs = { navController.navigateTo(Route.Logs) },
                )
            }
        }
    }
}

private fun NavController.navigateTo(route: Route) {
    if (Route.tabs.contains(route)) {
        navigate(route.path) {
            popUpTo(graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    } else {
        navigate(route.path) { launchSingleTop = true }
    }
}
