package com.moveplaykids.ui.screens.games.tetris

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moveplaykids.game.models.BOARD_COLS
import com.moveplaykids.game.models.BOARD_ROWS
import com.moveplaykids.game.models.TetrisBoard
import com.moveplaykids.game.models.TetrisGameState
import com.moveplaykids.game.models.Tetromino
import com.moveplaykids.game.models.TetrominoShapes
import com.moveplaykids.game.models.TetrominoType
import com.moveplaykids.ui.components.CameraPreviewView
import com.moveplaykids.ui.components.GameCountdown
import com.moveplaykids.ui.components.GameOverDialog
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.SunYellow
import com.moveplaykids.ui.theme.TetrisBgDark
import com.moveplaykids.ui.theme.TetrisBgLight
import com.moveplaykids.ui.theme.Turquoise

@Composable
fun TetrisGameScreen(
    onBack: () -> Unit,
    viewModel: TetrisGameViewModel = hiltViewModel(),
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
        // 1. Kamera arka plan
        CameraPreviewView(
            onFrameAvailable = { imageProxy -> viewModel.onFrame(imageProxy) },
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Oyun Tahtası ve Çizimler
        TetrisGameCanvas(state = state)

        // 3. HUD (Üst Kısım)
        TetrisHUD(
            score = state.score,
            level = state.level,
            lines = state.linesCleared,
            onPause = { viewModel.pauseGame() },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // 4. Sonraki Parça Göstergesi (Sağ Üst)
        NextPiecePreview(
            nextType = state.nextPiece,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 80.dp, end = 16.dp)
        )

        // 5. Kontrol İpuçları
        if (state.showControlHint) {
            ControlHints(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
            )
        }

        // 6. Oyun Bitti Dialog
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
private fun TetrisGameCanvas(state: TetrisGameState) {
    val clearProgress by animateFloatAsState(
        targetValue = state.clearAnimProgress,
        animationSpec = tween(100),
        label = "clear_anim"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()

                val boardWidth = size.width * 0.85f
                val cellSize = boardWidth / BOARD_COLS
                val boardHeight = cellSize * BOARD_ROWS
                val startX = (size.width - boardWidth) / 2f
                val startY = (size.height - boardHeight) / 2f + 40f // Biraz aşağıda

                // Tahta arkaplanı ve çerçeve
                drawRoundRect(
                    color = TetrisBgDark.copy(alpha = 0.85f),
                    topLeft = Offset(startX, startY),
                    size = Size(boardWidth, boardHeight),
                    cornerRadius = CornerRadius(16f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.5f),
                    topLeft = Offset(startX, startY),
                    size = Size(boardWidth, boardHeight),
                    cornerRadius = CornerRadius(16f),
                    style = Stroke(width = 4f)
                )

                // Grid Çizgileri
                for (r in 0..BOARD_ROWS) {
                    val y = startY + r * cellSize
                    drawLine(TetrisBgLight, Offset(startX, y), Offset(startX + boardWidth, y), strokeWidth = 1f)
                }
                for (c in 0..BOARD_COLS) {
                    val x = startX + c * cellSize
                    drawLine(TetrisBgLight, Offset(x, startY), Offset(x, startY + boardHeight), strokeWidth = 1f)
                }

                // Dolu Hücreler
                drawBoardCells(state.board, startX, startY, cellSize, state.clearingRows, clearProgress)

                // Aktif ve Ghost Parça
                state.activePiece?.let { piece ->
                    // Ghost
                    val ghostRow = state.board.dropPosition(piece)
                    val ghostPiece = piece.copy(row = ghostRow)
                    drawPiece(ghostPiece, startX, startY, cellSize, alpha = 0.3f)

                    // Aktif
                    drawPiece(piece, startX, startY, cellSize, alpha = 1f, glow = true)
                }

                // Parmak İmleçleri (Sol = Mavi, Sağ = Sarı)
                state.leftHandPos?.let { pos ->
                    drawFingerCursor(pos, size.width, size.height, Turquoise)
                }
                state.rightHandPos?.let { pos ->
                    drawFingerCursor(pos, size.width, size.height, SunYellow)
                }
            }
    )
}

private fun DrawScope.drawBoardCells(
    board: TetrisBoard,
    startX: Float,
    startY: Float,
    cellSize: Float,
    clearingRows: List<Int>,
    clearProgress: Float
) {
    for (r in 0 until board.rows) {
        for (c in 0 until board.cols) {
            val cell = board.grid[r][c]
            if (cell != null) {
                val x = startX + c * cellSize
                val y = startY + r * cellSize
                
                if (r in clearingRows) {
                    // Satır silinme animasyonu (parlama)
                    val alpha = 1f - clearProgress
                    drawCell(x, y, cellSize, Color.White, alpha = alpha)
                } else {
                    drawCell(x, y, cellSize, cell.color)
                }
            }
        }
    }
}

private fun DrawScope.drawPiece(piece: Tetromino, startX: Float, startY: Float, cellSize: Float, alpha: Float = 1f, glow: Boolean = false) {
    piece.occupiedCells().forEach { (r, c) ->
        if (r >= 0) {
            val x = startX + c * cellSize
            val y = startY + r * cellSize
            
            if (glow) {
                drawRoundRect(
                    color = piece.color.copy(alpha = 0.3f),
                    topLeft = Offset(x - 4f, y - 4f),
                    size = Size(cellSize + 8f, cellSize + 8f),
                    cornerRadius = CornerRadius(8f)
                )
            }
            drawCell(x, y, cellSize, piece.color, alpha)
        }
    }
}

private fun DrawScope.drawCell(x: Float, y: Float, size: Float, color: Color, alpha: Float = 1f) {
    val padding = 2f
    val cs = size - padding * 2
    val cx = x + padding
    val cy = y + padding
    val corner = CornerRadius(8f)

    // Ana gövde
    drawRoundRect(
        color = color.copy(alpha = alpha),
        topLeft = Offset(cx, cy),
        size = Size(cs, cs),
        cornerRadius = corner
    )
    
    // 3D Işık (Sol üst)
    drawRoundRect(
        color = Color.White.copy(alpha = 0.3f * alpha),
        topLeft = Offset(cx, cy),
        size = Size(cs, cs * 0.2f), // Üst kenar parlaklığı
        cornerRadius = corner
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.3f * alpha),
        topLeft = Offset(cx, cy),
        size = Size(cs * 0.2f, cs), // Sol kenar parlaklığı
        cornerRadius = corner
    )
    
    // 3D Gölge (Sağ alt)
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.2f * alpha),
        topLeft = Offset(cx, cy + cs * 0.8f),
        size = Size(cs, cs * 0.2f),
        cornerRadius = corner
    )
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.2f * alpha),
        topLeft = Offset(cx + cs * 0.8f, cy),
        size = Size(cs * 0.2f, cs),
        cornerRadius = corner
    )
}

private fun DrawScope.drawFingerCursor(
    normalizedPos: Offset,
    w: Float,
    h: Float,
    color: Color,
) {
    val screenPos = Offset(normalizedPos.x * w, normalizedPos.y * h)
    drawCircle(color = color.copy(alpha = 0.45f), radius = 42f, center = screenPos)
    drawCircle(color = color.copy(alpha = 0.9f), radius = 18f, center = screenPos)
    drawLine(Color.White.copy(alpha = 0.7f), Offset(screenPos.x - 22f, screenPos.y), Offset(screenPos.x + 22f, screenPos.y), strokeWidth = 2f)
    drawLine(Color.White.copy(alpha = 0.7f), Offset(screenPos.x, screenPos.y - 22f), Offset(screenPos.x, screenPos.y + 22f), strokeWidth = 2f)
}

@Composable
private fun TetrisHUD(
    score: Int,
    level: Int,
    lines: Int,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .statusBarsPadding()
            .padding(16.dp)
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("⭐ Skor: $score", color = SunYellow, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Seviye: $level", color = Color.White, fontSize = 14.sp)
                Text("Satır: $lines", color = Color.White, fontSize = 14.sp)
            }
        }
        
        IconButton(onClick = onPause) {
            Icon(Icons.Rounded.Pause, contentDescription = "Duraklat", tint = Color.White)
        }
    }
}

@Composable
private fun NextPiecePreview(nextType: TetrominoType, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Sıradaki", color = Color.White, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(8.dp))
            
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .drawWithContent {
                        val shape = TetrominoShapes.getShape(nextType, 0)
                        val rows = shape.size
                        val cols = shape[0].size
                        val cellSize = size.width / 4f // Önizleme kutusu boyutu
                        
                        // Ortalama
                        val w = cols * cellSize
                        val h = rows * cellSize
                        val startX = (size.width - w) / 2f
                        val startY = (size.height - h) / 2f
                        
                        for(r in 0 until rows) {
                            for(c in 0 until cols) {
                                if(shape[r][c]) {
                                    val x = startX + c * cellSize
                                    val y = startY + r * cellSize
                                    drawCell(x, y, cellSize, nextType.color)
                                }
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun ControlHints(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Nasıl Oynanır?", color = SunYellow, fontWeight = FontWeight.Bold)
        Text("👉 Sağ el: Sola/Sağa hareket", color = Color.White)
        Text("✊ Sol el yumruk: Döndür", color = Color.White)
        Text("👇 İki el aşağı: Hızlı düşür", color = Color.White)
    }
}
