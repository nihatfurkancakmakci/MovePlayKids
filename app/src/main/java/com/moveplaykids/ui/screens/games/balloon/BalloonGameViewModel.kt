package com.moveplaykids.ui.screens.games.balloon

import androidx.camera.core.ImageProxy
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moveplaykids.data.repository.GameSessionRepository
import com.moveplaykids.game.engine.AdaptiveDifficulty
import com.moveplaykids.game.engine.GameLoop
import com.moveplaykids.game.models.Balloon
import com.moveplaykids.game.models.BalloonGameState
import com.moveplaykids.game.models.BalloonType
import com.moveplaykids.game.models.PopParticle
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
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

@HiltViewModel
class BalloonGameViewModel @Inject constructor(
    private val mlManager: MLManager,
    private val soundManager: SoundManager,
    private val musicManager: MusicManager,
    private val sessionRepository: GameSessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BalloonGameState())
    val state: StateFlow<BalloonGameState> = _state.asStateFlow()

    private val difficulty = AdaptiveDifficulty()
    private val gameLoop = GameLoop(onTick = ::tick)

    private var screenWidth = 1080f
    private var screenHeight = 1920f
    private var lastSpawnMs = 0L
    private var hasSavedSession = false

    // Mevcut 10 parmak ucu — normalize [0..1], her tick'te kullanılıyor
    @Volatile private var currentFingertips: List<Offset> = emptyList()

    init {
        // HandLandmarker → 10 parmak ucu pozisyonu
        mlManager.fingertipState
            .onEach { fingerState ->
                currentFingertips = fingerState.allTips
                // UI'da el imleçleri için sol/sağ işaret parmağı ucu
                _state.update { s ->
                    s.copy(
                        leftHandPos  = fingerState.leftFingertips.getOrNull(1),
                        rightHandPos = fingerState.rightFingertips.getOrNull(1),
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun setScreenSize(w: Float, h: Float) { screenWidth = w; screenHeight = h }

    fun startGame() {
        difficulty.reset()
        lastSpawnMs = 0L
        hasSavedSession = false
        currentFingertips = emptyList()
        _state.value = BalloonGameState(isRunning = true)
        mlManager.startHandOnlyMode()   // Sadece HandLandmarker — hızlı
        gameLoop.start(viewModelScope)
        musicManager.play(MusicTrack.BALLOON)  // 🎵 Arka plan müziği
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

        val elapsed = s.elapsedMs + deltaMs
        var balloons = fallBalloons(s.balloons, deltaMs)      // Balonlar AŞAĞI düşer
        var particles = updateParticles(s.particles, deltaMs)
        var lives = s.lives
        var score = s.score
        var combo = s.combo

        // Yeni balon spawn — ekranın ÜSTÜNDEN
        if (elapsed - lastSpawnMs > difficulty.spawnIntervalMs &&
            balloons.count { !it.isPopped } < difficulty.maxBalloons
        ) {
            balloons = balloons + spawnBalloon()
            lastSpawnMs = elapsed
        }

        // Ekran ALTINDAN çıkan balonlar → can kaybet
        val escaped = balloons.filter { !it.isPopped && it.position.y > screenHeight + 120f }
        if (escaped.isNotEmpty()) {
            lives -= escaped.size
            combo = 0
            balloons = balloons.filter { it !in escaped }
        }

        // ── PARMAK UCU ÇARPIŞMA KONTROLÜ ────────────────────────────────────
        // Normalize koordinatları ekran koordinatlarına çevir (X flip yapılmış, MLManager'da)
        val screenTips = currentFingertips.map { tip ->
            Offset(tip.x * screenWidth, tip.y * screenHeight)
        }

        val collision = checkCollisions(balloons, screenTips, combo, s.comboMultiplier)
        balloons = collision.balloons
        particles = particles + collision.particles
        score += collision.score
        combo = collision.combo

        val comboMult = when {
            combo >= 10 -> 3f; combo >= 5 -> 2f; combo >= 3 -> 1.5f; else -> 1f
        }

        balloons = balloons.filter { !it.isPopped }

        _state.update {
            it.copy(
                balloons = balloons,
                particles = particles,
                score = score,
                combo = combo,
                comboMultiplier = comboMult,
                lives = lives.coerceAtLeast(0),
                elapsedMs = elapsed,
                isGameOver = lives <= 0,
            )
        }

        if (lives <= 0) {
            gameLoop.stop()
            musicManager.stop()
            saveGameSession(score = score, durationMs = elapsed)
        }
    }

    /** Balonlar YUKARI değil AŞAĞI düşer — çocuk elleriyle yakalar/patlatır */
    private fun saveGameSession(score: Int, durationMs: Long) {
        if (hasSavedSession) return
        hasSavedSession = true
        viewModelScope.launch {
            sessionRepository.saveSession(
                gameId = "balloon_pop",
                score = score,
                durationMs = durationMs,
                difficultyLevel = 1,
            )
        }
    }

    private fun fallBalloons(balloons: List<Balloon>, deltaMs: Long): List<Balloon> {
        val dt = deltaMs / 16f
        return balloons.map { b ->
            val newPhase = b.wobblePhase + 0.04f * dt
            val wobble = sin(newPhase) * 4f           // hafif sallanma
            b.copy(
                position = Offset(
                    b.position.x + wobble,
                    b.position.y + b.riseSpeed * dt,  // + = aşağı
                ),
                wobblePhase = newPhase,
            )
        }
    }

    private fun updateParticles(particles: List<PopParticle>, deltaMs: Long): List<PopParticle> {
        val dt = deltaMs / 16f
        return particles
            .map { p ->
                p.copy(
                    position = p.position + Offset(p.velocity.x * dt, p.velocity.y * dt),
                    alpha    = (p.alpha - 0.04f * dt).coerceAtLeast(0f),
                    radius   = (p.radius - 0.3f * dt).coerceAtLeast(0f),
                )
            }
            .filter { it.alpha > 0f }
    }

    private data class CollisionResult(
        val balloons: List<Balloon>,
        val particles: List<PopParticle>,
        val score: Int,
        val combo: Int,
    )

    /**
     * Her parmak ucu bir çarpışma noktası.
     * NORMALIZE koordinatlar → ekran pixel'e çevrilir.
     * Temas yarıçapı = balon_r + 120px (parmak kalınlığı + tolerans)
     * Büyük tolerans = parmağın tam üsterlinde olmak zorunda değil, yakın olmak yeter.
     */
    private fun checkCollisions(
        balloons: List<Balloon>,
        screenTips: List<Offset>,
        combo: Int,
        multiplier: Float,
    ): CollisionResult {
        var newCombo = combo
        var earned = 0
        val newParticles = mutableListOf<PopParticle>()

        val result = balloons.map { balloon ->
            if (balloon.isPopped) return@map balloon

            val touchRadius = balloon.type.radius + 120f  // parmak temas toleransı

            val hit = screenTips.any { tip ->
                val dx = tip.x - balloon.position.x
                val dy = tip.y - balloon.position.y
                sqrt(dx * dx + dy * dy) < touchRadius
            }

            if (hit) {
                val pts = (balloon.type.points * multiplier).toInt()
                earned += pts
                if (balloon.type == BalloonType.BOMB) {
                    newCombo = 0
                    soundManager.play(SoundId.FAIL)
                } else {
                    newCombo += 1
                    soundManager.play(SoundId.BALLOON_POP)
                }
                difficulty.recordAction(success = balloon.type != BalloonType.BOMB)
                newParticles += burst(balloon.position, balloon.type.color)
                balloon.copy(isPopped = true)
            } else balloon
        }

        return CollisionResult(result, newParticles, earned, newCombo)
    }

    private fun burst(center: Offset, color: Color): List<PopParticle> =
        (0 until 12).map { i ->
            val angle = (i * 30f) * (Math.PI / 180.0).toFloat()
            val speed = Random.nextFloat() * 9f + 6f
            PopParticle(
                position = center,
                velocity = Offset(cos(angle) * speed, sin(angle) * speed),
                color = color,
            )
        }

    /** Balonlar ekranın ÜSTÜNDEN spawn olur — y = -100 */
    private fun spawnBalloon(): Balloon {
        val margin = screenWidth * 0.1f
        val x = Random.nextFloat() * (screenWidth - 2 * margin) + margin
        val type = when {
            Random.nextFloat() < 0.08f -> BalloonType.BOMB
            Random.nextFloat() < 0.15f -> BalloonType.GOLDEN
            Random.nextFloat() < 0.10f -> BalloonType.RAINBOW
            else                       -> BalloonType.NORMAL
        }
        return Balloon(
            type        = type,
            position    = Offset(x, -100f),   // ÜSTTEN başla
            riseSpeed   = (2.0f + Random.nextFloat() * 1.5f) * difficulty.speedMultiplier,
            wobblePhase = Random.nextFloat() * 6.28f,
        )
    }

    fun onFrame(imageProxy: ImageProxy) = mlManager.processFrame(imageProxy)

    override fun onCleared() {
        gameLoop.stop()
        mlManager.stopAll()
        musicManager.stop()
    }
}
