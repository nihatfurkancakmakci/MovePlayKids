package com.moveplaykids.ui.screens.games.dodge

import androidx.camera.core.ImageProxy
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moveplaykids.data.repository.GameSessionRepository
import com.moveplaykids.domain.model.LeanDirection
import com.moveplaykids.game.engine.GameLoop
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
import kotlin.random.Random

// ── Model ──────────────────────────────────────────────────────────────────
data class Obstacle(
    val x: Float,
    val y: Float,
    val width: Float = 120f,
    val height: Float = 80f,
    val speed: Float,
    val lane: Int, // 0=sol, 1=orta, 2=sağ
)

data class DodgeGameState(
    val isRunning: Boolean = false,
    val isGameOver: Boolean = false,
    val score: Int = 0,
    val lives: Int = 3,
    val elapsedMs: Long = 0L,
    val obstacles: List<Obstacle> = emptyList(),
    val characterX: Float = 0.5f,   // normalize [0..1]
    val characterY: Float = 0.80f,
    val leanDirection: LeanDirection = LeanDirection.CENTER,
    val leanMagnitude: Float = 0f,
    val isJumping: Boolean = false,
    val isDucking: Boolean = false,
)

// ── ViewModel ──────────────────────────────────────────────────────────────
@HiltViewModel
class DodgeGameViewModel @Inject constructor(
    private val mlManager: MLManager,
    private val soundManager: SoundManager,
    private val musicManager: MusicManager,
    private val sessionRepository: GameSessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DodgeGameState())
    val state: StateFlow<DodgeGameState> = _state.asStateFlow()

    private val gameLoop = GameLoop(onTick = ::tick)
    private var screenWidth  = 1080f
    private var screenHeight = 1920f
    private var lastSpawnMs  = 0L
    private var hasSavedSession = false

    init {
        // MediaPipe PoseLandmarker → omuz eğimi → karakter yönlendirme
        mlManager.movementState
            .onEach { movement ->
                // Raw MediaPipe koordinatında: çocuk bedeni sağa eğilir → midX azalır (mirror frame)
                // Bu yüzden LEFT/RIGHT swap — ekranda gördüğüyle eşleşsin
                val targetX = when (movement.leanDirection) {
                    LeanDirection.LEFT   -> (0.5f + movement.leanMagnitude * 2.5f).coerceIn(0.55f, 0.95f) // mirror: LEFT = karakterin sağı
                    LeanDirection.RIGHT  -> (0.5f - movement.leanMagnitude * 2.5f).coerceIn(0.05f, 0.45f) // mirror: RIGHT = karakterin solu
                    LeanDirection.CENTER -> 0.5f
                }
                _state.update { s ->
                    s.copy(
                        characterX    = lerp(s.characterX, targetX, 0.25f),
                        leanDirection = movement.leanDirection,
                        leanMagnitude = movement.leanMagnitude,
                        isJumping     = movement.isJumping,
                        isDucking     = movement.isDucking,
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun setScreenSize(w: Float, h: Float) { screenWidth = w; screenHeight = h }

    fun startGame() {
        lastSpawnMs = 0L
        hasSavedSession = false
        _state.value = DodgeGameState(isRunning = true)
        mlManager.startPoseMode()
        gameLoop.start(viewModelScope)
        musicManager.play(MusicTrack.DODGE)
    }

    fun pauseGame() {
        gameLoop.stop()
        musicManager.pause()
        _state.update { it.copy(isRunning = false) }
    }

    // ── OYUN DÖNGÜSÜ ───────────────────────────────────────────────────────
    private fun tick(deltaMs: Long) {
        val s = _state.value
        if (!s.isRunning || s.isGameOver) return

        val elapsed   = s.elapsedMs + deltaMs
        val speedMult = 1f + elapsed / 30_000f

        // Engelleri aşağı taşı
        var obstacles = s.obstacles.map { obs ->
            obs.copy(y = obs.y + obs.speed * (deltaMs / 16f) * speedMult)
        }

        // Ekranı geçen engelleri temizle + skor
        val passed = obstacles.count { it.y > screenHeight + it.height * 2 }
        val scoreGained = passed * 10
        obstacles = obstacles.filter { it.y <= screenHeight + it.height * 2 }

        // Yeni engel üret
        if (elapsed - lastSpawnMs > spawnInterval(elapsed)) {
            obstacles = obstacles + spawnObstacle()
            lastSpawnMs = elapsed
        }

        // Çarpışma
        val charX = s.characterX * screenWidth
        val charY = s.characterY * screenHeight
        val charW = 80f
        val charH = if (s.isDucking) 60f else 120f

        var lives = s.lives
        val hit = obstacles.filter { obs ->
            !s.isJumping && rectOverlap(
                charX - charW / 2, charY - charH, charX + charW / 2, charY,
                obs.x - obs.width / 2, obs.y, obs.x + obs.width / 2, obs.y + obs.height,
            )
        }
        if (hit.isNotEmpty()) {
            lives--
            obstacles = obstacles.filter { it !in hit }
            soundManager.play(SoundId.FAIL)
        }

        _state.update {
            it.copy(
                obstacles  = obstacles,
                score      = it.score + scoreGained,
                lives      = lives.coerceAtLeast(0),
                elapsedMs  = elapsed,
                isGameOver = lives <= 0,
            )
        }

        if (lives <= 0) {
            gameLoop.stop()
            musicManager.stop()
            saveGameSession(score = _state.value.score, durationMs = elapsed)
        }
    }

    private fun saveGameSession(score: Int, durationMs: Long) {
        if (hasSavedSession) return
        hasSavedSession = true
        viewModelScope.launch {
            sessionRepository.saveSession(
                gameId = "dodge_game",
                score = score,
                durationMs = durationMs,
                difficultyLevel = 1,
            )
        }
    }

    private fun spawnObstacle(): Obstacle {
        val lane = Random.nextInt(3)
        val laneX = when (lane) {
            0    -> screenWidth * 0.2f
            1    -> screenWidth * 0.5f
            else -> screenWidth * 0.8f
        }
        return Obstacle(
            x     = laneX,
            y     = -100f,
            speed = 4f + Random.nextFloat() * 3f,
            lane  = lane,
            width = 100f + Random.nextFloat() * 60f,
        )
    }

    private fun spawnInterval(elapsedMs: Long): Long =
        (2500L - (elapsedMs / 1000L) * 30L).coerceAtLeast(800L)

    fun onFrame(imageProxy: ImageProxy) = mlManager.processFrame(imageProxy)

    override fun onCleared() {
        gameLoop.stop()
        mlManager.stopAll()
        musicManager.stop()
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun rectOverlap(
        ax1: Float, ay1: Float, ax2: Float, ay2: Float,
        bx1: Float, by1: Float, bx2: Float, by2: Float,
    ) = ax1 < bx2 && ax2 > bx1 && ay1 < by2 && ay2 > by1
}
