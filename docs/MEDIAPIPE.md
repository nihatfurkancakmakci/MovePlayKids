# MediaPipe Entegrasyon Detayları

## Kullanılacak MediaPipe Çözümleri

MediaPipe **resmi Android Tasks SDK** (`com.google.mediapipe:tasks-vision`) kullanılır.
React Native bridge yok — doğrudan Kotlin kodu, CameraX ImageProxy üzerinde çalışır.

---

### 1. Pose Landmarker (Vücut Takibi)

**Amaç:** Çocuğun vücut hareketlerini takip etmek (oyun kontrolü).

**Model:** `pose_landmarker_lite.task` (~4MB, `res/raw/` klasöründe)

**Landmark Haritası (33 nokta):**
```
Oyunda kullanılan kritik noktalar:

11 - Sol omuz      12 - Sağ omuz
13 - Sol dirsek    14 - Sağ dirsek
15 - Sol bilek     16 - Sağ bilek
23 - Sol kalça     24 - Sağ kalça
25 - Sol diz       26 - Sağ diz
```

**Kotlin Kurulumu:**
```kotlin
class PoseLandmarkerHelper(
    private val context: Context,
    private val listener: PoseListener,
) {
    private var poseLandmarker: PoseLandmarker? = null

    fun setup() {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("pose_landmarker_lite.task")
            .setDelegate(Delegate.GPU)
            .build()

        val options = PoseLandmarker.PoseLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumPoses(1)
            .setMinPoseDetectionConfidence(0.5f)
            .setMinPosePresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setResultListener { result, _ -> listener.onResult(result) }
            .setErrorListener { error -> listener.onError(error) }
            .build()

        poseLandmarker = PoseLandmarker.createFromOptions(context, options)
    }

    fun detectAsync(imageProxy: ImageProxy, frameTime: Long) {
        val mpImage = imageProxy.toMPImage()
        poseLandmarker?.detectAsync(mpImage, frameTime)
    }

    fun interface PoseListener {
        fun onResult(result: PoseLandmarkerResult)
    }
}
```

---

### 2. Hand Landmarker (El Takibi)

**Amaç:** Balon patlatma oyununda el pozisyonu ve kavrama hareketini algılamak.

**Model:** `hand_landmarker.task` (~4MB)

**Landmark Haritası (21 nokta/el):**
```
0  - Bilek
4  - Başparmak ucu
8  - İşaret parmağı ucu
12 - Orta parmak ucu
16 - Yüzük parmağı ucu
20 - Serçe parmak ucu
```

**Kotlin Kurulumu:**
```kotlin
class HandLandmarkerHelper(
    private val context: Context,
    private val listener: HandListener,
) {
    private var handLandmarker: HandLandmarker? = null

    fun setup() {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("hand_landmarker.task")
            .setDelegate(Delegate.GPU)
            .build()

        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(2)
            .setMinHandDetectionConfidence(0.5f)
            .setMinHandPresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setResultListener { result, _ -> listener.onResult(result) }
            .build()

        handLandmarker = HandLandmarker.createFromOptions(context, options)
    }
}

fun isHandGrabbing(landmarks: List<NormalizedLandmark>): Boolean {
    val palm = landmarks[0]
    val fingerTips = listOf(landmarks[4], landmarks[8], landmarks[12], landmarks[16], landmarks[20])
    val avgDist = fingerTips.map { tip ->
        sqrt((tip.x() - palm.x()).pow(2) + (tip.y() - palm.y()).pow(2))
    }.average()
    return avgDist < GRAB_DISTANCE_THRESHOLD
}
```

---

### 3. Object Detector (Nesne Tanıma)

**Amaç:** Keşif modunda ve nesne-tetikli oyun sisteminde odadaki nesneleri tanımak.

**Model:** `efficientdet_lite0.task` (~4MB)

**Kotlin Kurulumu:**
```kotlin
class ObjectDetectorHelper(
    private val context: Context,
    private val listener: ObjectListener,
) {
    private var objectDetector: ObjectDetector? = null

    fun setup() {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("efficientdet_lite0.task")
            .setDelegate(Delegate.GPU)
            .build()

        val options = ObjectDetector.ObjectDetectorOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setMaxResults(5)
            .setScoreThreshold(0.7f)
            .setResultListener { result, _ -> listener.onResult(result) }
            .build()

        objectDetector = ObjectDetector.createFromOptions(context, options)
    }
}
```

**Desteklenen Nesneler (MVP):**
```
Oyuncak:      top, balon, oyuncak ayı, lego, araba
Mobilya:      sandalye, masa, koltuk, yatak
Tekstil:      yastık, battaniye, havlu, çorap
Mutfak:       bardak, tabak, kaşık, çatal, tencere
Kırtasiye:    kitap, kalem, defter, makas, boya kalemi
Diğer:        çanta, ayakkabı, şemsiye, kova
```

---

## CameraX Entegrasyonu

```kotlin
@Composable
fun CameraView(
    onFrameAvailable: (ImageProxy) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }

    LaunchedEffect(Unit) {
        val cameraProvider = ProcessCameraProvider.getInstance(context).await()

        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }

        val imageAnalysis = ImageAnalysis.Builder()
            .setTargetResolution(Size(640, 480))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
            .also { analysis ->
                analysis.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                    onFrameAvailable(imageProxy)
                    imageProxy.close()
                }
            }

        cameraProvider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_FRONT_CAMERA,
            preview,
            imageAnalysis,
        )
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}
```

---

## Hareket Yorumlama Katmanı

```kotlin
data class MovementState(
    val leanDirection: LeanDirection = LeanDirection.CENTER,
    val leanMagnitude: Float = 0f,
    val isJumping: Boolean = false,
    val isDucking: Boolean = false,
    val leftHandPos: Offset? = null,
    val rightHandPos: Offset? = null,
    val isGrabbing: Pair<Boolean, Boolean> = false to false,
)

enum class LeanDirection { LEFT, CENTER, RIGHT }

class MovementInterpreter {
    private val history = ArrayDeque<PoseLandmarkerResult>(HISTORY_SIZE)
    private var baseShoulderHipDist = 0f

    fun interpret(result: PoseLandmarkerResult): MovementState {
        history.addLast(result)
        if (history.size > HISTORY_SIZE) history.removeFirst()

        val landmarks = result.landmarks().firstOrNull() ?: return MovementState()

        return MovementState(
            leanDirection = detectLean(landmarks),
            leanMagnitude = calculateLeanMagnitude(landmarks),
            isJumping = detectJump(landmarks),
            isDucking = detectDuck(landmarks),
            leftHandPos = landmarks.getOrNull(15)?.let { Offset(it.x(), it.y()) },
            rightHandPos = landmarks.getOrNull(16)?.let { Offset(it.x(), it.y()) },
        )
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

    private fun detectJump(landmarks: List<NormalizedLandmark>): Boolean {
        val hipY = (landmarks[23].y() + landmarks[24].y()) / 2f
        val prevHipY = history.dropLast(1).lastOrNull()?.landmarks()
            ?.firstOrNull()?.let { (it[23].y() + it[24].y()) / 2f } ?: return false
        return (prevHipY - hipY) > JUMP_THRESHOLD
    }

    private fun detectDuck(landmarks: List<NormalizedLandmark>): Boolean {
        val shoulderY = (landmarks[11].y() + landmarks[12].y()) / 2f
        val hipY = (landmarks[23].y() + landmarks[24].y()) / 2f
        val currentDist = hipY - shoulderY
        return currentDist < baseShoulderHipDist * (1f - DUCK_THRESHOLD)
    }

    companion object {
        const val LEAN_THRESHOLD = 0.15f
        const val JUMP_THRESHOLD = 0.10f
        const val DUCK_THRESHOLD = 0.12f
        const val GRAB_DISTANCE_THRESHOLD = 0.08f
        const val HISTORY_SIZE = 5
    }
}
```

---

## MLManager — Tek Giriş Noktası

```kotlin
@Singleton
class MLManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val poseHelper = PoseLandmarkerHelper(context) { result ->
        _poseState.value = movementInterpreter.interpret(result)
    }
    private val handHelper = HandLandmarkerHelper(context) { result ->
        _handState.value = result
    }
    private val objectHelper = ObjectDetectorHelper(context) { result ->
        _detectedObjects.value = result.detections()
    }
    private val movementInterpreter = MovementInterpreter()

    val poseState: StateFlow<MovementState> = _poseState.asStateFlow()
    val detectedObjects: StateFlow<List<Detection>> = _detectedObjects.asStateFlow()

    fun startPoseMode() {
        poseHelper.setup()
        handHelper.setup()
    }

    fun startExploreMode() {
        objectHelper.setup()
    }

    fun processFrame(imageProxy: ImageProxy, frameTime: Long) {
        when (currentMode) {
            Mode.POSE -> {
                poseHelper.detectAsync(imageProxy, frameTime)
                handHelper.detectAsync(imageProxy, frameTime)
            }
            Mode.OBJECT -> objectHelper.detectAsync(imageProxy, frameTime)
        }
    }

    fun stop() {
        poseHelper.close()
        handHelper.close()
        objectHelper.close()
    }
}
```

---

## Performans Optimizasyonları

### 1. GPU Delegate
Android OpenGL ES / Vulkan üzerinde GPU hızlandırma. Düşük güçlü cihazlarda CPU fallback otomatik.

### 2. Frame Atlama (Düşük Cihazlar)
```kotlin
private var frameCount = 0
private val skipInterval = if (isLowEndDevice()) 2 else 1

fun onNewFrame(imageProxy: ImageProxy) {
    if (++frameCount % skipInterval != 0) {
        imageProxy.close()
        return
    }
    mlManager.processFrame(imageProxy, System.currentTimeMillis())
}

private fun isLowEndDevice(): Boolean {
    val activityManager = context.getSystemService(ActivityManager::class.java)
    return activityManager.isLowRamDevice
}
```

### 3. Model Seçimi
| Cihaz Profili | Pose Model | Object Model |
|---------------|------------|--------------|
| Yüksek (API 31+, 6GB+ RAM) | full | efficientdet_lite2 |
| Orta (API 28+, 4GB RAM) | lite | efficientdet_lite0 |
| Düşük (API 26+, 2GB RAM) | lite + frame skip | efficientdet_lite0 + skip |

---

## Kalibrasyon Akışı

```kotlin
sealed class CalibrationState {
    object WaitingForBody : CalibrationState()
    object WaitingForStill : CalibrationState()
    data class Ready(val baseline: MovementBaseline) : CalibrationState()
}

// Sıra:
// 1. TTS: "Kameraya doğru dur ve kollarını iki yana aç!"
// 2. Tam vücut 33 landmark'ı algılanana kadar bekle
// 3. TTS: "Harika! Şimdi kollarını indir."
// 4. 1 saniyelik durağan konum → baseline kaydet
// 5. TTS: "Hazırsın! Oyun başlıyor!"
```

### Hata Durumları

| Durum | Aksiyon |
|-------|---------|
| Çocuk çerçeve dışına çıktı | TTS: "Kameranın görebildiği yere gel!" + yön oku |
| Çok karanlık (brightness < threshold) | TTS: "Odanın ışığını açabilir misin?" |
| Birden fazla kişi | En büyük pose'u seç |
| Pose kaybı > 2 saniye | Oyunu otomatik duraklat |
