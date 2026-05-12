package com.moveplaykids.domain.model

import androidx.compose.ui.geometry.Offset

data class MovementState(
    val leanDirection: LeanDirection = LeanDirection.CENTER,
    val leanMagnitude: Float = 0f,
    val isJumping: Boolean = false,
    val isDucking: Boolean = false,
    val leftHandPos: Offset? = null,
    val rightHandPos: Offset? = null,
    val isLeftGrabbing: Boolean = false,
    val isRightGrabbing: Boolean = false,
    val timestamp: Long = 0L,
)

enum class LeanDirection { LEFT, CENTER, RIGHT }

data class MovementEvent(
    val type: MovementType,
    val confidence: Float,
    val magnitude: Float,
    val timestamp: Long = System.currentTimeMillis(),
)

enum class MovementType {
    LEAN_LEFT, LEAN_RIGHT, JUMP, DUCK, HAND_GRAB, HAND_WAVE, NONE
}
