package com.example

import android.app.Activity
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.overlay.OverlayForegroundService
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.FloatingGlassNavItem
import com.example.ui.screens.CalibrationSettingsScreen
import com.example.ui.screens.FaceIdSetupScreen
import com.example.ui.screens.FaceIdStageScreen
import com.example.ui.screens.TouchIdAuthScreen
import com.example.ui.theme.FaceLockTheme
import com.example.ui.theme.LocalFaceLockColors
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.BiometricAnimViewModel
import kotlinx.serialization.Serializable

@Serializable data object FaceIdRoute
@Serializable data object SetupRoute
@Serializable data object TouchIdRoute
@Serializable data object SettingsRoute

private data class NavDestinationItem(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BiometricAnimViewModel = viewModel()
            val config by viewModel.config.collectAsStateWithLifecycle()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(config.floatingOverlayEnabled) {
                if (config.floatingOverlayEnabled && Settings.canDrawOverlays(this@MainActivity)) {
                    OverlayForegroundService.startOrUpdate(this@MainActivity)
                }
            }

            FaceLockTheme(themeMode = config.themeMode) {
                val semanticColors = LocalFaceLockColors.current
                val view = LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (view.context as? Activity)?.window ?: return@SideEffect
                        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                            !semanticColors.isDark
                        WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars =
                            !semanticColors.isDark
                    }
                }

                FaceLockAppShell(
                    viewModel = viewModel,
                    config = config,
                    uiState = uiState
                )
            }
        }
    }
}

@Composable
private fun FaceLockAppShell(
    viewModel: BiometricAnimViewModel,
    config: com.example.data.CalibrationConfig,
    uiState: com.example.viewmodel.BiometricUiState
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val semanticColors = LocalFaceLockColors.current

    val navItems = listOf(
        NavDestinationItem(
            route = FaceIdRoute,
            label = "Face ID",
            selectedIcon = Icons.Rounded.VerifiedUser,
            unselectedIcon = Icons.Outlined.VerifiedUser,
            testTag = "nav_face_id"
        ),
        NavDestinationItem(
            route = SetupRoute,
            label = "Setup",
            selectedIcon = Icons.Rounded.Face,
            unselectedIcon = Icons.Outlined.Face,
            testTag = "nav_setup"
        ),
        NavDestinationItem(
            route = TouchIdRoute,
            label = "Touch ID",
            selectedIcon = Icons.Rounded.Fingerprint,
            unselectedIcon = Icons.Outlined.Fingerprint,
            testTag = "nav_touch_id"
        ),
        NavDestinationItem(
            route = SettingsRoute,
            label = "Calibrate",
            selectedIcon = Icons.Rounded.Tune,
            unselectedIcon = Icons.Outlined.Tune,
            testTag = "nav_calibrate"
        )
    )

    fun navigateTo(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = PureBlack,
                        contentColor = PureWhite,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                modifier = Modifier.testTag(item.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = semanticColors.appleBlue,
                                    indicatorColor = semanticColors.appleBlue,
                                    unselectedIconColor = PureWhite.copy(alpha = 0.6f),
                                    unselectedTextColor = PureWhite.copy(alpha = 0.6f)
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = FaceIdRoute,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable<FaceIdRoute> {
                            FaceIdStageScreen(
                                uiState = uiState,
                                config = config,
                                onTelemetry = viewModel::onTelemetry,
                                onAuthenticateFaceId = viewModel::triggerFaceIdScan,
                                onToggleForceFail = viewModel::toggleForceFailDemo,
                                onNavigateToSetup = { navigateTo(SetupRoute) },
                                onNavigateToTouchId = { navigateTo(TouchIdRoute) }
                            )
                        }
                        composable<SetupRoute> {
                            FaceIdSetupScreen(
                                uiState = uiState,
                                config = config,
                                onTelemetry = viewModel::onTelemetry,
                                onStartScanning = viewModel::startSetupScanning,
                                onAutoSweep = viewModel::runSetupAutoSweep,
                                onResetSetup = viewModel::resetSetupWizard,
                                onDone = {
                                    viewModel.resetSetupWizard()
                                    navigateTo(FaceIdRoute)
                                }
                            )
                        }
                        composable<TouchIdRoute> {
                            TouchIdAuthScreen(
                                uiState = uiState,
                                config = config,
                                onTriggerTouchId = { viewModel.triggerTouchIdSequence(true) },
                                onShowAuthSheet = viewModel::showAuthSheet,
                                onDismissAuthSheet = viewModel::dismissAuthSheet,
                                onSelectSensorMode = viewModel::updateTouchIdMode,
                                onOpenCalibration = { navigateTo(SettingsRoute) }
                            )
                        }
                        composable<SettingsRoute> {
                            CalibrationSettingsScreen(
                                config = config,
                                viewModel = viewModel
                            )
                        }
                    }

                    if (!useRail) {
                        FloatingGlassNavBar(
                            items = navItems.map { item ->
                                FloatingGlassNavItem(
                                    label = item.label,
                                    selectedIcon = item.selectedIcon,
                                    unselectedIcon = item.unselectedIcon,
                                    selected = currentDestination?.hasRoute(item.route::class) == true,
                                    testTag = item.testTag,
                                    onClick = { navigateTo(item.route) }
                                )
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}
