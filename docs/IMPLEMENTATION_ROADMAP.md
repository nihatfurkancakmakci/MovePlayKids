# Implementasyon Yol Haritası

## Geliştirme Fazları ve Sprint Planı

Platform: **Android (Kotlin + Jetpack Compose)**
Min SDK: 26 (Android 8.0) | Target SDK: 35

---

## Faz 0: Proje Kurulumu (Sprint 1 — 1 hafta)

### Görevler

| # | Görev | Detay |
|---|-------|-------|
| 0.1 | Android Studio projesi oluştur | Empty Activity, Kotlin DSL, min SDK 26 |
| 0.2 | Jetpack Compose konfigürasyonu | BOM, Material3, Activity-Compose |
| 0.3 | Hilt kurulumu | Application class, @HiltAndroidApp |
| 0.4 | Navigation Compose | NavHost + Screen sealed class |
| 0.5 | Room + DataStore kurulumu | Database class, DAO'lar, Preferences |
| 0.6 | MovePlay tema | Renk paleti, tipografi (Nunito), şekiller |
| 0.7 | Temel ekran scaffold'ları | Home, Games, Explore, Parent boşlukları |
| 0.8 | Lint + ktlint konfigürasyonu | Kod standartları |
| 0.9 | Git repo + .gitignore | .task dosyaları dahil |

### Temel Gradle Bağımlılıkları

```kotlin
// build.gradle.kts (app)
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

dependencies {
    // Compose BOM
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.52")
    ksp("com.google.dagger:hilt-compiler:2.52")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // CameraX
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")

    // MediaPipe
    implementation("com.google.mediapipe:tasks-vision:0.10.18")

    // TFLite GPU
    implementation("org.tensorflow:tensorflow-lite-gpu:2.16.1")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Lottie
    implementation("com.airbnb.android:lottie-compose:6.6.0")

    // Gson
    implementation("com.google.code.gson:gson:2.11.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
```

### Çıktı
- Uygulama Android emülatörde ve fiziksel cihazda çalışır
- Navigation yapısı görünür
- Tema uygulanmış

---

## Faz 1: MediaPipe Entegrasyonu (Sprint 2-3 — 2 hafta)

### Görevler

| # | Görev | Detay |
|---|-------|-------|
| 1.1 | CameraX entegrasyonu | ImageAnalysis + PreviewView Compose wrapper |
| 1.2 | PoseLandmarkerHelper | GPU delegate, LIVE_STREAM modu |
| 1.3 | HandLandmarkerHelper | İki el takibi |
| 1.4 | MovementInterpreter | Landmark → MovementState dönüşümü |
| 1.5 | MLManager singleton | Hilt inject, CameraX frame yönlendirme |
| 1.6 | Kalibrasyon ekranı UI | "Kameraya doğru dur" akışı (Compose) |
| 1.7 | Kamera izin akışı | ActivityResultContracts.RequestPermission |
| 1.8 | Debug overlay | Landmark'ları Canvas'ta göster (dev build only) |
| 1.9 | Frame skip (düşük cihazlar) | `ActivityManager.isLowRamDevice` kontrolü |

### Test Senaryoları
- Sola/sağa eğilme algılanıyor mu?
- Zıplama algılanıyor mu?
- Eğilme algılanıyor mu?
- El açma/kapama algılanıyor mu?
- 2m mesafeden tam vücut görünüyor mu?
- Düşük ışıkta çalışıyor mu?
- Inference < 100ms mi?

### Çıktı
- Kamera açılır, pose landmark'ları debug overlay'de görünür
- Hareketler logcat'te loglanır

---

## Faz 2: Balon Patlatma Oyunu (Sprint 4-5 — 2 hafta)

### Görevler

| # | Görev | Detay |
|---|-------|-------|
| 2.1 | GameLoop sınıfı | 60fps sabit adım, Coroutine (Dispatchers.Default) |
| 2.2 | BalloonGameState data class | Tüm oyun state'i immutable |
| 2.3 | BalloonGameViewModel | StateFlow, GameLoop bağlantısı |
| 2.4 | BalloonSpawner | Zorluk bazlı spawn, 4 balon tipi |
| 2.5 | Compose Canvas render | Balonlar, el ikonu, arka plan |
| 2.6 | Çarpışma algılama | El pozisyonu ↔ balon bounding circle |
| 2.7 | PopParticle sistemi | Canvas parçacık animasyonu |
| 2.8 | Skor + HUD | AnimatedScore, canlar, combo |
| 2.9 | SoundPool entegrasyonu | Pop, bling, boing sesleri |
| 2.10 | Oyun geri sayımı | 3-2-1-Başla Lottie/Compose animasyonu |
| 2.11 | Oyun sonu ekranı | Skor özeti, Room'a kayıt |
| 2.12 | AdaptiveDifficultyController | 30 aksiyonda bir değerlendirme |

### Çıktı
- Tam oynanabilir balon patlatma oyunu
- El hareketi ile balon patlatma çalışıyor
- Skor Room DB'ye kaydediliyor

---

## Faz 3: Koşu Oyunu (Sprint 6-7 — 2 hafta)

### Görevler

| # | Görev | Detay |
|---|-------|-------|
| 3.1 | RunnerGameState + ViewModel | 3 şerit, karakter, engel, altın state'i |
| 3.2 | Vücut eğimi → şerit değişimi | MovementInterpreter lean → lane |
| 3.3 | Zıplama / eğilme | Jump parabola, duck anim |
| 3.4 | LevelGenerator | Prosedürel yol segmenti |
| 3.5 | Canvas render | 2.5D perspektif illüzyonu, Compose Canvas |
| 3.6 | Altın toplama çarpışması | Coin-character circle collision |
| 3.7 | Engel çarpışması | Obstacle-character box collision |
| 3.8 | Power-up sistemi | Mıknatıs, kalkan, 2x, yavaşlatma |
| 3.9 | Hız kademeli artış | Her 100m +5% hız |
| 3.10 | Skor ve mesafe | Room DB kayıt |

### Çıktı
- Vücut hareketiyle kontrol edilen endless runner
- Power-up'lar çalışıyor

---

## Faz 4: Keşif Modu (Sprint 8-9 — 2 hafta)

### Görevler

| # | Görev | Detay |
|---|-------|-------|
| 4.1 | ObjectDetectorHelper | GPU delegate, LIVE_STREAM |
| 4.2 | Nesne JSON kataloğu | 30+ nesne + aktiviteler (assets/) |
| 4.3 | ObjectCooldownManager | 30s cooldown, tekrar engelleme |
| 4.4 | Bounding box Compose overlay | Kamera üzerinde renk animasyonlu çerçeve |
| 4.5 | TTSManager | Android TextToSpeech, Türkçe, hız/perde |
| 4.6 | Nesne → Oyun tetikleme | top→şut, balon→patlatma; sesli soru + buton |
| 4.7 | Aktivite öneri UI | "Hadi Yapalım" / "Başka Bak" büyük butonlar |
| 4.8 | Adım adım rehber ekranı | TTS + progress göstergesi + "Devam" butonu |
| 4.9 | Ön/arka kamera geçişi | CameraSelector toggle |
| 4.10 | Tamamlama kutlaması | Lottie konfeti + TTS "Tebrikler!" |

### Çıktı
- Nesne tanıma ve sesli anlatım çalışıyor
- Top / balon görüldüğünde oyun tetikleniyor
- 30+ nesne için aktivite öneriyor

---

## Faz 4B: Sunum Sonrası 200 Nesneli Özel Model

Hazır model ve ImageNet/COCO etiketleri; cüzdan, priz, çöp kutusu, kalem kutusu gibi günlük nesneleri kesin tanımak için yeterli değildir. Bu fazın hedefi, uygulamadaki 200 Türkçe nesne kataloğu ile birebir eşleşen özel bir on-device model üretmektir.

### Görevler

| # | Görev | Detay |
|---|-------|-------|
| 4B.1 | 200 nesne sınıf listesini dondur | `objects.json` + `docs/CHILD_OBJECT_CATALOG.md` kaynak kabul edilir |
| 4B.2 | Veri toplama klasörü | Her sınıf için `dataset/<label>/` yapısı |
| 4B.3 | Fotoğraf hedefi | Nesne başı 50-100 fotoğraf; farklı ışık, açı, mesafe ve arka plan |
| 4B.4 | Tehlikeli nesne protokolü | Bıçak, priz, deterjan, ilaç, ocak gibi nesneler sadece yetişkin kontrollü veri |
| 4B.5 | Etiketleme | Detection için bounding box; classification için klasör etiketi |
| 4B.6 | İlk model | MobileNetV3/EfficientNet-Lite tabanlı 200 sınıflı classifier |
| 4B.7 | İkinci model | EfficientDet-Lite0 veya YOLO nano TFLite detector |
| 4B.8 | Android entegrasyon | `household_objects_200.tflite` asset; GPU/CPU fallback |
| 4B.9 | Karışma matrisi | Laptop/kişi, cüzdan/masa, priz/duvar gibi karışan sınıflar için test seti |
| 4B.10 | Kabul kriteri | Sunum nesnelerinde ilk 3 tahminde doğru etiket; kritik nesnelerde yanlış güven < %30 |

### Çıktı
- 200 nesneyi uygulama kataloğundaki Türkçe adlarla eşleştiren özel TFLite model
- Karışan nesne raporu ve test görselleri
- Offline çalışan, cihaz içinde inference yapan model akışı

---

## Faz 5: Şut Çekme Oyunu + Engelden Kaçma (Sprint 10 — 1.5 hafta)

### Görevler

| # | Görev | Detay |
|---|-------|-------|
| 5.1 | SoccerShotGame ViewModel | Kale, top fırlatma fiziği, skor |
| 5.2 | Parmak sürükleme gesture | DragGesture → güç + yön vektörü |
| 5.3 | Top fırlatma animasyonu | Parabolik yol Canvas'ta |
| 5.4 | Kaleci hareketi | Seviye bazlı sola-sağa oscillation |
| 5.5 | Gol efekti | Lottie + "GOOOL!" TTS |
| 5.6 | DodgeGame siluet render | Pose landmark → vücut path Canvas'ta |
| 5.7 | 4 yönlü engel sistemi | Üst/alt/sol/sağ |
| 5.8 | Siluet-engel çarpışma | Konveks hull intersection |
| 5.9 | Sesli engel uyarısı | Seviye 1-3'te TTS uyarı |

### Çıktı
- Şut çekme oyunu nesne tetikleyici ile bağlı
- Engelden kaçma oyunu çalışıyor

---

## Faz 6: Ebeveyn Paneli + Polish (Sprint 11 — 1 hafta)

### Görevler

| # | Görev | Detay |
|---|-------|-------|
| 6.1 | PIN giriş ekranı | BCrypt hash, karışık tuş sırası |
| 6.2 | Günlük özet kartı | Room'dan veri, top-level metrics |
| 6.3 | Haftalık aktivite grafiği | Compose Canvas bar chart |
| 6.4 | Ayarlar ekranı | Süre limiti, yaş grubu, TTS hızı |
| 6.5 | Günlük limit sistemi | Countdown timer + kilit ekranı |
| 6.6 | Onboarding akışı | İlk açılış, DataStore `FIRST_LAUNCH` |
| 6.7 | App ikonu + splash screen | Görsel kimlik, SplashScreen API |
| 6.8 | Performans profiling | Android Studio Profiler + BaselineProfile |
| 6.9 | Play Store hazırlığı | Screenshots, açıklama, içerik derecelendirme |

---

## Bağımlılık Grafiği

```
Faz 0 (Kurulum)
  │
  ▼
Faz 1 (CameraX + MediaPipe)
  │
  ├──────────┬──────────┬──────────┐
  ▼          ▼          ▼          ▼
Faz 2      Faz 3      Faz 4      Faz 4
(Balon)    (Koşu)     (Keşif)    tetikler→
                        │         Faz 5
                        └────────(Şut + Engel)
  │          │                    │
  └──────────┴────────────────────┘
                    │
                    ▼
              Faz 6 (Ebeveyn + Polish)
```

**Kritik Yol:** Faz 0 → Faz 1 → Faz 2 (ilk oynanabilir demo)

---

## Risk Matrisi

| Risk | Olasılık | Etki | Azaltma Stratejisi |
|------|----------|------|-------------------|
| MediaPipe GPU delegate uyumsuzluğu | Düşük | Yüksek | CPU fallback otomatik, cihaz profili ile model seçimi |
| Düşük cihazlarda < 30fps | Orta | Yüksek | Frame skip, lite model, profiling erken yap |
| Nesne tanıma doğruluğu | Orta | Orta | Güven eşiğini 0.7'de tut, kullanıcı testi ile ayarla |
| TTS Türkçe kalitesi | Düşük | Orta | Android platform TTS genellikle iyi; önceden kayıt fallback |
| Çocuklar hareketten sıkılır | Düşük | Yüksek | Çeşitli oyunlar + nesne tetikleyici + ödül sistemi |
| Kamera izin reddi | Orta | Yüksek | Açıklayıcı rationale dialog, iznin neden gerektiğini anlat |
