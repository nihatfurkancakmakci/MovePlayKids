package com.moveplaykids.ml

import android.app.ActivityManager
import android.content.Context
import androidx.camera.core.ImageProxy
import androidx.compose.ui.geometry.Offset
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.moveplaykids.domain.model.FingertipState
import com.moveplaykids.domain.model.MovementState
import com.moveplaykids.ml.mediapipe.HandLandmarkerHelper
import com.moveplaykids.ml.mediapipe.PoseLandmarkerHelper
import com.moveplaykids.ml.movement.MovementInterpreter
import com.moveplaykids.ml.objectdetection.MLKitObjectDetector
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * POSE_HAND  : Balon oyunu — sadece HandLandmarker (hızlı, sadece eller)
 * POSE_BODY  : Dodge oyunu — sadece PoseLandmarker (vücut hareketi)
 * OBJECT     : Keşfet modu — ML Kit nesne tespiti
 * IDLE       : Kapalı
 */
enum class MLMode { POSE_HAND, POSE_BODY, OBJECT, IDLE }

private val FINGERTIP_INDICES = listOf(4, 8, 12, 16, 20)

@Singleton
class MLManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val movementInterpreter: MovementInterpreter,
) {
    private val _movementState   = MutableStateFlow(MovementState())
    val movementState: StateFlow<MovementState> = _movementState.asStateFlow()

    private val _fingertipState  = MutableStateFlow(FingertipState())
    val fingertipState: StateFlow<FingertipState> = _fingertipState.asStateFlow()

    private val _mlKitDetections = MutableStateFlow<List<MLKitObjectDetector.MLKitDetection>>(emptyList())
    val mlKitDetections: StateFlow<List<MLKitObjectDetector.MLKitDetection>> = _mlKitDetections.asStateFlow()

    private var poseHelper: PoseLandmarkerHelper? = null
    private var handHelper: HandLandmarkerHelper? = null
    private var mlKitDetector: MLKitObjectDetector? = null

    var currentMode: MLMode = MLMode.IDLE
        private set

    private var frameCount = 0

    // ── BALON OYUNU: sadece HandLandmarker — hızlı ──────────────────────────
    fun startHandOnlyMode() {
        stopAll()
        currentMode = MLMode.POSE_HAND
        handHelper = HandLandmarkerHelper(
            context = context,
            onResult = { result -> onHandResult(result) },
        ).also { it.setup() }
    }

    // ── DODGE OYUNU: sadece PoseLandmarker — vücut hareketi ─────────────────
    fun startPoseMode() {
        stopAll()
        currentMode = MLMode.POSE_BODY
        movementInterpreter.reset()
        poseHelper = PoseLandmarkerHelper(
            context = context,
            onResult = { result -> _movementState.value = movementInterpreter.interpret(result) },
        ).also { it.setup() }
    }

    // ── NESNE MODU: ML Kit ───────────────────────────────────────────────────
    fun startObjectMode() {
        stopAll()
        currentMode = MLMode.OBJECT
        mlKitDetector = MLKitObjectDetector(
            context  = context,
            onResult = { detections -> _mlKitDetections.value = detections },
            onError  = { e -> e.printStackTrace() },
        ).also { it.setup() }
    }

    // ── FRAME İŞLEME ———————————————————————————————————
    fun processFrame(imageProxy: ImageProxy) {
        frameCount++
        when (currentMode) {
            MLMode.POSE_HAND -> {
                // Her 2 frame'de bir — 30fps@60fps kamera, yeterli ve akıcı
                if (frameCount % 2 != 0) { imageProxy.close(); return }
                val t = System.currentTimeMillis()
                handHelper?.detectAsync(imageProxy, t)
                imageProxy.close()
            }
            MLMode.POSE_BODY -> {
                if (frameCount % 2 != 0) { imageProxy.close(); return }
                val t = System.currentTimeMillis()
                poseHelper?.detectAsync(imageProxy, t)
                imageProxy.close()
            }
            MLMode.OBJECT -> {
                // Her 5 frame'de bir — nesne tarama daha yavaş, gereksiz işlem azalır
                if (frameCount % 5 != 0) { imageProxy.close(); return }
                mlKitDetector?.processFrame(imageProxy)
            }
            MLMode.IDLE -> imageProxy.close()
        }
    }

    // ── EL LANDMARK ———————————————————————————————————
    @Suppress("DEPRECATION")
    private fun onHandResult(result: HandLandmarkerResult) {
        val handedness = result.handednesses()
        val landmarks  = result.landmarks()

        var leftTips  = emptyList<Offset>()
        var rightTips = emptyList<Offset>()

        for (i in landmarks.indices) {
            val hand = landmarks[i]
            // Normalize koordinatlar [0..1] — ön kamera raw frame zaten mirror
            val tips = FINGERTIP_INDICES.mapNotNull { idx ->
                hand.getOrNull(idx)?.let { lm ->
                    // Ön kamera: MediaPipe raw frame mirror koordinatında çalışır
                    // Ekran görüntüsüyle eşleşmesi için X koordinatı ters çevrilir
                    Offset(1f - lm.x(), lm.y())
                }
            }
            val label = handedness.getOrNull(i)?.getOrNull(0)?.categoryName() ?: ""
            if (label == "Left") leftTips = tips else rightTips = tips
        }

        _fingertipState.value = FingertipState(
            leftFingertips  = leftTips,
            rightFingertips = rightTips,
        )
        _movementState.value = _movementState.value.copy(
            leftHandPos  = leftTips.getOrNull(1),
            rightHandPos = rightTips.getOrNull(1),
        )
    }

    // Stabilite mantığı artık doğrudan ViewModel'da.


    fun stopAll() {
        poseHelper?.close()
        handHelper?.close()
        mlKitDetector?.close()
        poseHelper    = null
        handHelper    = null
        mlKitDetector = null
        currentMode   = MLMode.IDLE
        frameCount    = 0
        _fingertipState.value   = FingertipState()
        _mlKitDetections.value  = emptyList()
    }
}
