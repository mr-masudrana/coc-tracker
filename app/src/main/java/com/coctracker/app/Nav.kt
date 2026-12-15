package com.coctracker.app

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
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

@Composable
private fun MainNav(vm: MainViewModel, session: Session.In) {
    val nav = rememberNavController()
    NavHost(
        nav, startDestination = "home",
        enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 8 } },
        exitTransition = { fadeOut(tween(160)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(160)) + slideOutHorizontally(tween(240)) { it / 8 } },
    ) {
        composable("home") {
            HomeScreen(
                vm, session,
                onPlayer = { nav.navigate("player/$it") },
                onClan = { nav.navigate("clan/$it") },
                onAddAccount = { nav.navigate("add") },
            )
        }
        composable("add") {
            LoginScreen(vm, onCancel = { nav.popBackStack() }, onDone = { nav.popBackStack() })
        }
        composable("player/{tag}") { e ->
            PlayerScreen(
                vm, e.arguments?.getString("tag").orEmpty(),
                onBack = { nav.popBackStack() },
                onClan = { nav.navigate("clan/$it") },
            )
        }
        composable("clan/{tag}") { e ->
            ClanScreen(
                vm, e.arguments?.getString("tag").orEmpty(),
                onBack = { nav.popBackStack() },
                onPlayer = { nav.navigate("player/$it") },
            )
        }
    }
}
