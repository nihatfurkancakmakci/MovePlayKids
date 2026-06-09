package com.moveplaykids.ui.screens.games.dodge

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moveplaykids.domain.model.LeanDirection
import com.moveplaykids.ui.components.CameraPreviewView
import com.moveplaykids.ui.components.GameCountdown
import com.moveplaykids.ui.components.GameOverDialog
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.SunYellow
import com.moveplaykids.ui.theme.Turquoise

@Composable
fun DodgeGameScreen(
    onBack: () -> Unit,
    viewModel: DodgeGameViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { viewModel.pauseGame() }
    }

    if (!state.isRunning && !state.isGameOver) {
        GameCountdown(onCountdownFinished = { viewModel.startGame() })
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                viewModel.setScreenSize(size.width.toFloat(), size.height.toFloat())
            },
    ) {
        // ── Kamera arka plan ──────────────────────────────────────────────
        CameraPreviewView(
            onFrameAvailable = { imageProxy -> viewModel.onFrame(imageProxy) },
            modifier = Modifier.fillMaxSize(),
        )

        // ── Oyun canvas ───────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    // Zemin çizgisi
                    drawRect(
                        color = Color.White.copy(alpha = 0.15f),
                        topLeft = Offset(0f, size.height * 0.82f),
                        size = Size(size.width, 4f),
                    )
                    // Şerit çizgileri
                    listOf(0.33f, 0.66f).forEach { frac ->
                        drawLine(
                            color = Color.White.copy(alpha = 0.10f),
                            start = Offset(size.width * frac, 0f),
                            end = Offset(size.width * frac, size.height),
                            strokeWidth = 2f,
                        )
                    }
                    // Engeller
                    state.obstacles.forEach { obs ->
                        drawObstacle(obs)
                    }
                    // Karakter
                    drawCharacter(
                        x = state.characterX * size.width,
                        y = state.characterY * size.height,
                        isDucking = state.isDucking,
                        isJumping = state.isJumping,
                        lean = state.leanDirection,
                    )
                },
        )

        // ── HUD ──────────────────────────────────────────────────────────
        DodgeHUD(
            score = state.score,
            lives = state.lives,
            lean  = state.leanDirection,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        if (state.isGameOver) {
            GameOverDialog(
                score = state.score,
                onRestart = { viewModel.startGame() },
                onHome = onBack,
            )
        }
    }
}

// ── Engel çizimi ─────────────────────────────────────────────────────────────
private fun DrawScope.drawObstacle(obs: Obstacle) {
    val left   = obs.x - obs.width / 2
    val top    = obs.y
    val color  = Color(0xFFE53935) // kırmızı engel

    // Gövde
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(color, color.copy(alpha = 0.7f)),
            startY = top, endY = top + obs.height,
        ),
        topLeft = Offset(left, top),
        size    = Size(obs.width, obs.height),
    )
    // Kenarlık
    drawRect(
        color   = Color.White.copy(alpha = 0.3f),
        topLeft = Offset(left, top),
        size    = Size(obs.width, obs.height),
        style   = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f),
    )
    // ✕ işareti
    drawLine(Color.White.copy(alpha = 0.6f),
        Offset(left + 10f, top + 10f), Offset(left + obs.width - 10f, top + obs.height - 10f), 3f)
    drawLine(Color.White.copy(alpha = 0.6f),
        Offset(left + obs.width - 10f, top + 10f), Offset(left + 10f, top + obs.height - 10f), 3f)
}

// ── Karakter çizimi ─────────────────────────────────────────────────────────
private fun DrawScope.drawCharacter(
    x: Float, y: Float,
    isDucking: Boolean, isJumping: Boolean,
    lean: LeanDirection,
) {
    val bodyH = if (isDucking) 50f else 100f
    val jumpOffset = if (isJumping) -60f else 0f
    val centerY = y + jumpOffset

    val color = when (lean) {
        LeanDirection.LEFT  -> Turquoise
        LeanDirection.RIGHT -> SunYellow
        LeanDirection.CENTER -> Color(0xFF7C4DFF)
    }

    // Gövde (yuvarlak köşeli dikdörtgen)
    drawRoundRect(
        color   = color.copy(alpha = 0.90f),
        topLeft = Offset(x - 40f, centerY - bodyH),
        size    = Size(80f, bodyH),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(20f),
    )
    // Kafa
    drawCircle(
        color  = color,
        radius = 32f,
        center = Offset(x, centerY - bodyH - 34f),
    )
    // Gözler
    drawCircle(Color.White, 8f, Offset(x - 11f, centerY - bodyH - 38f))
    drawCircle(Color.White, 8f, Offset(x + 11f, centerY - bodyH - 38f))
    drawCircle(Color.Black, 4f, Offset(x - 11f, centerY - bodyH - 36f))
    drawCircle(Color.Black, 4f, Offset(x + 11f, centerY - bodyH - 36f))

    // Eğilme/zıplama efekti
    if (isJumping) {
        drawCircle(color.copy(alpha = 0.25f), 55f, Offset(x, centerY - bodyH / 2))
    }
}

@Composable
private fun DodgeHUD(
    score: Int,
    lives: Int,
    lean: LeanDirection,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .padding(16.dp)
            .background(Color.Black.copy(alpha = 0.40f), MaterialTheme.shapes.extraLarge)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("⭐ $score", style = MaterialTheme.typography.headlineMedium, color = SunYellow)
        Text(
            text = when (lean) {
                LeanDirection.LEFT  -> "  ← Sol"
                LeanDirection.RIGHT -> "  Sağ →"
                LeanDirection.CENTER -> "  ↑ Dik"
            },
            color = Color.White,
            fontSize = 16.sp,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        )
        Text(
            text = "❤️".repeat(lives.coerceIn(0, 5)),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
