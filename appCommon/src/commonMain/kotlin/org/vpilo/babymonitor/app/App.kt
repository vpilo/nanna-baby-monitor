package org.vpilo.babymonitor.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.vpilo.babymonitor.app.approlechoice.AppRoleChoiceScreen
import org.vpilo.babymonitor.app.cameraselection.CameraSelectionScreen
import org.vpilo.babymonitor.app.client.home.ClientHomeScreen
import org.vpilo.babymonitor.app.client.pairing.ClientPairingScreen
import org.vpilo.babymonitor.app.navigation.Route
import org.vpilo.babymonitor.app.onboarding.OnboardingScreen
import org.vpilo.babymonitor.app.permissioncheck.AppPermissionCheckScreen
import org.vpilo.babymonitor.app.rolereset.RoleResetScreen
import org.vpilo.babymonitor.app.server.home.ServerHomeScreen
import org.vpilo.babymonitor.app.server.paireddevices.PairedDevicesScreen
import org.vpilo.babymonitor.app.server.pairing.ServerPairingScreen
import org.vpilo.babymonitor.camera.presentation.permissioncheck.CameraPermissionCheckScreen
import org.vpilo.babymonitor.common.BuildInfo
import org.vpilo.babymonitor.common.Logger
import org.vpilo.babymonitor.errorreport.presentation.ErrorReportDialog
import org.vpilo.babymonitor.model.AppRole
import org.vpilo.babymonitor.presentation.AppTheme
import org.vpilo.babymonitor.presentation.snackbar.SnackbarContainer

private const val TAG = "App"

@Composable
fun App() {
    val navController = rememberNavController()
    var isMenuVisible by remember { mutableStateOf(false) }

    LaunchedEffect(navController) {
        Logger.i(TAG) { "Baby monitor ${BuildInfo.VERSION} (${BuildInfo.VERSION_CODE}) ${if (BuildInfo.IS_DEBUG) "debug" else "release"}" }
        navController.currentBackStack.collect { backStack ->
            if (backStack.isEmpty()) return@collect
            Logger.d(TAG) {
                fun NavBackStackEntry.name(): String = destination.route?.substringAfterLast('.') ?: "Root"
                "Navigated to: ${backStack.joinToString(" -> ") { it.name() }}"
            }
        }
    }

    AppTheme {
        fun navigateTo(
            route: Route,
            popUpToRoute: Route?,
        ) {
            Logger.d(TAG) { "Navigating to $route from ${navController.currentDestination?.route}, popUpTo=$popUpToRoute" }
            navController.navigate(route) {
                popUpToRoute?.let { popUpTo(popUpToRoute) { inclusive = false } }
            }
        }

        fun navigateToRoot() {
            Logger.d(TAG) { "Navigating to root from ${navController.currentDestination?.route}" }
            navController.navigate(Route.AppPermissionCheck) {
                popUpTo<Route.RootNavGraph> { inclusive = false }
                launchSingleTop = true
            }
        }

        MainContainer(
            menuOverlay = {
                MenuOverlay(
                    visible = isMenuVisible,
                    onHide = { isMenuVisible = false },
                    onNavigateTo = ::navigateTo,
                )
            },
        ) {
            NavHost(
                navController = navController,
                startDestination = Route.RootNavGraph,
            ) {
                navigation<Route.RootNavGraph>(startDestination = Route.Onboarding) {
                    navigationRoutes(
                        onNavigateUp = {
                            Logger.d(TAG) { "Navigating up from ${navController.currentDestination?.route}" }
                            navController.navigateUp()
                        },
                        onNavigateTo = ::navigateTo,
                        onNavigateUpTo = { route ->
                            Logger.d(TAG) { "Navigating up to $route from ${navController.currentDestination?.route}" }
                            navController.navigate(route) {
                                popUpTo(route) { inclusive = true }
                            }
                        },
                        onNavigateToRoot = ::navigateToRoot,
                        onOpenMenu = { isMenuVisible = true },
                    )
                }
            }

            navController.AppBackHandler(isMenuVisible, onHideMenu = { isMenuVisible = false })
            ErrorReportDialog()
        }
    }
}

@Composable
private fun MainContainer(
    modifier: Modifier = Modifier,
    menuOverlay: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            modifier
                .systemBarsPadding()
                .fillMaxSize(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Top,
    ) {
        SnackbarContainer {
            Box(modifier = Modifier.fillMaxSize()) {
                content()
                menuOverlay()
            }
        }
    }
}

@Suppress("LongMethod")
private fun NavGraphBuilder.navigationRoutes(
    onNavigateTo: (route: Route, popUpTo: Route?) -> Unit = { _, _ -> },
    onNavigateUp: () -> Unit = {},
    onNavigateUpTo: (route: Route) -> Unit = { _ -> },
    onNavigateToRoot: () -> Unit = {},
    onOpenMenu: () -> Unit = {},
) {
    composable<Route.Onboarding> {
        OnboardingScreen(
            onRoleSelected = { role ->
                when (role) {
                    AppRole.SERVER -> {
                        onNavigateTo(Route.CameraPermissionCheck, Route.Onboarding)
                    }

                    AppRole.CLIENT -> {
                        onNavigateTo(Route.CameraSelection(), Route.Onboarding)
                    }

                    AppRole.UNDECIDED -> {
                        onNavigateToRoot()
                    }
                }
            },
        )
    }

    composable<Route.RoleReset> {
        RoleResetScreen(
            onCompleted = {
                onNavigateToRoot()
            },
        )
    }

    composable<Route.AppRoleChooser> {
        AppRoleChoiceScreen(
            onRoleChosen = { role ->
                Logger.d(TAG) { "Role chosen: $role" }
                onNavigateTo(
                    when (role) {
                        AppRole.SERVER -> Route.CameraPermissionCheck
                        AppRole.CLIENT -> Route.CameraSelection()
                        AppRole.UNDECIDED -> error("UNDECIDED role should not be selectable")
                    },
                    null,
                )
            },
        )
    }

    composable<Route.Quit> {
        val quitApplication = LocalQuitApplication.current
        LaunchedEffect(Unit) {
            quitApplication()
        }
    }

    composable<Route.AppPermissionCheck> {
        AppPermissionCheckScreen(
            onAllPermissionsGranted = {
                onNavigateTo(Route.AppRoleChooser, Route.AppPermissionCheck)
            },
        )
    }

    composable<Route.CameraPermissionCheck> {
        CameraPermissionCheckScreen(
            onAllPermissionsGranted = {
                onNavigateTo(Route.ServerHome, null)
            },
            onBackClicked = onNavigateToRoot,
        )
    }

    composable<Route.ServerHome> {
        ServerHomeScreen(
            viewModel = koinViewModel(),
            onMenuClicked = onOpenMenu,
            onPairClicked = {
                onNavigateTo(Route.ServerPairing, null)
            },
        )
    }

    composable<Route.ServerPairing> {
        ServerPairingScreen(
            viewModel = koinViewModel(),
            onBackClicked = onNavigateUp,
        )
    }

    composable<Route.PairedDevices> {
        PairedDevicesScreen(
            viewModel = koinViewModel(),
            onBackClicked = onNavigateUp,
        )
    }

    composable<Route.CameraSelection> { backStackEntry ->
        val args = backStackEntry.toRoute<Route.CameraSelection>()
        CameraSelectionScreen(
            viewModel = koinViewModel(parameters = { parametersOf(args.deviceId) }),
            onConnected = {
                onNavigateTo(Route.ClientHome, null)
            },
            onRequirePairing = { deviceId ->
                onNavigateTo(Route.ClientPairing(deviceId), null)
            },
            onMenuClicked = onOpenMenu,
        )
    }

    composable<Route.ClientPairing> { backStackEntry ->
        val args = backStackEntry.toRoute<Route.ClientPairing>()
        ClientPairingScreen(
            viewModel = koinViewModel(parameters = { parametersOf(args.deviceId) }),
            onPaired = { onNavigateTo(Route.CameraSelection(args.deviceId), Route.ClientPairing(args.deviceId)) },
            onBackClicked = onNavigateUp,
        )
    }

    composable<Route.ClientHome> {
        ClientHomeScreen(
            viewModel = koinViewModel(),
            onDisconnected = {
                onNavigateUpTo(Route.CameraSelection())
            },
            onMenuClicked = onOpenMenu,
        )
    }
}
