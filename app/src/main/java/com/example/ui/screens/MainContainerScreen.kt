package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.theme.CarthageBackground
import com.example.ui.theme.CarthageGold
import com.example.ui.theme.CarthageMuted
import com.example.ui.theme.CarthageSurface
import com.example.ui.viewmodels.MainViewModel

sealed class AppDestination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Home : AppDestination("home", "Disk", Icons.Default.MusicNote)
    object Library : AppDestination("library", "Library", Icons.Default.LibraryMusic)
    object VoyageStats : AppDestination("voyage_stats", "Stats", Icons.Default.Analytics)
    object Queue : AppDestination("queue", "Queue", Icons.Default.Sort)
    object Settings : AppDestination("settings", "Settings", Icons.Default.Settings)
}

// Home, Library, VoyageStats, and Settings are shown in bottom bar / navigation rail footer.
// Playlists are removed entirely, and Queue is accessible via a button on Now Playing.
val footerDestinations = listOf(
    AppDestination.Home,
    AppDestination.Library,
    AppDestination.VoyageStats,
    AppDestination.Settings
)

@Composable
fun MainContainerScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Adaptive Sizing Check
    val configuration = LocalConfiguration.current
    val isWidescreen = configuration.screenWidthDp >= 600

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(CarthageBackground),
        color = Color.Transparent
    ) {
        if (isWidescreen) {
            // WIDESCREEN TABLET / FOLDABLE SYSTEM (Uses side NavigationRail)
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = CarthageSurface,
                    contentColor = CarthageMuted,
                    header = {
                        Icon(
                            imageVector = Icons.Default.Grain,
                            contentDescription = "Carthage Logo",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(32.dp).padding(vertical = 12.dp)
                        )
                    },
                    modifier = Modifier.testTag("wide_nav_rail").windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    footerDestinations.forEach { dest ->
                        val isSelected = currentDestination?.route == dest.route
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = { navigateToSection(navController, dest.route) },
                            icon = { Icon(imageVector = dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Color.Black,
                                selectedTextColor = MaterialTheme.colorScheme.secondary,
                                indicatorColor = MaterialTheme.colorScheme.secondary,
                                unselectedIconColor = CarthageMuted,
                                unselectedTextColor = CarthageMuted
                            ),
                            modifier = Modifier.testTag("nav_item_${dest.route}")
                        )
                    }
                }
                
                // Content NavHost area
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    CarthagicNavHost(navController = navController, viewModel = viewModel)
                }
            }
        } else {
            // COMPACT MOBILE PHONE LAYOUT (Uses standard Bottom NavigationBar)
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    NavigationBar(
                        containerColor = CarthageSurface,
                        contentColor = CarthageMuted,
                        tonalElevation = 8.dp,
                        modifier = Modifier.testTag("phone_bottom_nav")
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        footerDestinations.forEach { dest ->
                            val isSelected = currentDestination?.route == dest.route
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { navigateToSection(navController, dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.Black,
                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                    indicatorColor = MaterialTheme.colorScheme.secondary,
                                    unselectedIconColor = CarthageMuted,
                                    unselectedTextColor = CarthageMuted
                                ),
                                modifier = Modifier.testTag("nav_item_${dest.route}")
                            )
                        }
                    }
                }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = paddingValues.calculateBottomPadding())
                ) {
                    CarthagicNavHost(navController = navController, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun CarthagicNavHost(
    navController: NavHostController,
    viewModel: MainViewModel
) {
    NavHost(
        navController = navController,
        startDestination = AppDestination.Home.route,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(
            route = AppDestination.Home.route,
            enterTransition = { fadeIn(animationSpec = tween(150)) },
            exitTransition = { fadeOut(animationSpec = tween(150)) }
        ) {
            HomeScreen(
                viewModel = viewModel,
                onNavigateToQueue = { navController.navigate(AppDestination.Queue.route) }
            )
        }
        
        composable(
            route = AppDestination.Library.route,
            enterTransition = { fadeIn(animationSpec = tween(150)) },
            exitTransition = { fadeOut(animationSpec = tween(150)) }
        ) {
            LibraryScreen(viewModel = viewModel)
        }

        composable(
            route = AppDestination.VoyageStats.route,
            enterTransition = { fadeIn(animationSpec = tween(150)) },
            exitTransition = { fadeOut(animationSpec = tween(150)) }
        ) {
            StatsScreen(viewModel = viewModel)
        }
        
        composable(
            route = AppDestination.Queue.route,
            enterTransition = { slideInVertically(animationSpec = tween(220)) { it } + fadeIn(animationSpec = tween(220)) },
            exitTransition = { slideOutVertically(animationSpec = tween(220)) { it } + fadeOut(animationSpec = tween(220)) }
        ) {
            QueueScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable(
            route = AppDestination.Settings.route,
            enterTransition = { fadeIn(animationSpec = tween(150)) },
            exitTransition = { fadeOut(animationSpec = tween(150)) }
        ) {
            SettingsScreen(viewModel = viewModel)
        }
    }
}

private fun navigateToSection(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
