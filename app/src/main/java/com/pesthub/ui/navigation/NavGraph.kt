package com.pesthub.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.*
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.pesthub.ui.screens.catalog.CatalogScreen
import com.pesthub.ui.screens.detail.DetailScreen
import com.pesthub.ui.screens.home.HomeScreen
import com.pesthub.ui.screens.scan.ScanScreen
import com.pesthub.ui.theme.*

@Composable
fun PestHubNavGraph() {
    val navController = rememberNavController()
    val backStack     by navController.currentBackStackEntryAsState()
    val currentRoute  = backStack?.destination?.route

    val showBottomBar = currentRoute in listOf(Routes.HOME, Routes.CATALOG)

    Scaffold(
        containerColor = BackgroundPrimary,
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter   = slideInVertically { it },
                exit    = slideOutVertically { it }
            ) {
                PestHubBottomBar(
                    currentRoute = currentRoute,
                    onHome       = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState    = true
                        }
                    },
                    onScan    = { navController.navigate(Routes.SCAN) },
                    onCatalog = {
                        navController.navigate(Routes.CATALOG) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState    = true
                        }
                    }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController    = navController,
            startDestination = Routes.HOME,
            modifier         = Modifier.padding(padding),
            enterTransition  = {
                fadeIn(tween(200)) + slideInHorizontally(tween(200)) { it / 10 }
            },
            exitTransition   = { fadeOut(tween(180)) },
            popEnterTransition  = { fadeIn(tween(200)) },
            popExitTransition   = {
                fadeOut(tween(180)) + slideOutHorizontally(tween(200)) { it / 10 }
            }
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onScanClick   = { navController.navigate(Routes.SCAN) },
                    onDetailClick = { label ->
                        navController.navigate(Routes.detailRoute(label))
                    }
                )
            }
            composable(Routes.SCAN) {
                ScanScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onDetailClick  = { label ->
                        navController.navigate(Routes.detailRoute(label))
                    }
                )
            }
            composable(Routes.CATALOG) {
                CatalogScreen(
                    onDetailClick = { label ->
                        navController.navigate(Routes.detailRoute(label))
                    }
                )
            }
            composable(
                route     = Routes.DETAIL,
                arguments = listOf(navArgument("pestLabel") {
                    type = NavType.StringType
                })
            ) { backStackEntry ->
                val label = backStackEntry.arguments?.getString("pestLabel") ?: ""
                DetailScreen(
                    pestLabel      = label,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun PestHubBottomBar(
    currentRoute : String?,
    onHome       : () -> Unit,
    onScan       : () -> Unit,
    onCatalog    : () -> Unit
) {
    NavigationBar(
        containerColor = SurfaceCard,
        tonalElevation = 0.dp,
        modifier       = Modifier.clip(
            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        )
    ) {
        // Beranda
        NavigationBarItem(
            selected = currentRoute == Routes.HOME,
            onClick  = onHome,
            icon = {
                Icon(
                    imageVector = if (currentRoute == Routes.HOME)
                        Icons.Filled.Home else Icons.Outlined.Home,
                    contentDescription = "Beranda"
                )
            },
            label  = { Text("Beranda", style = MaterialTheme.typography.labelSmall) },
            colors = navItemColors(currentRoute == Routes.HOME)
        )

        // Scan (center)
        NavigationBarItem(
            selected = currentRoute == Routes.SCAN,
            onClick  = onScan,
            icon = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier         = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (currentRoute == Routes.SCAN) BrandGreen
                            else BrandGreen.copy(alpha = 0.15f)
                        )
                ) {
                    Icon(
                        imageVector        = Icons.Filled.PhotoCamera,
                        contentDescription = "Scan",
                        tint               = if (currentRoute == Routes.SCAN)
                            Color.Black else BrandGreen,
                        modifier           = Modifier.size(24.dp)
                    )
                }
            },
            label  = {
                Text(
                    "Scan",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (currentRoute == Routes.SCAN) BrandGreen else TextMuted
                )
            },
            colors = navItemColors(currentRoute == Routes.SCAN)
        )

        // Katalog
        NavigationBarItem(
            selected = currentRoute == Routes.CATALOG,
            onClick  = onCatalog,
            icon = {
                Icon(
                    imageVector = if (currentRoute == Routes.CATALOG)
                        Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                    contentDescription = "Katalog"
                )
            },
            label  = { Text("Katalog", style = MaterialTheme.typography.labelSmall) },
            colors = navItemColors(currentRoute == Routes.CATALOG)
        )
    }
}

@Composable
private fun navItemColors(selected: Boolean) = NavigationBarItemDefaults.colors(
    selectedIconColor   = BrandGreen,
    selectedTextColor   = BrandGreen,
    unselectedIconColor = TextMuted,
    unselectedTextColor = TextMuted,
    indicatorColor      = BackgroundPrimary
)