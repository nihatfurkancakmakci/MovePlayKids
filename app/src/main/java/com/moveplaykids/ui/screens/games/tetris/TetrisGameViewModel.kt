package com.moveplaykids.ui.screens.games.tetris

import androidx.camera.core.ImageProxy
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moveplaykids.data.repository.GameSessionRepository
import com.moveplaykids.game.engine.GameLoop
import com.moveplaykids.game.models.*
import com.moveplaykids.ml.MLManager
import com.moveplaykids.service.sound.MusicManager
import com.moveplaykids.service.sound.MusicTrack
import com.moveplaykids.service.sound.SoundId
import com.moveplaykids.service.sound.SoundManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

// ── ViewModel ────────────────────────────────────────────────────────────────

@HiltViewModel
class TetrisGameViewModel @Inject constructor(
    private val mlManager: MLManager,
    private val soundManager: SoundManager,
    private val musicManager: MusicManager,
    private val sessionRepository: GameSessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TetrisGameState())
    val state: StateFlow<TetrisGameState> = _state.asStateFlow()

    private val gameLoop = GameLoop(onTick = ::tick)

    private var screenWidth = 1080f
    private var screenHeight = 1920f
    private var hasSavedSession = false

    // ── El takibi verileri ────────────────────────────────────────────────────
    @Volatile private var rightHandX: Float? = null   // Normalize [0..1]
    @Volatile private var rightHandY: Float? = null
    @Volatile private var leftHandX: Float? = null
    @Volatile private var leftHandY: Float? = null

    // ── Kontrol cooldown'ları (jitter önleme) ────────────────────────────────
    private var lastMoveMs = 0L
    private var lastRotateMs = 0L
    private var lastDropMs = 0L
    private var lastMoveCol = -1           // Son hareket edilen sütun bölgesi
    private var wasLeftGrabbing = false     // Önceki frame'de yumruk yapıyor muydu?

    // ── Yerçekimi zamanlayıcı ────────────────────────────────────────────────
    private var gravityAccumulator = 0L

    // ── 7-Bag rastgeleme ─────────────────────────────────────────────────────
    private val bag = mutableListOf<TetrominoType>()

    // ── Satır silme animasyonu ────────────────────────────────────────────────
    private var clearAnimAccum = 0L
    private var pendingClearRows = listOf<Int>()
    private var boardAfterClear: TetrisBoard? = null
    private var linesFromClear = 0

    init {
        // HandLandmarker sonuçlarını dinle
        mlManager.fingertipState
            .onEach { fingerState ->
                // İşaret parmağı ucu (index 1) — kontrol noktası
                val leftIndex = fingerState.leftFingertips.getOrNull(1)
                val rightIndex = fingerState.rightFingertips.getOrNull(1)

                leftHandX = leftIndex?.x
                leftHandY = leftIndex?.y
                rightHandX = rightIndex?.x
                rightHandY = rightIndex?.y

                _state.update { s ->
                    s.copy(
                        leftHandPos = leftIndex,
                        rightHandPos = rightIndex,
                    )
                }
            }
            .launchIn(viewModelScope)

        // Sol el yumruk (avuç kapama) → döndürme tetikleme
        // Avuç içi + parmak uçları mesafesi ile algılanır
        mlManager.fingertipState
            .onEach { fingerState ->
                // Sol el parmak uçları arasındaki mesafe ile kavrama algıla
                val leftTips = fingerState.leftFingertips
                if (leftTips.size >= 5) {
                    val isGrabbing = isHandClosed(leftTips)
                    if (isGrabbing && !wasLeftGrabbing) {
                        // Yumruk yapıldı — döndürme tetikle
                        onRotateInput()
                    }
                    wasLeftGrabbing = isGrabbing
                } else {
                    wasLeftGrabbing = false
                }
            }
            .launchIn(viewModelScope)
    }

    fun setScreenSize(w: Float, h: Float) { screenWidth = w; screenHeight = h }

    // ── OYUN BAŞLAT ──────────────────────────────────────────────────────────

    fun startGame() {
        hasSavedSession = false
        bag.clear()
        gravityAccumulator = 0L
        clearAnimAccum = 0L
        pendingClearRows = emptyList()
        boardAfterClear = null
        linesFromClear = 0
        lastMoveMs = 0L
        lastRotateMs = 0L
        lastDropMs = 0L
        lastMoveCol = -1
        wasLeftGrabbing = false

        val firstType = nextFromBag()
        val secondType = nextFromBag()
        val firstPiece = spawnPiece(firstType)

        _state.value = TetrisGameState(
            isRunning = true,
            activePiece = firstPiece,
            nextPiece = secondType,
            showControlHint = true,
        )

        mlManager.startHandOnlyMode()
        gameLoop.start(viewModelScope)
        musicManager.play(MusicTrack.TETRIS)
    }

    fun pauseGame() {
        gameLoop.stop()
        musicManager.pause()
        _state.update { it.copy(isRunning = false) }
    }

    // ── ANA OYUN DÖNGÜSÜ ────────────────────────────────────────────────────

    private fun tick(deltaMs: Long) {
        val s = _state.value
        if (!s.isRunning || s.isGameOver) return

        val elapsed = s.elapsedMs + deltaMs

        // Kontrol ipucunu 5 saniye sonra gizle
        val showHint = elapsed < 5000L

        // ── Satır silme animasyonu devam ediyor mu? ──────────────────────────
        if (pendingClearRows.isNotEmpty()) {
            clearAnimAccum += deltaMs
            val progress = (clearAnimAccum.toFloat() / CLEAR_ANIM_MS).coerceAtMost(1f)

            if (progress >= 1f) {
                // Animasyon bitti — satırları sil ve yeni parça spawn et
                val board = boardAfterClear ?: s.board
                val newScore = s.score + calculateScore(linesFromClear, s.level)
                val newLines = s.linesCleared + linesFromClear
                val newLevel = (newLines / 10) + 1

                // Ses efekti
                when (linesFromClear) {
                    4 -> soundManager.play(SoundId.COMBO_5)
                    3 -> soundManager.play(SoundId.COMBO_3)
                    else -> soundManager.play(SoundId.GOAL_CHEER)
                }

                val nextType = s.nextPiece
                val upcomingType = nextFromBag()
                val newPiece = spawnPiece(nextType)

                // Yeni parça spawn edilebiliyor mu?
                if (!board.isValidPosition(newPiece)) {
                    gameOver(s.score, elapsed)
                    return
                }

                _state.update {
                    it.copy(
                        board = board,
                        activePiece = newPiece,
                        nextPiece = upcomingType,
                        score = newScore,
                        level = newLevel,
                        linesCleared = newLines,
                        clearingRows = emptyList(),
                        clearAnimProgress = 0f,
                        elapsedMs = elapsed,
                        showControlHint = showHint,
                    )
                }
                pendingClearRows = emptyList()
                boardAfterClear = null
                linesFromClear = 0
                clearAnimAccum = 0L
                gravityAccumulator = 0L
            } else {
                _state.update {
                    it.copy(
                        clearAnimProgress = progress,
                        elapsedMs = elapsed,
                        showControlHint = showHint,
                    )
                }
            }
            return
        }

        // ── El girişi işleme ─────────────────────────────────────────────────
        processHandInput(elapsed)

        // ── Yerçekimi ────────────────────────────────────────────────────────
        val piece = _state.value.activePiece ?: return
        gravityAccumulator += deltaMs
        val gravityMs = getGravityMs(s.level)

        if (gravityAccumulator >= gravityMs) {
            gravityAccumulator -= gravityMs
            val moved = piece.copy(row = piece.row + 1)
            if (s.board.isValidPosition(moved)) {
                _state.update { it.copy(activePiece = moved, elapsedMs = elapsed, showControlHint = showHint) }
            } else {
                // Parça yerleşti
                lockAndAdvance(elapsed)
            }
        } else {
            _state.update { it.copy(elapsedMs = elapsed, showControlHint = showHint) }
        }
    }

    // ── EL GİRİŞİ İŞLEME ────────────────────────────────────────────────────

    private fun processHandInput(now: Long) {
        val s = _state.value
        val piece = s.activePiece ?: return

        // ── SAĞ EL: Sola/sağa hareket ───────────────────────────────────────
        val rx = rightHandX
        if (rx != null && now - lastMoveMs > MOVE_COOLDOWN_MS) {
            // Ekranı 5 bölgeye ayır: çok sol, sol, merkez, sağ, çok sağ
            val zone = when {
                rx < 0.20f -> 0   // Çok sol
                rx < 0.40f -> 1   // Sol
                rx < 0.60f -> 2   // Merkez (hareket yok)
                rx < 0.80f -> 3   // Sağ
                else       -> 4   // Çok sağ
            }

            // Sadece bölge değiştiğinde hareket et (jitter önleme)
            if (zone != lastMoveCol && zone != 2) {
                val delta = when (zone) {
                    0 -> -2  // Çok sola
                    1 -> -1  // Sola
                    3 -> 1   // Sağa
                    4 -> 2   // Çok sağa
                    else -> 0
                }

                if (delta != 0) {
                    // Adım adım hareket et
                    val step = if (delta > 0) 1 else -1
                    var current = piece
                    repeat(abs(delta)) {
                        val moved = current.copy(col = current.col + step)
                        if (s.board.isValidPosition(moved)) {
                            current = moved
                        }
                    }
                    if (current.col != piece.col) {
                        _state.update { it.copy(activePiece = current) }
                        lastMoveMs = now
                    }
                }
                lastMoveCol = zone
            }
        }

        // ── SAĞ EL: Soft drop (el alt yarıda) ───────────────────────────────
        val ry = rightHandY
        if (ry != null && ry > 0.70f && now - lastDropMs > SOFT_DROP_COOLDOWN_MS) {
            val moved = piece.copy(row = piece.row + 1)
            if (s.board.isValidPosition(moved)) {
                _state.update { it.copy(activePiece = moved, score = s.score + 1) }
                lastDropMs = now
            }
        }

        // ── İKİ EL AŞAĞI: Hard drop ─────────────────────────────────────────
        val ly = leftHandY
        if (ry != null && ly != null && ry > 0.65f && ly > 0.65f && now - lastDropMs > HARD_DROP_COOLDOWN_MS) {
            val dropRow = s.board.dropPosition(piece)
            val droppedRows = dropRow - piece.row
            if (droppedRows > 0) {
                _state.update {
                    it.copy(
                        activePiece = piece.copy(row = dropRow),
                        score = s.score + droppedRows * 2,
                    )
                }
                soundManager.play(SoundId.KICK)
                lastDropMs = now
                // Hemen yerleştir
                lockAndAdvance(_state.value.elapsedMs)
            }
        }
    }

    /** Sol el yumruk ile tetiklenecek döndürme */
    private fun onRotateInput() {
        val s = _state.value
        val piece = s.activePiece ?: return
        val now = System.currentTimeMillis()
        if (now - lastRotateMs < ROTATE_COOLDOWN_MS) return

        val rotated = piece.copy(rotation = (piece.rotation + 1) % 4)

        // Basit wall kick dene
        val candidates = listOf(
            rotated,
            rotated.copy(col = rotated.col - 1),
            rotated.copy(col = rotated.col + 1),
            rotated.copy(col = rotated.col - 2),
            rotated.copy(col = rotated.col + 2),
            rotated.copy(row = rotated.row - 1),
        )

        for (candidate in candidates) {
            if (s.board.isValidPosition(candidate)) {
                _state.update { it.copy(activePiece = candidate) }
                soundManager.play(SoundId.UI_TAP)
                lastRotateMs = now
                return
            }
        }
    }

    // ── PARÇA YERLEŞTİRME ────────────────────────────────────────────────────

    private fun lockAndAdvance(elapsed: Long) {
        val s = _state.value
        val piece = s.activePiece ?: return

        // Parçayı tahtaya yerleştir
        val newBoard = s.board.lockPiece(piece)
        soundManager.play(SoundId.COIN_COLLECT)

        // Dolu satırları kontrol et
        val (clearedBoard, lines) = newBoard.clearFullLines()

        if (lines > 0) {
            // Satır silme animasyonu başlat
            val fullRows = (0 until BOARD_ROWS).filter { row ->
                newBoard.grid[row].all { it != null }
            }
            pendingClearRows = fullRows
            boardAfterClear = clearedBoard
            linesFromClear = lines
            clearAnimAccum = 0L

            _state.update {
                it.copy(
                    board = newBoard,
                    activePiece = null,
                    clearingRows = fullRows,
                    clearAnimProgress = 0f,
                    elapsedMs = elapsed,
                )
            }
        } else {
            // Satır silme yok — yeni parça spawn et
            val nextType = s.nextPiece
            val upcomingType = nextFromBag()
            val newPiece = spawnPiece(nextType)

            if (!clearedBoard.isValidPosition(newPiece)) {
                gameOver(s.score, elapsed)
                return
            }

            _state.update {
                it.copy(
                    board = clearedBoard,
                    activePiece = newPiece,
                    nextPiece = upcomingType,
                    elapsedMs = elapsed,
                )
            }
            gravityAccumulator = 0L
        }
    }

    // ── OYUN SONU ────────────────────────────────────────────────────────────

    private fun gameOver(score: Int, elapsed: Long) {
        _state.update { it.copy(isGameOver = true, isRunning = false, activePiece = null) }
        gameLoop.stop()
        musicManager.stop()
        soundManager.play(SoundId.FAIL)
        saveGameSession(score, elapsed)
    }

    // ── YARDIMCI FONKSİYONLAR ────────────────────────────────────────────────

    /** 7-bag: her 7 parçalık sette her tip bir kez */
    private fun nextFromBag(): TetrominoType {
        if (bag.isEmpty()) {
            bag.addAll(TetrominoType.entries.shuffled())
        }
        return bag.removeFirst()
    }

    /** Yeni parça oluştur — üst ortadan spawn */
    private fun spawnPiece(type: TetrominoType): Tetromino {
        val shape = TetrominoShapes.getShape(type, 0)
        val cols = shape[0].size
        return Tetromino(
            type = type,
            col = (BOARD_COLS - cols) / 2,
            row = 0,
            rotation = 0,
        )
    }

    /** Seviyeye göre yerçekimi hızı (ms/satır) */
    private fun getGravityMs(level: Int): Long {
        // Çocuk dostu — yavaş başla, kademeli hızlan
        return when {
            level <= 1 -> 1200L
            level <= 2 -> 1000L
            level <= 3 -> 850L
            level <= 4 -> 700L
            level <= 5 -> 600L
            level <= 7 -> 500L
            level <= 9 -> 400L
            else       -> 300L
        }
    }

    /** Skor hesaplama — satır sayısına göre */
    private fun calculateScore(lines: Int, level: Int): Int {
        val base = when (lines) {
            1 -> 100
            2 -> 300
            3 -> 500
            4 -> 800   // Tetris!
            else -> 0
        }
        return base * level
    }

    /** El kapalı mı (yumruk) kontrolü — parmak uçları arasındaki mesafe */
    private fun isHandClosed(tips: List<Offset>): Boolean {
        if (tips.size < 5) return false
        // Tüm parmak uçları arasındaki ortalama mesafe
        var totalDist = 0f
        var count = 0
        for (i in tips.indices) {
            for (j in i + 1 until tips.size) {
                val dx = tips[i].x - tips[j].x
                val dy = tips[i].y - tips[j].y
                totalDist += kotlin.math.sqrt(dx * dx + dy * dy)
                count++
            }
        }
        val avgDist = if (count > 0) totalDist / count else 0f
        return avgDist < GRAB_THRESHOLD
    }

    /** Kamera frame'i MediaPipe'a gönder */
    fun onFrame(imageProxy: ImageProxy) = mlManager.processFrame(imageProxy)

    private fun saveGameSession(score: Int, durationMs: Long) {
        if (hasSavedSession) return
        hasSavedSession = true
        viewModelScope.launch {
            sessionRepository.saveSession(
                gameId = "tetris_blocks",
                score = score,
                durationMs = durationMs,
                difficultyLevel = _state.value.level,
            )
        }
    }

    override fun onCleared() {
        gameLoop.stop()
        mlManager.stopAll()
        musicManager.stop()
    }

    companion object {
        // Kontrol cooldown'ları (ms)
        const val MOVE_COOLDOWN_MS = 200L
        const val ROTATE_COOLDOWN_MS = 350L
        const val SOFT_DROP_COOLDOWN_MS = 80L
        const val HARD_DROP_COOLDOWN_MS = 600L
        // Yumruk algılama eşiği
        const val GRAB_THRESHOLD = 0.09f
        // Satır silme animasyon süresi
        const val CLEAR_ANIM_MS = 400L
    }
}
