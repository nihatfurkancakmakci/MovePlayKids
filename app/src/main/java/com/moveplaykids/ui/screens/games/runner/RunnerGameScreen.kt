package com.moveplaykids.ui.screens.games.runner

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moveplaykids.ui.components.CameraPreviewView
import com.moveplaykids.ui.components.KidsActionButton
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.MintGreen
import com.moveplaykids.ui.theme.SunYellow
import kotlin.math.sin

@Composable
fun RunnerGameScreen(
    onBack: () -> Unit,
    viewModel: RunnerGameViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.startGame() }
    DisposableEffect(Unit) {
        onDispose { viewModel.pauseGame() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Arka kamera — vücut hareketi takibi
        CameraPreviewView(
            onFrameAvailable = { imageProxy -> viewModel.onFrame(imageProxy) },
            modifier = Modifier.fillMaxSize(),
        )

        // Oyun Canvas'ı — yarı saydam overlay
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    viewModel.setScreenSize(size.width.toFloat(), size.height.toFloat())
                },
        ) {
            // Yarı saydam arka plan
            drawRect(Color.Black.copy(alpha = 0.55f))

            val laneWidth = size.width / 3f

            // Şerit çizgileri
            drawLaneLines(laneWidth)

            // Engeller
            state.obstacleList.forEach { obs ->
                val obsX = laneWidth * obs.lane + laneWidth / 2f - obs.width / 2f
                drawRoundRect(
                    color = Coral,
                    topLeft = Offset(obsX, obs.y),
                    size = Size(obs.width, obs.height),
                    cornerRadius = CornerRadius(12f),
                )
                // Tehlike işareti
                drawCircle(
                    color = Color.White,
                    radius = 14f,
                    center = Offset(obsX + obs.width / 2f, obs.y + obs.height / 2f),
                )
            }

            // Altınlar
            state.coinList.forEach { coin ->
                if (!coin.collected) {
                    val coinX = laneWidth * coin.lane + laneWidth / 2f
                    drawCircle(
                        color = SunYellow,
                        radius = 22f,
                        center = Offset(coinX, coin.y),
                    )
                    drawCircle(
                        color = Color(0xFFFFB300),
                        radius = 14f,
                        center = Offset(coinX, coin.y),
                    )
                }
            }

            // Karakter
            val charX = state.characterX * size.width
            val charY = state.characterY * size.height
            val jumpOffset = if (state.isJumping) -sin(state.jumpPhase * Math.PI.toFloat()) * 120f else 0f
            val charHeight = if (state.isDucking) 50f else 110f

            drawCharacter(charX, charY + jumpOffset, charHeight, MintGreen)
        }

        // HUD — Üst bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(12.dp)
                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Skor
            Text(
                text = "⭐ ${state.score}",
                color = SunYellow,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
            // Mesafe
            Text(
                text = "📏 ${state.distance}m",
                color = Color.White,
                fontSize = 18.sp,
            )
            // Altınlar
            Text(
                text = "🪙 ${state.coins}",
                color = Color(0xFFFFD700),
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
            // Canlar
            Text(
                text = "❤️".repeat(state.lives),
                fontSize = 20.sp,
            )
        }

        // Şerit göstergesi — alt kısım
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val lanes = listOf("⬅️ Sol", "⬆️ Orta", "➡️ Sağ")
            val closestLane = (state.characterX * 3).toInt().coerceIn(0, 2)
            lanes.forEachIndexed { i, label ->
                Text(
                    text = label,
                    color = if (closestLane == i) SunYellow else Color.White.copy(alpha = 0.5f),
                    fontWeight = if (closestLane == i) FontWeight.Bold else FontWeight.Normal,
                    fontSize = if (closestLane == i) 18.sp else 14.sp,
                )
            }
        }

        // Oyun Sonu
        if (state.isGameOver) {
            GameOverOverlay(
                score = state.score,
                distance = state.distance,
                coins = state.coins,
                onRestart = { viewModel.startGame() },
                onBack = onBack,
            )
        }
    }
}

private fun DrawScope.drawLaneLines(laneWidth: Float) {
    for (i in 1..2) {
        val x = laneWidth * i
        // Kesikli şerit çizgileri
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = Color.White.copy(alpha = 0.3f),
                start = Offset(x, y),
                end = Offset(x, y + 30f),
                strokeWidth = 3f,
            )
            y += 60f
        }
    }
}

private fun DrawScope.drawCharacter(x: Float, y: Float, height: Float, color: Color) {
    // Gövde
    drawRoundRect(
        color = color,
        topLeft = Offset(x - 30f, y - height),
        size = Size(60f, height),
        cornerRadius = CornerRadius(16f),
    )
    // Kafa
    drawCircle(
        color = color,
        radius = 24f,
        center = Offset(x, y - height - 16f),
    )
    // Gözler
    drawCircle(color = Color.White, radius = 6f, center = Offset(x - 8f, y - height - 18f))
    drawCircle(color = Color.White, radius = 6f, center = Offset(x + 8f, y - height - 18f))
    drawCircle(color = Color.Black, radius = 3f, center = Offset(x - 8f, y - height - 18f))
    drawCircle(color = Color.Black, radius = 3f, center = Offset(x + 8f, y - height - 18f))
}

@Composable
private fun GameOverOverlay(
    score: Int,
    distance: Int,
    coins: Int,
    onRestart: () -> Unit,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF1A1A2E), Color(0xFF16213E))),
                    RoundedCornerShape(32.dp),
                )
                .padding(32.dp),
        ) {
            Text("🏁", fontSize = 56.sp)
            Text("Koşu Bitti!", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("⭐ Skor: $score", color = SunYellow, fontSize = 22.sp)
            Text("📏 Mesafe: ${distance}m", color = Color.White, fontSize = 18.sp)
            Text("🪙 Altın: $coins", color = Color(0xFFFFD700), fontSize = 18.sp)

            Spacer(Modifier.height(8.dp))

            KidsActionButton(
                text = "Tekrar Oyna! 🔄",
                onClick = onRestart,
                color = MintGreen,
                modifier = Modifier.fillMaxWidth(),
            )
            KidsActionButton(
                text = "Geri Dön ⬅️",
                onClick = onBack,
                color = Color(0xFFB0BEC5),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
