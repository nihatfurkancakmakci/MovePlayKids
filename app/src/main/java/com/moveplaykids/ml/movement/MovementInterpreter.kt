package com.moveplaykids.ml.movement

import androidx.compose.ui.geometry.Offset
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.moveplaykids.domain.model.LeanDirection
import com.moveplaykids.domain.model.MovementState
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

@Singleton
class MovementInterpreter @Inject constructor() {

    private val history = ArrayDeque<PoseLandmarkerResult>(HISTORY_SIZE)
    private var baseShoulderHipDist: Float = 0f
    private var isCalibrated = false

    fun interpret(result: PoseLandmarkerResult): MovementState {
        history.addLast(result)
        if (history.size > HISTORY_SIZE) history.removeFirst()

        val landmarks = result.landmarks().firstOrNull()
            ?: return MovementState()

        if (!isCalibrated) {
            calibrate(landmarks)
        }

        return MovementState(
            leanDirection = detectLean(landmarks),
            leanMagnitude = calculateLeanMagnitude(landmarks),
            isJumping = detectJump(landmarks),
            isDucking = detectDuck(landmarks),
            leftHandPos = landmarks.getOrNull(15)?.let { Offset(it.x(), it.y()) },
            rightHandPos = landmarks.getOrNull(16)?.let { Offset(it.x(), it.y()) },
            timestamp = System.currentTimeMillis(),
        )
    }

    private fun calibrate(landmarks: List<NormalizedLandmark>) {
        val shoulderY = (landmarks[11].y() + landmarks[12].y()) / 2f
        val hipY = (landmarks[23].y() + landmarks[24].y()) / 2f
        baseShoulderHipDist = abs(hipY - shoulderY)
        if (baseShoulderHipDist > 0.05f) isCalibrated = true
    }

    private fun detectLean(landmarks: List<NormalizedLandmark>): LeanDirection {
        val leftShoulder = landmarks[11]
        val rightShoulder = landmarks[12]
        val midX = (leftShoulder.x() + rightShoulder.x()) / 2f
        return when {
            midX < 0.5f - LEAN_THRESHOLD -> LeanDirection.LEFT
            midX > 0.5f + LEAN_THRESHOLD -> LeanDirection.RIGHT
            else -> LeanDirection.CENTER
        }
    }

    private fun calculateLeanMagnitude(landmarks: List<NormalizedLandmark>): Float {
        val midX = (landmarks[11].x() + landmarks[12].x()) / 2f
        return abs(midX - 0.5f)
    }

    private fun detectJump(landmarks: List<NormalizedLandmark>): Boolean {
        if (history.size < 2) return false
        val currentHipY = (landmarks[23].y() + landmarks[24].y()) / 2f
        val prevLandmarks = history.dropLast(1).lastOrNull()?.landmarks()?.firstOrNull()
            ?: return false
        val prevHipY = (prevLandmarks[23].y() + prevLandmarks[24].y()) / 2f
        return (prevHipY - currentHipY) > JUMP_THRESHOLD
    }

    private fun detectDuck(landmarks: List<NormalizedLandmark>): Boolean {
        if (!isCalibrated || baseShoulderHipDist <= 0f) return false
        val shoulderY = (landmarks[11].y() + landmarks[12].y()) / 2f
        val hipY = (landmarks[23].y() + landmarks[24].y()) / 2f
        val currentDist = abs(hipY - shoulderY)
        return currentDist < baseShoulderHipDist * (1f - DUCK_THRESHOLD)
    }

    fun isHandGrabbing(landmarks: List<NormalizedLandmark>): Boolean {
        val palm = landmarks[0]
        val fingerTips = listOf(landmarks[4], landmarks[8], landmarks[12], landmarks[16], landmarks[20])
        val avgDist = fingerTips.map { tip ->
            sqrt((tip.x() - palm.x()).pow(2) + (tip.y() - palm.y()).pow(2))
        }.average().toFloat()
        return avgDist < GRAB_DISTANCE_THRESHOLD
    }

    fun reset() {
        history.clear()
        isCalibrated = false
        baseShoulderHipDist = 0f
    }

    companion object {
        const val LEAN_THRESHOLD = 0.15f
        const val JUMP_THRESHOLD = 0.08f
        const val DUCK_THRESHOLD = 0.20f
        const val GRAB_DISTANCE_THRESHOLD = 0.08f
        const val HISTORY_SIZE = 5
    }
}
