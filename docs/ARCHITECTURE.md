# Teknik Mimari

## Genel Bakış

```
┌─────────────────────────────────────────────────────────┐
│                    MovePlay Kids App                     │
├──────────┬──────────────┬──────────────┬────────────────┤
│  Oyunlar │  Keşif Modu  │ Ebeveyn Panel│   Ortak UI     │
├──────────┴──────────────┴──────────────┴────────────────┤
│                   UI Katmanı (Jetpack Compose)           │
│  ┌────────────┐ ┌──────────────┐ ┌───────────────────┐  │
│  │  Screens   │ │  Components  │ │   Navigation      │  │
│  │ (Compose)  │ │  (Compose)   │ │  (NavHost)        │  │
│  └────────────┘ └──────────────┘ └───────────────────┘  │
├─────────────────────────────────────────────────────────┤
│               ViewModel Katmanı (MVVM)                   │
│  ┌────────────┐ ┌──────────────┐ ┌───────────────────┐  │
│  │ Game       │ │ Explore      │ │ Parent            │  │
│  │ ViewModel  │ │ ViewModel    │ │ ViewModel         │  │
│  │ (StateFlow)│ │ (StateFlow)  │ │ (StateFlow)       │  │
│  └────────────┘ └──────────────┘ └───────────────────┘  │
├─────────────────────────────────────────────────────────┤
│                   Domain / Use Case Katmanı              │
│  ┌──────────────┐ ┌────────────┐ ┌───────────────────┐  │
│  │ Game Engine  │ │ Öneri      │ │  Analytics        │  │
│  │ (GameLoop +  │ │ Motoru     │ │  Repository       │  │
│  │  Physics)    │ │ (Nesne→    │ │                   │  │
│  │              │ │  Aktivite) │ │                   │  │
│  └──────────────┘ └────────────┘ └───────────────────┘  │
├─────────────────────────────────────────────────────────┤
│                   ML / Servis Katmanı                    │
│  ┌──────────────┐ ┌────────────┐ ┌───────────────────┐  │
│  │  MediaPipe   │ │    TTS     │ │   CameraX         │  │
│  │  Tasks SDK   │ │ Android    │ │   (ImageProxy     │  │
│  │  (Kotlin)    │ │ TextToSpeech│ │    Analyzer)     │  │
│  └──────────────┘ └────────────┘ └───────────────────┘  │
├─────────────────────────────────────────────────────────┤
│                   Veri Katmanı                           │
│  ┌──────────────┐ ┌────────────┐ ┌───────────────────┐  │
│  │    Room DB   │ │ DataStore  │ │  Objects JSON     │  │
│  │  (Skorlar,   │ │ (Settings, │ │  (Nesne-aktivite  │  │
│  │   Loglar)    │ │  PIN hash) │ │   kataloğu)       │  │
│  └──────────────┘ └────────────┘ └───────────────────┘  │
└─────────────────────────────────────────────────────────┘
```

---

## Veri Akışları

### Hareket Oyunu Akışı

```
CameraX Frame (ImageProxy)
    → MediaPipe PoseLandmarker (Kotlin, GPU delegate)
    → 33 Landmark Koordinatı
    → MovementInterpreter (eğilme/zıplama/eğilme hesapla)
    → GameViewModel (StateFlow güncelle)
    → Compose Canvas (recompose @ 60fps)
    → Çarpışma Kontrolü (altın toplama / engel)
    → Skor güncelle → Room DB kaydet
```

### Nesne → Oyun Tetikleme Akışı (YENİ)

```
CameraX Frame
    → MediaPipe ObjectDetector (Kotlin, GPU delegate)
    → Tanınan Nesne (top / balon / vb.)
    → ObjectToGameMapper
        top     → "Şut çekme oyunu oynamak ister misin?"
        balon   → "Balon patlatma oyunu başlasın mı?"
        yastık  → "Yastıklardan kale yapalım mı?"
    → TTS ile sesli soru
    → Çocuk "Evet" derse → İlgili oyun/aktivite başlat
```

### Keşif Modu Akışı

```
CameraX Frame
    → MediaPipe ObjectDetector
    → Nesne Filtresi (güven > 0.7, 30s cooldown)
    → Türkçe label dönüşümü
    → TTS ile sesli anlatım ("Bu bir yastık!")
    → Aktivite öneri motoru
    → Compose UI: büyük "Hadi Yapalım" / "Başka Bak" butonları
    → Seçime göre: adım adım aktivite rehberi veya kameraya devam
```

---

## Modül Bağımlılık Grafiği

```
                ┌────────────────┐
                │  MainActivity  │
                │  (NavHost)     │
                └───────┬────────┘
        ┌───────┬────────┼────────┬───────┐
        ▼       ▼        ▼        ▼       ▼
    HomeScreen GameScreen ExploreScreen ParentScreen OnboardScreen
        │       │         │
        ▼       ▼         ▼
    ┌───────────────────────────┐
    │      ViewModel'lar        │
    │  (Hilt inject, StateFlow) │
    └──────────────┬────────────┘
                   │
        ┌──────────┼───────────┐
        ▼          ▼           ▼
   ML Manager  GameEngine  Repository
   (MediaPipe  (GameLoop   (Room +
    CameraX)   Physics)    DataStore)
```

---

## Kritik Mimari Kararlar

### 1. On-Device Processing

**Karar:** Tüm MediaPipe ve nesne tanıma işlemleri cihaz üzerinde çalışır.

**Gerekçe:**
- Çocuk gizliliği (COPPA/KVKK)
- Sıfır ağ gecikmesi
- Offline çalışabilirlik
- Kamera görüntüleri hiçbir zaman cihaz dışına çıkmaz

**Trade-off:** Model dosyaları APK boyutunu ~25-35MB artırır, ancak gizlilik ve performans buna değer.

### 2. Kotlin + Jetpack Compose (React Native yerine)

**Karar:** Native Android geliştirme, React Native köprüsü yok.

**Gerekçe:**
- MediaPipe'ın resmi Android SDK'sı Kotlin için optimize edilmiş
- CameraX ile frame analizi native ve sıfır overhead
- GPU delegate doğrudan Android OpenGL/Vulkan üzerinde
- Proje Android odaklı, cross-platform kısıtı yok
- <100ms inference hedefi native'de kolaylıkla ulaşılır

### 3. Compose Canvas (Oyun Rendering)

**Karar:** Unity/Godot embed veya Skia yerine Jetpack Compose Canvas.

**Gerekçe:**
- Oyunlar 2D ve basit geometrilerden oluşuyor
- Compose ile ViewModel state → UI recomposition doğal entegre
- Ayrı motor eklemek APK'yı 50MB+ şişirir
- Compose animation API'leri ile 60fps spring animasyonları

### 4. MVVM + StateFlow

**Karar:** Redux/MobX/Zustand yerine Android-native MVVM.

**Gerekçe:**
- Lifecycle-aware: arka plana geçince oyun doğru duraklar
- Hilt ile dependency injection test edilebilir mimari sağlar
- StateFlow, Compose ile sıfır boilerplate reactive state

### 5. GameLoop Tasarımı

**Karar:** Ayrı thread'de çalışan sabit-adım oyun döngüsü.

```kotlin
// 60fps hedef, MediaPipe frame'den bağımsız
class GameLoop(private val onTick: (deltaMs: Long) -> Unit) {
    private val targetFrameMs = 1000L / 60
    
    fun start() = CoroutineScope(Dispatchers.Default).launch {
        var lastTime = System.currentTimeMillis()
        while (isActive) {
            val now = System.currentTimeMillis()
            val delta = now - lastTime
            onTick(delta)
            lastTime = now
            val sleep = targetFrameMs - (System.currentTimeMillis() - now)
            if (sleep > 0) delay(sleep)
        }
    }
}
```

### 6. Nesne → Aktivite/Oyun Eşleştirmesi

**Karar:** Lokal JSON veri tabanı + opsiyonel LLM fallback.

**Gerekçe:**
- MVP'de 50-100 nesne için önceden hazırlanmış katalog yeterli
- Offline zorunluluğu → lokal JSON assets klasöründe
- Top/balon gibi nesneler oyun tetikleyebilir (YENİ: `triggerGame` field)
- İnternette varsa Faz 3'te LLM ile yaratıcı öneri

---

## Gradle Bağımlılıkları

```kotlin
// build.gradle.kts (app)
dependencies {
    // Jetpack Compose
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // ViewModel + Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Hilt DI
    implementation("com.google.dagger:hilt-android:2.52")
    ksp("com.google.dagger:hilt-compiler:2.52")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // CameraX
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")

    // MediaPipe Tasks (Pose, Hand, Object Detection)
    implementation("com.google.mediapipe:tasks-vision:0.10.18")

    // TFLite (yedek model desteği)
    implementation("org.tensorflow:tensorflow-lite:2.16.1")
    implementation("org.tensorflow:tensorflow-lite-gpu:2.16.1")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Lottie (animasyonlar)
    implementation("com.airbnb.android:lottie-compose:6.6.0")

    // JSON parse
    implementation("com.google.code.gson:gson:2.11.0")
}
```

---

## Performans Bütçesi

| Metrik | Hedef | Kritik Sınır |
|--------|-------|--------------|
| FPS (oyun içi) | 60 | 30 (min) |
| MediaPipe inference | < 50ms | < 100ms |
| Nesne tanıma inference | < 80ms | < 150ms |
| TTS başlangıç gecikmesi | < 200ms | < 400ms |
| Uygulama soğuk başlangıç | < 2s | < 4s |
| Bellek kullanımı | < 180MB | < 300MB |
| APK boyutu | < 70MB | < 100MB |

---

## Güvenlik Katmanları

```
┌──────────────────────────────────┐
│ 1. Kamera Verisi                 │
│    → ImageProxy RAM'de tutulur   │
│    → Asla diske yazılmaz         │
│    → Asla ağa gönderilmez        │
│    → Frame işlenince GC'ye bırak │
├──────────────────────────────────┤
│ 2. Ebeveyn Paneli                │
│    → PIN korumalı (bcrypt hash)  │
│    → DataStore'da şifreli sakla  │
│    → Çocuk erişemez              │
├──────────────────────────────────┤
│ 3. Veri Saklama                  │
│    → Sadece skor ve aktivite log │
│    → Kişisel tanımlayıcı yok     │
│    → Room DB (şifreli - SQLCipher)│
├──────────────────────────────────┤
│ 4. Ağ İletişimi                  │
│    → MVP'de hiç yok              │
│    → Faz 2: sadece analytics sync│
│    → Certificate pinning (OkHttp)│
└──────────────────────────────────┘
```
