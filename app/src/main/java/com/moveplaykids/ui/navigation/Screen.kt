package com.moveplaykids.ui.navigation

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object GameSelection : Screen("game_selection")
    data object Scores : Screen("scores")
    data object BalloonGame : Screen("balloon_game")
    data object RunnerGame : Screen("runner_game")
    data object DodgeGame : Screen("dodge_game")
    data object TetrisGame : Screen("tetris_game")
    data object Explore : Screen("explore")
    data object Parent : Screen("parent")
    data object Onboarding : Screen("onboarding")
}
