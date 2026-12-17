package com.coctracker.app

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

@Composable
fun App(vm: MainViewModel = viewModel()) {
    val session by vm.session.collectAsStateWithLifecycle()
    // হালনাগাদে ঝিলিক এড়াতে শুধু ধরন বদলালে ক্রসফেড হয়
    val kind = when (session) {
        Session.Loading -> 0
        Session.LoggedOut -> 1
        is Session.In -> 2
    }
    Crossfade(kind, label = "session") { k ->
        when (k) {
            0 -> Box(Modifier.fillMaxSize().background(Pal.Night))
            1 -> LoginScreen(vm, onCancel = null, onDone = {})
            else -> (session as? Session.In)?.let { MainNav(vm, it) }
        }
    }
}

private data class BarTab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    BarTab("home", "হোম", Icons.Default.Home),
    BarTab("builder", "বিল্ডার", Icons.Default.Build),
    BarTab("clan", "ক্ল্যান", ShieldIcon),
    BarTab("account", "অ্যাকাউন্ট", Icons.Default.Person),
)

/** বটম ট্যাব থেকে আরেক ট্যাবে গেলে স্লাইড নয়, শুধু ফেড */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean {
    val from = initialState.destination.route
    val to = targetState.destination.route
    return tabs.any { it.route == from } && tabs.any { it.route == to }
}

@Composable
private fun BottomBar(route: String?, onTab: (String) -> Unit) {
    Column {
    HorizontalDivider(color = Pal.Line.copy(alpha = 0.7f))
    NavigationBar(containerColor = Pal.Panel, contentColor = Pal.Text, tonalElevation = 0.dp) {
        tabs.forEach { t ->
            NavigationBarItem(
                selected = route == t.route,
                onClick = { onTab(t.route) },
                icon = { Icon(t.icon, contentDescription = t.label) },
                label = { Text(t.label, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Pal.OnGold,
                    selectedTextColor = Pal.Gold,
                    indicatorColor = Pal.Gold,
                    unselectedIconColor = Pal.TextLo,
                    unselectedTextColor = Pal.TextLo,
                ),
            )
        }
    }
    }
}

@Composable
private fun MainNav(vm: MainViewModel, session: Session.In) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = route != null && tabs.any { it.route == route }
    val active = session.active.tag

    // নিজের প্রোফাইল একবার লোড হয়ে হোম, বিল্ডার, ক্ল্যান ও অ্যাকাউন্ট ট্যাব ব্যবহার করে
    LaunchedEffect(active) { vm.loadMe(active) }

    val goTab: (String) -> Unit = { r ->
        nav.navigate(r) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openSearch: () -> Unit = { nav.navigate("search") }
    val openPlayer: (String) -> Unit = { nav.navigate("player/$it") }
    val openClan: (String) -> Unit = { nav.navigate("clan/$it") }

    Scaffold(
        containerColor = Pal.Night,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = showBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) { BottomBar(route, goTab) }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner).consumeWindowInsets(inner)) {
            NavHost(
                nav, startDestination = "home",
                enterTransition = {
                    if (isTabSwitch()) fadeIn(tween(240, delayMillis = 60))
                    else fadeIn(tween(240)) + slideInHorizontally(tween(320)) { it / 6 }
                },
                exitTransition = {
                    if (isTabSwitch()) fadeOut(tween(120))
                    else fadeOut(tween(200)) + slideOutHorizontally(tween(320)) { -it / 10 }
                },
                popEnterTransition = { fadeIn(tween(240)) + slideInHorizontally(tween(320)) { -it / 10 } },
                popExitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(320)) { it / 6 } },
            ) {
                composable("home") { MyVillageScreen(vm, active, HOME, openSearch, openClan) }
                composable("builder") { MyVillageScreen(vm, active, BUILDER, openSearch, openClan) }
                composable("clan") { MyClanScreen(vm, active, openSearch, openPlayer) }
                composable("account") {
                    AccountScreen(vm, session, onSearch = openSearch, onAddAccount = { nav.navigate("add") })
                }
                composable("search") {
                    SearchScreen(vm, onBack = { nav.popBackStack() }, onPlayer = openPlayer, onClan = openClan)
                }
                composable("add") {
                    LoginScreen(vm, onCancel = { nav.popBackStack() }, onDone = { nav.popBackStack() })
                }
                composable("player/{tag}") { e ->
                    PlayerScreen(
                        vm, e.arguments?.getString("tag").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onClan = openClan,
                    )
                }
                composable("clan/{tag}") { e ->
                    ClanScreen(
                        vm, e.arguments?.getString("tag").orEmpty(),
                        onBack = { nav.popBackStack() },
                        onSearch = null,
                        onPlayer = openPlayer,
                    )
                }
            }
        }
    }
}
