package com.darkyellowstudios.localflix.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.darkyellowstudios.localflix.data.remote.ServerDiscovery
import com.darkyellowstudios.localflix.data.repo.AuthRepository
import com.darkyellowstudios.localflix.data.sample.SampleData
import com.darkyellowstudios.localflix.model.AppError
import com.darkyellowstudios.localflix.model.Movie
import com.darkyellowstudios.localflix.model.UserProfile
import com.darkyellowstudios.localflix.ui.components.StateContent
import com.darkyellowstudios.localflix.ui.components.StateViewModel
import com.darkyellowstudios.localflix.ui.components.UiState
import com.darkyellowstudios.localflix.ui.components.userMessage
import com.darkyellowstudios.localflix.ui.screens.LibraryScreen
import com.darkyellowstudios.localflix.ui.screens.LoginScreen
import com.darkyellowstudios.localflix.ui.screens.PlayerScreen
import com.darkyellowstudios.localflix.ui.screens.ProfileScreen
import com.darkyellowstudios.localflix.ui.screens.SplashScreen
import org.koin.compose.koinInject

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val auth = koinInject<AuthRepository>()

    // A rejected token anywhere in the app clears the back stack and returns to Who's watching.
    LaunchedEffect(auth) {
        auth.sessionExpired.collect {
            navController.navigate(Route.Profiles(sessionExpired = true)) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    NavHost(navController = navController, startDestination = Route.Splash) {
        composable<Route.Splash> {
            val discovery = koinInject<ServerDiscovery>()
            SplashScreen(
                onReady = {
                    // TODO(LF-14/LF-15): server picker and saved-server restore use this result
                    println("Localflix discovered ${discovery.discover()}")
                    navController.navigate(Route.Login) {
                        popUpTo<Route.Splash> { inclusive = true }
                    }
                },
            )
        }
        composable<Route.Login> {
            val vm = viewModel { StateViewModel<Unit>() }
            val state by vm.state.collectAsState()
            LaunchedEffect(state) {
                if (state is UiState.Content) {
                    navController.navigate(Route.Profiles()) { popUpTo<Route.Login> { inclusive = true } }
                }
            }
            // TODO(Phase 2): AuthRepository.login with the server URL
            LoginScreen(state = state, onSubmit = { _, user, password -> vm.run { SampleData.signIn(user, password) } })
        }
        composable<Route.Profiles> { entry ->
            val vm = viewModel { StateViewModel<List<UserProfile>> { SampleData.profiles() } }
            val state by vm.state.collectAsState()
            StateContent(state, vm::retry) { profiles ->
                ProfileScreen(
                    profiles = profiles,
                    onProfileSelected = { navController.navigate(Route.Home) },
                    notice = AppError.Unauthorized().userMessage().second
                        .takeIf { entry.toRoute<Route.Profiles>().sessionExpired },
                )
            }
        }
        composable<Route.Home> {
            val vm = viewModel { StateViewModel<List<Movie>> { SampleData.movies() } }
            val state by vm.state.collectAsState()
            StateContent(state, vm::retry) { movies ->
                LibraryScreen(movies, onMovieSelected = { movie -> navController.navigate(Route.Details(movie.id)) })
            }
        }
        composable<Route.Details> { entry ->
            val movieId = entry.toRoute<Route.Details>().movieId
            val vm = viewModel { StateViewModel<Movie> { SampleData.movie(movieId) } }
            val state by vm.state.collectAsState()
            StateContent(state, vm::retry, secondaryLabel = "Back", onSecondary = { navController.popBackStack() }) { movie ->
                PlayerScreen(movie = movie, onBack = { navController.popBackStack() })
            }
        }
    }
}
