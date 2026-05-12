package com.moveplaykids.ml.objectdetection

import android.content.Context
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetectorResult
import com.moveplaykids.ml.mediapipe.rotateBitmap

class ObjectDetectorHelper(
    private val context: Context,
    private val onResult: (ObjectDetectorResult) -> Unit,
    private val onError: (RuntimeException) -> Unit = {},
) {
    private var objectDetector: ObjectDetector? = null

    fun setup() {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(MODEL_OBJECT_DETECTOR)
                .setDelegate(Delegate.GPU)
                .build()

            val options = ObjectDetector.ObjectDetectorOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setMaxResults(5)
                .setScoreThreshold(0.45f) // Gerçek dünya için 0.7 çok yüksek
                .setResultListener { result, _ -> onResult(result) }
                .setErrorListener { error -> onError(error) }
                .build()

            objectDetector = ObjectDetector.createFromOptions(context, options)
        } catch (e: Exception) {
            setupWithCpu()
        }
    }

    private fun setupWithCpu() {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath(MODEL_OBJECT_DETECTOR)
            .setDelegate(Delegate.CPU)
            .build()

        val options = ObjectDetector.ObjectDetectorOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setMaxResults(5)
            .setScoreThreshold(0.7f)
            .setResultListener { result, _ -> onResult(result) }
            .build()

        objectDetector = ObjectDetector.createFromOptions(context, options)
    }

    fun detectAsync(imageProxy: ImageProxy, frameTime: Long) {
        val bitmap = imageProxy.toBitmap().rotateBitmap(imageProxy.imageInfo.rotationDegrees.toFloat())
        val mpImage = BitmapImageBuilder(bitmap).build()
        objectDetector?.detectAsync(mpImage, frameTime)
    }

    fun close() {
        objectDetector?.close()
        objectDetector = null
    }

    companion object {
        const val MODEL_OBJECT_DETECTOR = "efficientdet_lite0.task"
    }
}
