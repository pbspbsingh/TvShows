package com.pbs.tvshows.ui.navigation

import android.util.Base64
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pbs.tvshows.ui.detail.DetailScreen
import com.pbs.tvshows.ui.home.HomeScreen
import com.pbs.tvshows.ui.player.PlayerScreen

object TvShowsDestinations {
    const val HOME = "home"
    const val SHOW = "show/{showSlug}"
    const val PLAYER = "player/{episode}"

    const val ARG_SHOW_SLUG = "showSlug"
    const val ARG_EPISODE = "episode"

    fun show(showSlug: String) = "show/$showSlug"

    /** Episode URLs contain slashes and colons; base64url keeps them route-safe. */
    fun player(episodeUrl: String): String {
        val encoded = Base64.encodeToString(
            episodeUrl.toByteArray(),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        return "player/$encoded"
    }
}

@Composable
fun TvShowsNavGraph(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            Log.d("TvShowsNav", "Destination=${destination.route}")
        }
        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }

    NavHost(
        navController = navController,
        startDestination = TvShowsDestinations.HOME,
        modifier = modifier,
    ) {
        composable(TvShowsDestinations.HOME) {
            HomeScreen(
                onShowClick = { showSlug ->
                    navController.navigate(TvShowsDestinations.show(showSlug))
                },
            )
        }
        composable(
            route = TvShowsDestinations.SHOW,
            arguments = listOf(
                navArgument(TvShowsDestinations.ARG_SHOW_SLUG) { type = NavType.StringType },
            ),
        ) {
            DetailScreen(
                onEpisodeClick = { episodeUrl ->
                    navController.navigate(TvShowsDestinations.player(episodeUrl))
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = TvShowsDestinations.PLAYER,
            arguments = listOf(
                navArgument(TvShowsDestinations.ARG_EPISODE) { type = NavType.StringType },
            ),
        ) {
            PlayerScreen(onBack = { navController.popBackStack() })
        }
    }
}
