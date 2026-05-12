package com.moveplaykids.game.models

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.moveplaykids.ui.theme.BalloonBlue
import com.moveplaykids.ui.theme.BalloonGold
import com.moveplaykids.ui.theme.BalloonPurple
import com.moveplaykids.ui.theme.BombBlack
import java.util.UUID

enum class BalloonType(val points: Int, val radius: Float, val color: Color) {
    NORMAL(10, 40f, BalloonBlue),
    GOLDEN(50, 28f, BalloonGold),
    RAINBOW(30, 52f, BalloonPurple),
    BOMB(-20, 36f, BombBlack),
}

data class Balloon(
    val id: String = UUID.randomUUID().toString(),
    val type: BalloonType,
    val position: Offset,
    val riseSpeed: Float,
    val wobbleOffset: Float = 0f,
    val wobblePhase: Float = 0f,
    val isPopped: Boolean = false,
)

data class PopParticle(
    val id: String = UUID.randomUUID().toString(),
    val position: Offset,
    val velocity: Offset,
    val color: Color,
    val alpha: Float = 1f,
    val radius: Float = 8f,
)

data class BalloonGameState(
    val balloons: List<Balloon> = emptyList(),
    val particles: List<PopParticle> = emptyList(),
    val score: Int = 0,
    val combo: Int = 0,
    val comboMultiplier: Float = 1f,
    val lives: Int = 3,
    val difficultyLevel: Int = 1,
    val elapsedMs: Long = 0L,
    val isRunning: Boolean = false,
    val isGameOver: Boolean = false,
    val leftHandPos: Offset? = null,
    val rightHandPos: Offset? = null,
)
