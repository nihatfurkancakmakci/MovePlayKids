package com.moveplaykids.ui.screens.games.soccer

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moveplaykids.game.engine.GameLoop
import com.moveplaykids.service.sound.MusicManager
import com.moveplaykids.service.sound.MusicTrack
import com.moveplaykids.service.sound.SoundId
import com.moveplaykids.service.sound.SoundManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ── Model ────────────────────────────────────────────────────────────────────

data class SoccerBall(
    val position: Offset = Offset(0.5f, 0.85f),  // normalize [0..1]
    val velocity: Offset = Offset.Zero,
    val isFlying: Boolean = false,
    val scale: Float = 1f,
)

data class Goalkeeper(
    val x: Float = 0.5f,       // normalize [0..1]
    val targetX: Float = 0.5f,
    val width: Float = 0.35f,  // Genişletildi
    val speed: Float = 0.02f,  // Hızlandırıldı
    val diveDirection: Int = 0, // -1=sol, 0=merkez, 1=sağ
)

data class SoccerGameState(
    val isRunning: Boolean = false,
    val isGameOver: Boolean = false,
    val score: Int = 0,
    val round: Int = 1,
    val maxRounds: Int = 10,
    val goals: Int = 0,
    val misses: Int = 0,
    val ball: SoccerBall = SoccerBall(),
    val goalkeeper: Goalkeeper = Goalkeeper(),
    val isAiming: Boolean = true,
    val aimAngle: Float = 0f,        // -1..1 (sol..sağ)
    val aimPower: Float = 0.5f,      // 0..1
    val showResult: Boolean = false,
    val lastResultGoal: Boolean = false,
    val elapsedMs: Long = 0L,
    val dragStart: Offset? = null,
)

// ── ViewModel ────────────────────────────────────────────────────────────────

@HiltViewModel
class SoccerGameViewModel @Inject constructor(
    private val soundManager: SoundManager,
    private val musicManager: MusicManager,
) : ViewModel() {

    private val _state = MutableStateFlow(SoccerGameState())
    val state: StateFlow<SoccerGameState> = _state.asStateFlow()

    private val gameLoop = GameLoop(onTick = ::tick)
    private var screenWidth = 1080f
    private var screenHeight = 1920f

    fun setScreenSize(w: Float, h: Float) { screenWidth = w; screenHeight = h }

    fun startGame() {
        _state.value = SoccerGameState(isRunning = true)
        gameLoop.start(viewModelScope)
        musicManager.play(MusicTrack.SOCCER)
    }

    /** Parmak sürükleme başlangıcı */
    fun onDragStart(position: Offset) {
        if (!_state.value.isAiming) return
        _state.update { it.copy(dragStart = position) }
    }

    /** Parmak sürükleme — yön ve güç hesapla */
    fun onDrag(position: Offset) {
        val s = _state.value
        if (!s.isAiming || s.dragStart == null) return

        val dx = (s.dragStart!!.x - position.x) / screenWidth // Ters çekiş (Sapan mantığı)
        val dy = (position.y - s.dragStart!!.y) / screenHeight  // Ters çekiş

        val angle = (dx * 3f).coerceIn(-1f, 1f)
        val power = (dy * 2f).coerceIn(0f, 1f)

        _state.update { it.copy(aimAngle = angle, aimPower = power) }
    }

    /** Parmak bırakıldı — şut çek! */
    fun onDragEnd() {
        val s = _state.value
        if (!s.isAiming || s.ball.isFlying) return
        if (s.aimPower < 0.1f) return  // Çok zayıf çekiş, iptal

        val vx = s.aimAngle * 0.015f
        val vy = -s.aimPower * 0.025f

        // Kaleci tepkisi — Çok daha zor!
        val goalkeeperSpeed = 0.015f + (s.round * 0.003f).coerceAtMost(0.025f)
        val diveDir = when {
            s.aimAngle < -0.15f -> -1
            s.aimAngle > 0.15f -> 1
            else -> if (Random.nextBoolean()) -1 else 1
        }
        // Kaleci daha akıllı, yanlış atlama ihtimali çok daha düşük
        val actualDive = if (Random.nextFloat() < 0.6f + s.round * 0.04f) diveDir else -diveDir

        soundManager.play(SoundId.KICK)

        _state.update {
            it.copy(
                isAiming = false,
                dragStart = null,
                ball = it.ball.copy(isFlying = true, velocity = Offset(vx, vy)),
                goalkeeper = it.goalkeeper.copy(
                    speed = goalkeeperSpeed,
                    diveDirection = actualDive,
                ),
            )
        }
    }

    // ── OYUN DÖNGÜSÜ ────────────────────────────────────────────────────────
    private fun tick(deltaMs: Long) {
        val s = _state.value
        if (!s.isRunning || s.isGameOver || s.showResult) return

        val dt = deltaMs / 16f
        val elapsed = s.elapsedMs + deltaMs

        if (!s.ball.isFlying) {
            // Kaleci idle hareket
            val gk = s.goalkeeper
            val idleTarget = 0.5f + sin(elapsed / 800f) * 0.08f
            val newGkX = lerp(gk.x, idleTarget, 0.03f)
            _state.update { it.copy(goalkeeper = gk.copy(x = newGkX), elapsedMs = elapsed) }
            return
        }

        // Top uçuyor — hareket ettir
        var ball = s.ball
        val newPos = Offset(
            ball.position.x + ball.velocity.x * dt,
            ball.position.y + ball.velocity.y * dt,
        )
        val newScale = (ball.scale - 0.008f * dt).coerceAtLeast(0.3f) // Uzaklaştıkça küçülür
        ball = ball.copy(position = newPos, scale = newScale)

        // Kaleci atılıyor
        val gk = s.goalkeeper
        val diveTarget = gk.x + gk.diveDirection * 0.40f // Daha uzağa atlar
        val newGkX = lerp(gk.x, diveTarget.coerceIn(0.1f, 0.9f), gk.speed * dt * 2f) // Daha hızlı atlar

        // Gol çizgisi kontrolü (y < 0.25)
        if (ball.position.y < 0.25f) {
            val ballX = ball.position.x
            val gkLeft = newGkX - gk.width / 2f
            val gkRight = newGkX + gk.width / 2f

            val isGoal = ballX < gkLeft || ballX > gkRight  // Kalecinin dışında
            val isSideOut = ballX < 0.1f || ballX > 0.9f     // Aut

            val resultGoal = isGoal && !isSideOut

            if (resultGoal) {
                soundManager.play(SoundId.GOAL_CHEER)
            } else {
                soundManager.play(SoundId.FAIL)
            }

            _state.update {
                it.copy(
                    ball = ball.copy(isFlying = false),
                    goalkeeper = gk.copy(x = newGkX),
                    goals = if (resultGoal) it.goals + 1 else it.goals,
                    misses = if (!resultGoal) it.misses + 1 else it.misses,
                    score = if (resultGoal) it.score + (100 * s.aimPower).toInt() + 50 else it.score,
                    showResult = true,
                    lastResultGoal = resultGoal,
                    elapsedMs = elapsed,
                )
            }
            return
        }

        _state.update {
            it.copy(
                ball = ball,
                goalkeeper = gk.copy(x = newGkX),
                elapsedMs = elapsed,
            )
        }
    }

    /** Sonuç gösterildikten sonra sonraki raunda geç */
    fun nextRound() {
        val s = _state.value
        if (s.round >= s.maxRounds) {
            _state.update { it.copy(isGameOver = true, showResult = false) }
            musicManager.stop()
            soundManager.play(SoundId.APPLAUSE)
            return
        }
        _state.update {
            it.copy(
                round = it.round + 1,
                ball = SoccerBall(),
                goalkeeper = Goalkeeper(),
                isAiming = true,
                showResult = false,
                lastResultGoal = false,
            )
        }
    }

    fun pauseGame() {
        gameLoop.stop()
        musicManager.pause()
        _state.update { it.copy(isRunning = false) }
    }

    override fun onCleared() {
        gameLoop.stop()
        musicManager.stop()
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
}
