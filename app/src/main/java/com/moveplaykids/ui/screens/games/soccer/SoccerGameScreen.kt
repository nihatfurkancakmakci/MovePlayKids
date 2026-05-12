package com.moveplaykids.ui.screens.games.soccer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moveplaykids.ui.components.KidsActionButton
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.MintGreen
import com.moveplaykids.ui.theme.SunYellow

@Composable
fun SoccerGameScreen(
    onBack: () -> Unit,
    viewModel: SoccerGameViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.startGame() }

    Box(modifier = Modifier.fillMaxSize()) {
        // Saha Canvas'ı
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    viewModel.setScreenSize(size.width.toFloat(), size.height.toFloat())
                }
                .pointerInput(state.isAiming) {
                    if (!state.isAiming) return@pointerInput
                    detectDragGestures(
                        onDragStart = { offset -> viewModel.onDragStart(offset) },
                        onDrag = { change, _ ->
                            change.consume()
                            viewModel.onDrag(change.position)
                        },
                        onDragEnd = { viewModel.onDragEnd() },
                    )
                },
        ) {
            drawField()
            drawGoal()
            drawGoalkeeper(state.goalkeeper.x, state.goalkeeper.width)
            drawBall(state.ball.position, state.ball.scale)

            // Nişan çizgisi
            if (state.isAiming && state.aimPower > 0.05f) {
                drawAimLine(state.aimAngle, state.aimPower)
            }
        }

        // HUD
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
            Text("⚽ ${state.round}/${state.maxRounds}", color = Color.White, fontSize = 18.sp)
            Text("⭐ ${state.score}", color = SunYellow, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text("✅ ${state.goals}  ❌ ${state.misses}", color = Color.White, fontSize = 16.sp)
        }

        // Nişan ipucu
        if (state.isAiming && !state.ball.isFlying) {
            Text(
                text = "👆 Yukarı sürükle ve bırak!",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 40.dp)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }

        // Gol / Kaçırdı sonuç
        if (state.showResult) {
            ResultOverlay(
                isGoal = state.lastResultGoal,
                onNext = { viewModel.nextRound() },
            )
        }

        // Oyun sonu
        if (state.isGameOver) {
            GameOverOverlay(
                goals = state.goals,
                misses = state.misses,
                score = state.score,
                onRestart = { viewModel.startGame() },
                onBack = onBack,
            )
        }
    }
}

// ── Canvas Çizimleri ─────────────────────────────────────────────────────────

private fun DrawScope.drawField() {
    // Çim gradyanı
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1B5E20), Color(0xFF2E7D32), Color(0xFF43A047))))
    // Orta saha çizgisi
    drawLine(Color.White.copy(alpha = 0.3f), Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 2f)
    // Ceza sahası çizgileri
    val penLeft = size.width * 0.15f
    val penRight = size.width * 0.85f
    val penTop = size.height * 0.15f
    val penBottom = size.height * 0.35f
    drawRect(Color.White.copy(alpha = 0.4f), Offset(penLeft, penTop), Size(penRight - penLeft, penBottom - penTop), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
}

private fun DrawScope.drawGoal() {
    val goalLeft = size.width * 0.15f
    val goalRight = size.width * 0.85f
    val goalTop = size.height * 0.12f
    val goalBottom = size.height * 0.22f

    // Kale ağı (arka plan)
    drawRoundRect(
        color = Color.White.copy(alpha = 0.15f),
        topLeft = Offset(goalLeft, goalTop),
        size = Size(goalRight - goalLeft, goalBottom - goalTop),
        cornerRadius = CornerRadius(8f),
    )
    // Kale direkleri
    drawLine(Color.White, Offset(goalLeft, goalTop), Offset(goalLeft, goalBottom), 6f)
    drawLine(Color.White, Offset(goalRight, goalTop), Offset(goalRight, goalBottom), 6f)
    drawLine(Color.White, Offset(goalLeft, goalTop), Offset(goalRight, goalTop), 6f)

    // Ağ çizgileri
    val cols = 8
    val rows = 3
    val colW = (goalRight - goalLeft) / cols
    val rowH = (goalBottom - goalTop) / rows
    for (i in 1 until cols) {
        val x = goalLeft + colW * i
        drawLine(Color.White.copy(alpha = 0.2f), Offset(x, goalTop), Offset(x, goalBottom), 1f)
    }
    for (i in 1 until rows) {
        val y = goalTop + rowH * i
        drawLine(Color.White.copy(alpha = 0.2f), Offset(goalLeft, y), Offset(goalRight, y), 1f)
    }
}

private fun DrawScope.drawGoalkeeper(x: Float, width: Float) {
    val gkX = x * size.width
    val gkY = size.height * 0.21f
    val gkW = width * size.width
    val gkH = 60f

    // Gövde
    drawRoundRect(
        color = Color(0xFFFF6F00),
        topLeft = Offset(gkX - gkW / 2f, gkY - gkH),
        size = Size(gkW, gkH),
        cornerRadius = CornerRadius(12f),
    )
    // Kafa
    drawCircle(Color(0xFFFFCC80), 18f, Offset(gkX, gkY - gkH - 12f))
    // Eller
    drawCircle(Color(0xFF4CAF50), 10f, Offset(gkX - gkW / 2f - 8f, gkY - gkH / 2f))
    drawCircle(Color(0xFF4CAF50), 10f, Offset(gkX + gkW / 2f + 8f, gkY - gkH / 2f))
}

private fun DrawScope.drawBall(position: Offset, scale: Float) {
    val bx = position.x * size.width
    val by = position.y * size.height
    val radius = 28f * scale

    // Gölge
    drawCircle(Color.Black.copy(alpha = 0.3f), radius * 0.9f, Offset(bx + 3f, by + 5f))
    // Top
    drawCircle(Color.White, radius, Offset(bx, by))
    // Desen
    drawCircle(Color.DarkGray, radius * 0.4f, Offset(bx, by))
    drawCircle(Color.White, radius * 0.25f, Offset(bx, by))
}

private fun DrawScope.drawAimLine(angle: Float, power: Float) {
    val startX = size.width * 0.5f
    val startY = size.height * 0.85f
    val length = power * size.height * 0.3f
    val endX = startX + angle * size.width * 0.3f
    val endY = startY - length

    // Nişan oku
    drawLine(
        color = SunYellow.copy(alpha = 0.7f),
        start = Offset(startX, startY),
        end = Offset(endX, endY),
        strokeWidth = 4f,
    )
    // Ok ucu
    drawCircle(SunYellow, 8f, Offset(endX, endY))
}

// ── Overlay'ler ──────────────────────────────────────────────────────────────

@Composable
private fun ResultOverlay(isGoal: Boolean, onNext: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .padding(48.dp)
                .background(Color.White, RoundedCornerShape(32.dp))
                .padding(40.dp),
        ) {
            Text(if (isGoal) "⚽🎉" else "😅", fontSize = 56.sp)
            Text(
                text = if (isGoal) "GOOOL!" else "Kaçtı!",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = if (isGoal) MintGreen else Coral,
            )
            KidsActionButton(
                text = "Sonraki Şut ➡️",
                onClick = onNext,
                color = if (isGoal) MintGreen else SunYellow,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun GameOverOverlay(goals: Int, misses: Int, score: Int, onRestart: () -> Unit, onBack: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF1A1A2E), Color(0xFF16213E))),
                    RoundedCornerShape(32.dp),
                )
                .padding(32.dp),
        ) {
            Text("🏆", fontSize = 56.sp)
            Text("Maç Bitti!", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("⚽ Gol: $goals", color = MintGreen, fontSize = 22.sp)
            Text("❌ Kaçan: $misses", color = Coral, fontSize = 18.sp)
            Text("⭐ Toplam Skor: $score", color = SunYellow, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            KidsActionButton(text = "Tekrar Oyna! 🔄", onClick = onRestart, color = MintGreen, modifier = Modifier.fillMaxWidth())
            KidsActionButton(text = "Geri Dön ⬅️", onClick = onBack, color = Color(0xFFB0BEC5), modifier = Modifier.fillMaxWidth())
        }
    }
}
