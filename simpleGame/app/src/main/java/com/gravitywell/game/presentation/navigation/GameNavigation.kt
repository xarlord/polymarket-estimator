package com.gravitywell.game.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gravitywell.game.presentation.game.GameScreen
import com.gravitywell.game.presentation.mainmenu.MainMenuScreen
import com.gravitywell.game.presentation.results.ResultsScreen

/**
 * Navigation routes for the game.
 */
sealed class Screen(val route: String) {
    object MainMenu : Screen("main_menu")
    object Game : Screen("game")
    object Results : Screen("results") {
        fun createRoute(score: Int, isHighScore: Boolean = false) = "results/$score?isHighScore=$isHighScore"
    }
}

/**
 * Main navigation host for the game.
 */
@Composable
fun GameNavigation(
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.MainMenu.route
    ) {
        composable(Screen.MainMenu.route) {
            MainMenuScreen(
                onStartGame = {
                    navController.navigate(Screen.Game.route) {
                        popUpTo(Screen.MainMenu.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Game.route) {
            GameScreen(
                onGameOver = { score, isHighScore ->
                    navController.navigate(Screen.Results.createRoute(score, isHighScore))
                }
            )
        }

        composable(
            route = "results/{score}?isHighScore={isHighScore}"
        ) { backStackEntry ->
            val scoreString = backStackEntry.arguments?.getString("score")
            val isHighScoreString = backStackEntry.arguments?.getString("isHighScore")
            val score = scoreString?.toIntOrNull() ?: 0
            val isHighScore = isHighScoreString?.toBoolean() ?: false

            ResultsScreen(
                score = score,
                isHighScore = isHighScore,
                onPlayAgain = {
                    navController.navigate(Screen.Game.route) {
                        popUpTo(Screen.Results.route) { inclusive = true }
                    }
                },
                onMainMenu = {
                    navController.navigate(Screen.MainMenu.route) {
                        popUpTo(Screen.Results.route) { inclusive = true }
                    }
                }
            )
        }
    }
}
