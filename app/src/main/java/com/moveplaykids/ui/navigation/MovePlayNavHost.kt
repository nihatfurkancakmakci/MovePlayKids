package com.moveplaykids.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.moveplaykids.ui.screens.explore.ExploreScreen
import com.moveplaykids.ui.screens.games.balloon.BalloonGameScreen
import com.moveplaykids.ui.screens.games.dodge.DodgeGameScreen
import com.moveplaykids.ui.screens.games.runner.RunnerGameScreen
import com.moveplaykids.ui.screens.games.selection.GameSelectionScreen
import com.moveplaykids.ui.screens.games.tetris.TetrisGameScreen
import com.moveplaykids.ui.screens.home.HomeScreen
import com.moveplaykids.ui.screens.parent.ParentScreen
import com.moveplaykids.ui.screens.scores.ScoresScreen

@Composable
fun MovePlayNavHost(cameraGranted: Boolean = true) {

    // Kamera izni yoksa bilgi ekranı göster
    if (!cameraGranted) {
        NoCameraPermissionScreen()
        return
    }

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        enterTransition = { slideInHorizontally { it } + fadeIn() },
        exitTransition = { slideOutHorizontally { -it } + fadeOut() },
        popEnterTransition = { slideInHorizontally { -it } + fadeIn() },
        popExitTransition = { slideOutHorizontally { it } + fadeOut() },
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onGamesClick = { navController.navigate(Screen.GameSelection.route) },
                onExploreClick = { navController.navigate(Screen.Explore.route) },
                onScoresClick = { navController.navigate(Screen.Scores.route) },
                onParentClick = { navController.navigate(Screen.Parent.route) },
            )
        }

        composable(Screen.Scores.route) {
            ScoresScreen(onBack = { navController.popBackStack() })
        }

        composable(Screen.GameSelection.route) {
            GameSelectionScreen(
                onGameSelected = { gameId ->
                    navController.navigate(gameId.toGameRoute())
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Screen.BalloonGame.route) {
            BalloonGameScreen(onBack = { navController.popBackStack() })
        }

        composable(Screen.RunnerGame.route) {
            RunnerGameScreen(onBack = { navController.popBackStack() })
        }

        composable(Screen.DodgeGame.route) {
            DodgeGameScreen(onBack = { navController.popBackStack() })
        }

        composable(Screen.TetrisGame.route) {
            TetrisGameScreen(onBack = { navController.popBackStack() })
        }

        composable(Screen.Explore.route) {
            ExploreScreen(
                onBack = { navController.popBackStack() },
                onGameTriggered = { gameId ->
                    navController.navigate(gameId.toGameRoute())
                },
            )
        }

        composable(Screen.Parent.route) {
            ParentScreen(onBack = { navController.popBackStack() })
        }
    }
}

private fun String.toGameRoute(): String = when (this) {
    "balloon_pop", Screen.BalloonGame.route -> Screen.BalloonGame.route
    "endless_runner", "runner", Screen.RunnerGame.route -> Screen.RunnerGame.route
    "dodge_game", "dodge", Screen.DodgeGame.route -> Screen.DodgeGame.route
    "tetris_blocks", Screen.TetrisGame.route -> Screen.TetrisGame.route
    else -> Screen.BalloonGame.route
}

@Composable
private fun NoCameraPermissionScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A237E), Color(0xFF283593)))),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("📷", fontSize = 72.sp)
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Kamera İzni Gerekli",
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "MovePlay Kids, hareketlerini takip etmek\niçin kameraya ihtiyaç duyar.\n\nLütfen Ayarlar'dan kamera iznini ver.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
    }
}
