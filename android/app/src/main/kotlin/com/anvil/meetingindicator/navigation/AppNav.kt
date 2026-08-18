package com.anvil.meetingindicator.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.anvil.meetingindicator.MeetingIndicatorApp
import com.anvil.meetingindicator.ui.screens.discovery.DiscoveryScreen
import com.anvil.meetingindicator.ui.screens.home.HomeScreen
import com.anvil.meetingindicator.ui.screens.settings.SettingsScreen
import com.anvil.meetingindicator.ui.theme.Anvil
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

private object Routes {
    const val DISCOVERY = "discovery"
    const val HOME = "home"
    const val SETTINGS = "settings"
}

/** Top-level navigation host. Picks the initial route from saved host. */
@Composable
fun AppNav(app: MeetingIndicatorApp) {
    val boot by produceState<BootState>(BootState.Loading, app) {
        value = BootState.Ready(savedHost = app.hostStore.host.firstOrNull())
    }

    when (val b = boot) {
        BootState.Loading -> Splash()
        is BootState.Ready -> {
            val navController = rememberNavController()
            val scope = rememberCoroutineScope()
            val start = if (b.savedHost.isNullOrEmpty()) Routes.DISCOVERY else Routes.HOME

            NavHost(navController = navController, startDestination = start) {
                composable(Routes.DISCOVERY) {
                    DiscoveryScreen(
                        onConnected = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.DISCOVERY) { inclusive = true }
                            }
                        },
                    )
                }
                composable(Routes.HOME) {
                    HomeScreen(
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onForget = {
                            // Clear saved host so the next boot lands at
                            // discovery. Navigate immediately for snappy UX.
                            scope.launch { app.hostStore.clear() }
                            navController.navigate(Routes.DISCOVERY) {
                                popUpTo(Routes.HOME) { inclusive = true }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Splash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Anvil.colors.ink0),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Text(
            "// anvil",
            style = Anvil.type.monoComment,
            color = Anvil.colors.fg2,
        )
    }
}

private sealed interface BootState {
    data object Loading : BootState
    data class Ready(val savedHost: String?) : BootState
}
