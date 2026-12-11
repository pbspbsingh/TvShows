package com.pbs.tvshows.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
    const val SHOW = "show/{showId}"
    const val PLAYER = "player/{episodeId}"

    const val ARG_SHOW_ID = "showId"
    const val ARG_EPISODE_ID = "episodeId"

    fun show(showId: Long) = "show/$showId"
    fun player(episodeId: Long) = "player/$episodeId"
}

@Composable
fun TvShowsNavGraph(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = TvShowsDestinations.HOME,
        modifier = modifier,
    ) {
        composable(TvShowsDestinations.HOME) {
            HomeScreen(
                onShowClick = { showId ->
                    navController.navigate(TvShowsDestinations.show(showId))
                },
            )
        }
        composable(
            route = TvShowsDestinations.SHOW,
            arguments = listOf(
                navArgument(TvShowsDestinations.ARG_SHOW_ID) { type = NavType.LongType },
            ),
        ) {
            DetailScreen(
                onEpisodeClick = { episodeId ->
                    navController.navigate(TvShowsDestinations.player(episodeId))
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(
            route = TvShowsDestinations.PLAYER,
            arguments = listOf(
                navArgument(TvShowsDestinations.ARG_EPISODE_ID) { type = NavType.LongType },
            ),
        ) {
            PlayerScreen(onBack = { navController.popBackStack() })
        }
    }
}