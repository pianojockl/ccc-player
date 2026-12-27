package org.pianojockl.cccplayer.ui

import android.net.Uri
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.pianojockl.cccplayer.AppContainer
import org.pianojockl.cccplayer.ui.conferences.ConferencePickerScreen
import org.pianojockl.cccplayer.ui.conferences.ConferencePickerViewModel
import org.pianojockl.cccplayer.ui.event.EventDetailScreen
import org.pianojockl.cccplayer.ui.event.EventDetailViewModel
import org.pianojockl.cccplayer.ui.history.HistoryScreen
import org.pianojockl.cccplayer.ui.history.HistoryViewModel
import org.pianojockl.cccplayer.ui.live.LiveScreen
import org.pianojockl.cccplayer.ui.live.LiveViewModel
import org.pianojockl.cccplayer.ui.recordings.RecordingsScreen
import org.pianojockl.cccplayer.ui.recordings.RecordingsViewModel
import org.pianojockl.cccplayer.ui.search.SearchScreen
import org.pianojockl.cccplayer.ui.search.SearchViewModel

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination("recordings", "Aufzeichnungen", Icons.Filled.VideoLibrary),
    TopLevelDestination("live", "Live", Icons.Filled.LiveTv),
    TopLevelDestination("search", "Suche", Icons.Filled.Search),
    TopLevelDestination("history", "Verlauf", Icons.Filled.History),
)

@Composable
fun CccPlayerApp(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = topLevelDestinations.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topLevelDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = { navController.navigateTopLevel(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label,
                                )
                            },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "recordings",
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            composable("recordings") {
                val viewModel: RecordingsViewModel = viewModel(
                    factory = simpleViewModelFactory {
                        RecordingsViewModel(container.repository, container.settings)
                    },
                )
                RecordingsScreen(
                    viewModel = viewModel,
                    onOpenConference = { navController.navigate("conferences") },
                    onOpenEvent = { slug -> navController.navigate("event/${Uri.encode(slug)}") },
                )
            }
            composable("live") {
                val viewModel: LiveViewModel = viewModel(
                    factory = simpleViewModelFactory { LiveViewModel(container.repository) },
                )
                LiveScreen(viewModel = viewModel)
            }
            composable("search") {
                val viewModel: SearchViewModel = viewModel(
                    factory = simpleViewModelFactory { SearchViewModel(container.repository) },
                )
                SearchScreen(
                    viewModel = viewModel,
                    onOpenEvent = { slug -> navController.navigate("event/${Uri.encode(slug)}") },
                )
            }
            composable("history") {
                val viewModel: HistoryViewModel = viewModel(
                    factory = simpleViewModelFactory { HistoryViewModel(container.repository) },
                )
                HistoryScreen(viewModel = viewModel)
            }
            composable(
                route = "event/{slug}",
                arguments = listOf(navArgument("slug") { type = NavType.StringType }),
            ) { entry ->
                val slug = entry.arguments?.getString("slug").orEmpty()
                val viewModel: EventDetailViewModel = viewModel(
                    factory = simpleViewModelFactory {
                        EventDetailViewModel(container.repository, slug)
                    },
                )
                EventDetailScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable("conferences") {
                val viewModel: ConferencePickerViewModel = viewModel(
                    factory = simpleViewModelFactory {
                        ConferencePickerViewModel(container.repository, container.settings)
                    },
                )
                ConferencePickerScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
