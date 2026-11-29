package org.vpilo.babymonitor.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.vpilo.babymonitor.app.navigation.Route

@Composable
internal fun NavHostController.AppBackHandler(
    isMenuVisible: Boolean,
    onHideMenu: () -> Unit,
) {
    val backStackEntry by currentBackStackEntryAsState()
    val allowsBack =
        backStackEntry
            ?.destination
            ?.let {
                it.hasRoute<Route.ServerPairing>() ||
                    it.hasRoute<Route.PairedDevices>() ||
                    it.hasRoute<Route.ClientPairing>()
            } ?: false
    val isBackHandlingOverrideEnabled =
        when {
            isMenuVisible -> true
            allowsBack -> false
            else -> true
        }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = isBackHandlingOverrideEnabled,
        onBackCompleted = {
            if (isMenuVisible) onHideMenu()
        },
    )
}
