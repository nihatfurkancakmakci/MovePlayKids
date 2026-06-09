package com.moveplaykids.ui.screens.games.runner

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
import kotlin.math.abs
import kotlin.random.Random

// ── Model ────────────────────────────────────────────────────────────────────

data class RunnerCoin(val x: Float, val y: Float, val lane: Int, val collected: Boolean = false)
data class RunnerObstacle(val x: Float, val y: Float, val lane: Int, val width: Float = 100f, val height: Float = 80f)

data class RunnerGameState(
    val isRunning: Boolean = false,
    val isGameOver: Boolean = false,
    val isCountdown: Boolean = true,
    val countdownValue: Int = 3,
    val score: Int = 0,
    val coins: Int = 0,
    val distance: Int = 0,         // Metre cinsinden
    val lives: Int = 3,
    val elapsedMs: Long = 0L,
    val characterX: Float = 0.5f,  // 0.0 (sol) ile 1.0 (sağ) arası sürekli pozisyon
    val characterY: Float = 0.78f,
    val isJumping: Boolean = false,
    val isDucking: Boolean = false,
    val jumpPhase: Float = 0f,     // 0..1 jump animation
    val obstacleList: List<RunnerObstacle> = emptyList(),
    val coinList: List<RunnerCoin> = emptyList(),
    val speed: Float = 5f,
    val leanDirection: LeanDirection = LeanDirection.CENTER,
)

// ── ViewModel ────────────────────────────────────────────────────────────────

@HiltViewModel
class RunnerGameViewModel @Inject constructor(
    private val mlManager: MLManager,
    private val soundManager: SoundManager,
    private val musicManager: MusicManager,
    private val sessionRepository: GameSessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(RunnerGameState())
    val state: StateFlow<RunnerGameState> = _state.asStateFlow()

    private val gameLoop = GameLoop(onTick = ::tick)
    private var screenWidth = 1080f
    private var screenHeight = 1920f
    private var lastObstacleSpawnMs = 0L
    private var lastCoinSpawnMs = 0L
    private var hasSavedSession = false

    init {
        mlManager.movementState
            .onEach { movement ->
                // Ayna efekti düzeltmesi ve yumuşak geçiş (Dodge oyunundaki gibi)
                val targetX = when (movement.leanDirection) {
                    LeanDirection.LEFT   -> (0.5f + movement.leanMagnitude * 2.0f).coerceIn(0.15f, 0.85f) // Sola yatarsa sağa git (ayna)
                    LeanDirection.RIGHT  -> (0.5f - movement.leanMagnitude * 2.0f).coerceIn(0.15f, 0.85f) // Sağa yatarsa sola git (ayna)
                    LeanDirection.CENTER -> 0.5f
                }
                
                _state.update { s ->
                    s.copy(
                        characterX = lerp(s.characterX, targetX, 0.2f),
                        leanDirection = movement.leanDirection,
                        isJumping = movement.isJumping,
                        isDucking = movement.isDucking,
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun setScreenSize(w: Float, h: Float) { screenWidth = w; screenHeight = h }

    fun startGame() {
        lastObstacleSpawnMs = 0L
        lastCoinSpawnMs = 0L
        hasSavedSession = false
        _state.value = RunnerGameState(isRunning = true, isCountdown = false)
        mlManager.startPoseMode()
        gameLoop.start(viewModelScope)
        musicManager.play(MusicTrack.RUNNER)
    }

    fun pauseGame() {
        gameLoop.stop()
        musicManager.pause()
        _state.update { it.copy(isRunning = false) }
    }

    fun resumeGame() {
        _state.update { it.copy(isRunning = true) }
        gameLoop.start(viewModelScope)
        musicManager.resume()
    }

    // ── ANA OYUN DÖNGÜSÜ ────────────────────────────────────────────────────
    private fun tick(deltaMs: Long) {
        val s = _state.value
        if (!s.isRunning || s.isGameOver) return

        val dt = deltaMs / 16f
        val elapsed = s.elapsedMs + deltaMs

        // Hız artışı: her 100m (her ~10 saniye) %5 artış
        val speed = (5f + elapsed / 10_000f * 0.5f).coerceAtMost(12f)

        // Mesafe
        val distance = (elapsed / 100f).toInt()

        // ── Engelleri hareket ettir ──
        var obstacles = s.obstacleList.map { obs ->
            obs.copy(y = obs.y + speed * dt)
        }.filter { it.y < screenHeight + 200f }

        // ── Altınları hareket ettir ──
        var coins = s.coinList.map { coin ->
            coin.copy(y = coin.y + speed * dt)
        }.filter { it.y < screenHeight + 100f && !it.collected }

        // ── Yeni engel spawn ──
        if (elapsed - lastObstacleSpawnMs > obstacleInterval(elapsed)) {
            obstacles = obstacles + spawnObstacle()
            lastObstacleSpawnMs = elapsed
        }

        // ── Yeni altın spawn ──
        if (elapsed - lastCoinSpawnMs > 800L) {
            coins = coins + spawnCoin()
            lastCoinSpawnMs = elapsed
        }

        // ── Karakter pozisyonu hesapla ──
        val charX = s.characterX * screenWidth
        val charY = s.characterY * screenHeight
        val charW = 70f
        val charH = if (s.isDucking) 50f else 110f

        // ── Altın toplama ──
        var coinCount = s.coins
        var score = s.score
        coins = coins.map { coin ->
            val laneWidth = screenWidth / 3f
            val coinScreenX = laneWidth * coin.lane + laneWidth / 2f
            
            // X ekseninde mesafe kontrolü (sürekli karakter X vs sabit şerit X)
            val dx = abs(coinScreenX - charX)
            
            if (!coin.collected && dx < 80f &&
                coin.y > charY - charH && coin.y < charY + 30f
            ) {
                coinCount++
                score += 10
                soundManager.play(SoundId.COIN_COLLECT)
                coin.copy(collected = true)
            } else coin
        }

        // ── Engel çarpışma ──
        var lives = s.lives
        val hitObstacles = obstacles.filter { obs ->
            val laneWidth = screenWidth / 3f
            val obsX = laneWidth * obs.lane + laneWidth / 2f
            val dx = abs(obsX - charX)
            
            !s.isJumping && dx < (obs.width / 2f + charW / 2f - 10f) &&
                obs.y + obs.height > charY - charH && obs.y < charY + 20f
        }
        if (hitObstacles.isNotEmpty()) {
            lives--
            obstacles = obstacles.filter { it !in hitObstacles }
            soundManager.play(SoundId.FAIL)
        }

        // ── Jump animasyonu ──
        val jumpPhase = if (s.isJumping) (s.jumpPhase + 0.05f * dt).coerceAtMost(1f) else 0f

        _state.update {
            it.copy(
                obstacleList = obstacles,
                coinList = coins.filter { c -> !c.collected },
                score = score,
                coins = coinCount,
                distance = distance,
                lives = lives.coerceAtLeast(0),
                elapsedMs = elapsed,
                speed = speed,
                jumpPhase = jumpPhase,
                isGameOver = lives <= 0,
            )
        }

        if (lives <= 0) {
            gameLoop.stop()
            musicManager.stop()
            soundManager.play(SoundId.APPLAUSE)
            saveGameSession(score = score, durationMs = elapsed)
        }
    }

    private fun saveGameSession(score: Int, durationMs: Long) {
        if (hasSavedSession) return
        hasSavedSession = true
        viewModelScope.launch {
            sessionRepository.saveSession(
                gameId = "endless_runner",
                score = score,
                durationMs = durationMs,
                difficultyLevel = 1,
            )
        }
    }

    private fun spawnObstacle(): RunnerObstacle {
        val lane = Random.nextInt(3)
        return RunnerObstacle(
            x = 0f,
            y = -120f,
            lane = lane,
            width = 90f + Random.nextFloat() * 40f,
            height = 70f + Random.nextFloat() * 30f,
        )
    }

    private fun spawnCoin(): RunnerCoin {
        val lane = Random.nextInt(3)
        return RunnerCoin(x = 0f, y = -60f, lane = lane)
    }

    private fun obstacleInterval(elapsedMs: Long): Long =
        (2000L - (elapsedMs / 1000L) * 25L).coerceAtLeast(700L)

    fun onFrame(imageProxy: ImageProxy) = mlManager.processFrame(imageProxy)

    override fun onCleared() {
        gameLoop.stop()
        mlManager.stopAll()
        musicManager.stop()
    }
    
    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
}
