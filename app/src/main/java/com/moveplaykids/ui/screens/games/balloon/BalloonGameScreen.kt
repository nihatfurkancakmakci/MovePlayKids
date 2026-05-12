package com.moveplaykids.ui.screens.games.balloon

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moveplaykids.game.models.Balloon
import com.moveplaykids.game.models.BalloonGameState
import com.moveplaykids.game.models.BalloonType
import com.moveplaykids.game.models.PopParticle
import com.moveplaykids.ml.MLManager
import com.moveplaykids.ui.components.CameraPreviewView
import com.moveplaykids.ui.components.GameCountdown
import com.moveplaykids.ui.components.GameOverDialog
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.SunYellow
import com.moveplaykids.ui.theme.Turquoise
import androidx.hilt.navigation.compose.hiltViewModel as hiltViewModel1

@Composable
fun BalloonGameScreen(
    onBack: () -> Unit,
    viewModel: BalloonGameViewModel = hiltViewModel(),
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
        // ── 1. Kamera arka plan (ön kamera — çocuk kendini görür) ──────────
        CameraPreviewView(
            onFrameAvailable = { imageProxy -> viewModel.onFrame(imageProxy) },
            modifier = Modifier.fillMaxSize(),
        )

        // ── 2. Oyun canvas — balonlar + partiküller + parmak imleçleri ─────
        BalloonGameCanvas(state = state)

        // ── 3. HUD ─────────────────────────────────────────────────────────
        GameHUD(
            score = state.score,
            combo = state.combo,
            lives = state.lives,
            onPause = { viewModel.pauseGame() },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // ── 4. Oyun bitti dialogu ──────────────────────────────────────────
        if (state.isGameOver) {
            GameOverDialog(
                score = state.score,
                onRestart = { viewModel.startGame() },
                onHome = onBack,
            )
        }
    }
}

@Composable
private fun BalloonGameCanvas(state: BalloonGameState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()

                // Balonlar
                state.balloons.forEach { drawBalloon(it) }

                // Patlama partikülleri
                state.particles.forEach { drawParticle(it) }

                // ── Parmak ucu imleçleri ───────────────────────────────────
                // Sol el — mavi tonlar
                state.leftHandPos?.let { pos ->
                    drawFingerCursor(
                        normalizedPos = pos,
                        w = size.width,
                        h = size.height,
                        color = Turquoise,
                    )
                }
                // Sağ el — sarı tonlar
                state.rightHandPos?.let { pos ->
                    drawFingerCursor(
                        normalizedPos = pos,
                        w = size.width,
                        h = size.height,
                        color = SunYellow,
                    )
                }
            },
    )
}

/** Parmak imleci: dolu daire + iç halka */
private fun DrawScope.drawFingerCursor(
    normalizedPos: Offset,
    w: Float,
    h: Float,
    color: Color,
) {
    val screenPos = Offset(normalizedPos.x * w, normalizedPos.y * h)
    // Dış daire — yarı saydam
    drawCircle(color = color.copy(alpha = 0.45f), radius = 42f, center = screenPos)
    // İç daire — opak
    drawCircle(color = color.copy(alpha = 0.9f), radius = 18f, center = screenPos)
    // Çapraz çizgi (hedef nişanı hissi)
    drawLine(Color.White.copy(alpha = 0.7f), Offset(screenPos.x - 22f, screenPos.y), Offset(screenPos.x + 22f, screenPos.y), strokeWidth = 2f)
    drawLine(Color.White.copy(alpha = 0.7f), Offset(screenPos.x, screenPos.y - 22f), Offset(screenPos.x, screenPos.y + 22f), strokeWidth = 2f)
}

private fun DrawScope.drawBalloon(balloon: Balloon) {
    val pos = balloon.position
    val r = balloon.type.radius
    val color = balloon.type.color

    // Balon gövdesi
    drawCircle(color = color, radius = r, center = pos)
    // Parlama efekti (sol üst)
    drawCircle(
        color = Color.White.copy(alpha = 0.40f),
        radius = r * 0.38f,
        center = Offset(pos.x - r * 0.28f, pos.y - r * 0.28f),
    )
    // Küçük parlaklık noktası
    drawCircle(
        color = Color.White.copy(alpha = 0.65f),
        radius = r * 0.12f,
        center = Offset(pos.x - r * 0.18f, pos.y - r * 0.18f),
    )
    // Balon ipi
    val path = Path().apply {
        moveTo(pos.x, pos.y + r)
        cubicTo(
            pos.x + 8f, pos.y + r + 20f,
            pos.x - 8f, pos.y + r + 35f,
            pos.x, pos.y + r + 50f,
        )
    }
    drawPath(path = path, color = color.copy(alpha = 0.75f), style = Stroke(width = 2.5f))

    // Bomba için ✕ işareti
    if (balloon.type == BalloonType.BOMB) {
        val cross = r * 0.38f
        drawLine(Color.Red, Offset(pos.x - cross, pos.y - cross), Offset(pos.x + cross, pos.y + cross), strokeWidth = 5f)
        drawLine(Color.Red, Offset(pos.x + cross, pos.y - cross), Offset(pos.x - cross, pos.y + cross), strokeWidth = 5f)
    }

    // Gökkuşağı için renkli çerçeve
    if (balloon.type == BalloonType.RAINBOW) {
        drawCircle(
            color = Color.White.copy(alpha = 0.6f),
            radius = r + 4f,
            center = pos,
            style = Stroke(width = 3f),
        )
    }
}

private fun DrawScope.drawParticle(particle: PopParticle) {
    drawCircle(
        color = particle.color.copy(alpha = particle.alpha),
        radius = particle.radius,
        center = particle.position,
    )
}

@Composable
private fun GameHUD(
    score: Int,
    combo: Int,
    lives: Int,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedScore by animateIntAsState(targetValue = score, animationSpec = tween(300), label = "score")

    Row(
        modifier = modifier
            .padding(16.dp)
            .background(Color.Black.copy(alpha = 0.40f), MaterialTheme.shapes.extraLarge)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "⭐ $animatedScore",
            style = MaterialTheme.typography.headlineMedium,
            color = SunYellow,
        )
        if (combo >= 3) {
            Text(
                text = "  🔥${combo}x",
                style = MaterialTheme.typography.titleMedium,
                color = Coral,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Text(
            text = "  " + "❤️".repeat(lives.coerceIn(0, 5)),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp),
        )
        IconButton(onClick = onPause, modifier = Modifier.size(44.dp)) {
            Icon(Icons.Rounded.Pause, contentDescription = "Duraklat", tint = Color.White)
        }
    }
}
