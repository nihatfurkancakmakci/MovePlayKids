package com.moveplaykids.ml.mediapipe

import android.content.Context
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult

class HandLandmarkerHelper(
    private val context: Context,
    private val onResult: (HandLandmarkerResult) -> Unit,
    private val onError: (RuntimeException) -> Unit = {},
) {
    private var handLandmarker: HandLandmarker? = null

    fun setup() {
        try {
            handLandmarker = buildLandmarker(Delegate.GPU)
        } catch (e: Exception) {
            try {
                handLandmarker = buildLandmarker(Delegate.CPU)
            } catch (e2: Exception) {
                onError(RuntimeException("HandLandmarker kurulumu başarısız: ${e2.message}", e2))
            }
        }
    }

    private fun buildLandmarker(delegate: Delegate): HandLandmarker {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath(MODEL_HAND_LANDMARKER)
            .setDelegate(delegate)
            .build()

        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(2)
            .setMinHandDetectionConfidence(0.5f)
            .setMinHandPresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setResultListener { result, _ -> onResult(result) }
            .setErrorListener { error -> onError(error) }
            .build()

        return HandLandmarker.createFromOptions(context, options)
    }

    fun detectAsync(imageProxy: ImageProxy, frameTime: Long) {
        try {
            val bitmap = imageProxy.toBitmap()
                .rotateBitmap(imageProxy.imageInfo.rotationDegrees.toFloat())
            val mpImage = BitmapImageBuilder(bitmap).build()
            handLandmarker?.detectAsync(mpImage, frameTime)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        // LIVE_STREAM modunda caller imageProxy'yi kapatıyor
    }

    fun close() {
        handLandmarker?.close()
        handLandmarker = null
    }

    companion object {
        const val MODEL_HAND_LANDMARKER = "hand_landmarker.task"
    }
}
