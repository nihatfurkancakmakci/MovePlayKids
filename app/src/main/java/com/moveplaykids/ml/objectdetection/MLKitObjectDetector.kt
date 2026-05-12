package com.moveplaykids.ml.objectdetection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.imageclassifier.ImageClassifier

/**
 * MediaPipe ImageClassifier (EfficientNet-Lite2 - 1000 Kategori)
 *
 * NEDEN OBJECT DETECTOR'DEN İYİ:
 *  - Object Detector (COCO) sadece 80 nesneyi bilir. Çakmak, kulaklık, termos YOKTUR.
 *  - Image Classifier (ImageNet) 1000 nesneyi bilir. Çakmak, kulaklık, termos, kutu hepsi VARDIR.
 *  - Arka planı elemeyi manuel "cropCenter" ile yapıyoruz.
 */
class MLKitObjectDetector(
    private val context: Context,
    private val onResult: (List<MLKitDetection>) -> Unit,
    private val onError: (Exception) -> Unit = {},
) {
    data class MLKitDetection(
        val label: String,
        val confidence: Float,
        val left: Float = 0f,
        val top: Float = 0f,
        val right: Float = 1f,
        val bottom: Float = 1f,
    )

    private var classifier: ImageClassifier? = null

    @Volatile private var isProcessing = false
    @Volatile private var lastProcessStartMs = 0L

    // isProcessing 2 saniyeden uzun sürerse sıfırla (stuck kalmasını önle)
    private val PROCESSING_TIMEOUT_MS = 2000L

    // Zaman damgası takibi — MediaPipe kesinlikle artan bir timestamp ister
    private var lastTimestampMs = -1L

    fun setup() {
        try {
            classifier = build(Delegate.GPU)
        } catch (e: Exception) {
            try {
                classifier = build(Delegate.CPU)
            } catch (e2: Exception) {
                onError(e2)
            }
        }
    }

    private fun build(delegate: Delegate): ImageClassifier {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath(MODEL_FILE)
            .setDelegate(delegate)
            .build()

        val options = ImageClassifier.ImageClassifierOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setMaxResults(3)
            .setScoreThreshold(0.40f) // Daha yüksek eşik = daha az yanlış tanıma
            .setResultListener { result, _ ->
                val classifications = result.classificationResult().classifications()
                val categories = classifications.firstOrNull()?.categories() ?: emptyList()

                val detections = categories.map { cat ->
                    MLKitDetection(
                        label = cat.categoryName(),
                        confidence = cat.score(),
                        // Classifier bounding box vermez, ortayı baz alırız
                        left = 0.2f, top = 0.2f, right = 0.8f, bottom = 0.8f
                    )
                }.sortedByDescending { it.confidence }

                onResult(detections)
                isProcessing = false
            }
            .setErrorListener { e ->
                onError(e)
                isProcessing = false
            }
            .build()

        return ImageClassifier.createFromOptions(context, options)
    }

    fun processFrame(imageProxy: ImageProxy) {
        // Timeout kontrolü: 2 saniyeden uzun süredir işleniyorsa sıfırla
        if (isProcessing) {
            val elapsed = System.currentTimeMillis() - lastProcessStartMs
            if (elapsed > PROCESSING_TIMEOUT_MS) {
                isProcessing = false // Timeout — zorla sıfırla
            } else {
                imageProxy.close(); return
            }
        }
        isProcessing = true
        lastProcessStartMs = System.currentTimeMillis()

        val bitmap = try {
            imageProxy.toBitmap()
                .rotateBitmap(imageProxy.imageInfo.rotationDegrees.toFloat())
                .cropCenter(0.60f) // Sadece ortadaki objeye odaklansın
        } catch (e: Exception) {
            imageProxy.close()
            isProcessing = false
            return
        }
        imageProxy.close()

        try {
            val mpImage = BitmapImageBuilder(bitmap).build()
            
            // Timestamp her zaman artmalı
            var timestamp = System.currentTimeMillis()
            if (timestamp <= lastTimestampMs) timestamp = lastTimestampMs + 1
            lastTimestampMs = timestamp

            classifier?.classifyAsync(mpImage, timestamp)
        } catch (e: Exception) {
            onError(e)
            isProcessing = false
        }
    }

    fun close() {
        classifier?.close()
        classifier = null
        isProcessing = false
        lastTimestampMs = -1L
    }

    companion object {
        // ImageNet 1000 sınıflı Classifier Modeli (23MB)
        private const val MODEL_FILE = "efficientnet_lite2_cls.tflite"
    }
}

private fun Bitmap.rotateBitmap(degrees: Float): Bitmap {
    if (degrees == 0f) return this
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
}

private fun Bitmap.cropCenter(fraction: Float): Bitmap {
    val cropW = (width * fraction).toInt().coerceAtLeast(1)
    val cropH = (height * fraction).toInt().coerceAtLeast(1)
    val x = (width - cropW) / 2
    val y = (height - cropH) / 2
    return Bitmap.createBitmap(this, x, y, cropW, cropH)
}
