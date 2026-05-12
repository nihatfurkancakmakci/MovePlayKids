# GitHub Repo Referansları

Projenin geliştirilmesinde referans alınacak, incelenecek veya doğrudan bağımlılık olarak eklenecek repolar.

---

## 1. MediaPipe / Pose & El Takibi

### Resmi Google Kaynakları

| Repo | Açıklama | Neden Önemli |
|------|----------|--------------|
| [google-ai-edge/mediapipe](https://github.com/google-ai-edge/mediapipe) | Ana MediaPipe framework | SDK, model dosyaları, API dökümantasyonu |
| [google-ai-edge/mediapipe-samples](https://github.com/google-ai-edge/mediapipe-samples) | Resmi Android Kotlin örnekleri | **Doğrudan referans al:** `examples/pose_landmarker/android`, `examples/hand_landmarker/android`, `examples/object_detection/android` |

### Topluluk Örnekleri (İncelemeye Değer)

| Repo | Açıklama | Ne Alınabilir |
|------|----------|---------------|
| [giaongo/RepDetect](https://github.com/giaongo/RepDetect) | MediaPipe Pose + CameraX + Kotlin fitness uygulaması (2025) | Pose landmark → egzersiz sayma mantığı, CameraX entegrasyonu |
| [shubham0204/AirDrawing-MediaPipe-Android](https://github.com/shubham0204/AirDrawing_with_Mediapipe_Android) | MediaPipe Hands + Jetpack Compose + CameraX | **Doğrudan uygulanabilir:** El takibi + Compose Canvas render kombinasyonu, bizim balon patlatma oyunu için birebir |
| [SurajKRB/RepDetect](https://github.com/SurajKRB/RepDetect) | MediaPipe + MLKit pose landmark Android | Alternatif implementasyon referansı |

---

## 2. Nesne Tanıma / TFLite / CameraX

| Repo | Açıklama | Ne Alınabilir |
|------|----------|---------------|
| [pablin202/object-size-estimator](https://github.com/pablin202/object-size-estimator) | TFLite + CameraX + Jetpack Compose + MVVM | **En iyi referans:** MVVM mimarisi + Compose overlay + real-time inference birleşimi |
| [surendramaran/YOLOv8-TfLite-Object-Detector](https://github.com/surendramaran/YOLOv8-TfLite-Object-Detector) | YOLOv8 TFLite Android live detection | YOLOv8 modeli MediaPipe'a alternatif olarak kullanılabilir (daha geniş sınıf yelpazesi) |
| [android/camera-samples](https://github.com/android/camera-samples) | Google resmi CameraX örnekleri | CameraX Advanced + TFLite entegrasyonu için resmi rehber |
| [tensorflow/examples](https://github.com/tensorflow/examples) | TFLite object detection Android örnekleri | `lite/examples/object_detection/android` — temel pipeline |

---

## 3. Oyun Motoru / Jetpack Compose Canvas

| Repo | Açıklama | Ne Alınabilir |
|------|----------|---------------|
| [vgupta98/compose-game](https://github.com/vgupta98/compose-game) | Compose Canvas 2D game engine | **GameLoop**, game object yönetimi, çarpışma algılama — doğrudan referans alınacak |
| [ch8n/Vektor2D](https://github.com/ch8n/Vektor2D) | Kotlin için 2D vektör matematik kütüphanesi (p5.js'den ilham) | Fizik hesaplamaları: hız vektörü, çarpışma normali, top fiziği |
| [CodeInKotLang/SnakeGame](https://github.com/CodeInKotLang/SnakeGame) | Compose Canvas snake oyunu + ses efektleri | Game loop + SoundPool + Canvas render kombinasyonu |
| [SmartToolFactory/Jetpack-Compose-Tutorials](https://github.com/SmartToolFactory/Jetpack-Compose-Tutorials) | Kapsamlı Compose tutorial serisi (Canvas bölümleri dahil) | Canvas API derinlemesine öğrenmek için — animasyon, gesture, custom drawing |

---

## 4. TTS / Ses

| Repo | Açıklama | Ne Alınabilir |
|------|----------|---------------|
| [ndenicolais/SpeechAndText](https://github.com/ndenicolais/SpeechAndText) | Kotlin + Jetpack Compose TTS & STT örneği | Compose ile TTS entegrasyonu, lifecycle yönetimi |
| [Marc-JB/TextToSpeechKt](https://github.com/Marc-JB/TextToSpeechKt) | Kotlin Multiplatform TTS kütüphanesi | Daha temiz TTS API wrapper, coroutine destekli |
| [hiteshsahu/Android-TTS-STT](https://github.com/hiteshsahu/Android-TTS-STT) | Android TTS + STT tek satır çözümü | Hızlı referans implementasyon |

> **Not:** Projemiz platform-native Android `TextToSpeech` API kullanıyor. Bu repolar implementasyon referansı içindir, doğrudan kütüphane bağımlılığı değil.

---

## 5. Claude Verimliliği — Android Geliştirme İçin MCP Araçları

Bunlar Claude Code'u Android geliştirmede çok daha güçlü hale getirir.

| Repo | Açıklama | Nasıl Kullanılır |
|------|----------|-----------------|
| [skydoves/android-skills-mcp](https://github.com/skydoves/android-skills-mcp) | **Resmi Android skills MCP server** — Material3, Compose, Kotlin skills | Claude Code'a bağla: `android-skills-mcp` kurulumu ile Claude Android best practices'i bilir |
| [dpconde/claude-android-skill](https://github.com/dpconde/claude-android-skill) | Claude Code skill: Clean Architecture, Compose, modern Android patterns | Bu projeye `.claude/skills/` altına ekle |
| [rcosteira79/android-skills](https://github.com/rcosteira79/android-skills) | Claude Code skills for Android & KMP | Compose skill, architecture skill |
| [JetBrains/mcp-jetbrains](https://github.com/JetBrains/mcp-jetbrains) | **Android Studio MCP plugin** (JetBrains Marketplace'de) | Android Studio'ya kur → Claude Code ile IDE entegrasyonu |
| [CursorTouch/Android-MCP](https://github.com/CursorTouch/Android-MCP) | Android cihaz kontrolü via MCP | Claude'un emülatörü direkt kontrol etmesi — UI test otomasyonu |
| [minhalvp/android-mcp-server](https://github.com/minhalvp/android-mcp-server) | ADB üzerinden Android cihaz kontrolü MCP server | `adb shell` komutlarını Claude'dan çalıştırma |
| [mobile-next/mobile-mcp](https://github.com/mobile-next/mobile-mcp) | Mobile cihaz kontrolü MCP (Android + iOS) | Claude'un gerçek cihazda uygulama testi yapması |

### Claude Verimlilik Kurulumu (Önerilen Sıra)

```bash
# 1. JetBrains MCP plugin — Android Studio'dan kur
#    Marketplace'de "MCP Server" by JetBrains

# 2. android-skills-mcp — Claude Code'a bağla
npx @skydoves/android-skills-mcp

# 3. android-mcp-server — emülatör kontrolü için
npx android-mcp-server
```

`.claude/settings.json` ya da MCP config dosyasına ekle:
```json
{
  "mcpServers": {
    "android-skills": {
      "command": "npx",
      "args": ["@skydoves/android-skills-mcp"]
    },
    "android-device": {
      "command": "npx",
      "args": ["android-mcp-server"]
    }
  }
}
```

---

## 6. Mimari / Boilerplate Referansları

| Repo | Açıklama | Ne Alınabilir |
|------|----------|---------------|
| [android/architecture-samples](https://github.com/android/architecture-samples) | Google resmi Android Architecture örneği | MVVM + Hilt + Room + Coroutines tam örnek |
| [skydoves/Pokedex](https://github.com/skydoves/Pokedex) | Production-grade Android Compose uygulaması | Hilt DI, ViewModel, StateFlow, Compose Navigation örneği |
| [android/compose-samples](https://github.com/android/compose-samples) | Google resmi Compose örnek uygulamaları (Jetsnack, Owl vb.) | Compose UI patterns, animasyon, tema |

---

## 7. Çocuk / Erişilebilirlik Referansları

| Repo | Açıklama | Ne Alınabilir |
|------|----------|---------------|
| [airbnb/lottie-android](https://github.com/airbnb/lottie-android) | Lottie animasyonları Android | Rozet kazanma, konfeti, oyun ödül animasyonları — `lottie-compose` kütüphanesi |
| [fornewid/photo-picker-compat](https://github.com/fornewid/photo-picker-compat) | — | — |

> Çocuk UI için özel bir Android repo bulunamadı; Google Material3 ve Compose kütüphaneleri yeterli. Animasyonlar için Lottie kritik.

---

## Özet: Projeye Direkt Etki Edecek İlk 5 Repo

1. **[google-ai-edge/mediapipe-samples](https://github.com/google-ai-edge/mediapipe-samples)** — MediaPipe Android örneklerini buradan kopyala/referans al
2. **[shubham0204/AirDrawing-MediaPipe-Android](https://github.com/shubham0204/AirDrawing_with_Mediapipe_Android)** — El takibi + Compose Canvas = balon oyununun tam pratiği
3. **[pablin202/object-size-estimator](https://github.com/pablin202/object-size-estimator)** — TFLite + CameraX + Compose MVVM = keşif modunun temeli
4. **[vgupta98/compose-game](https://github.com/vgupta98/compose-game)** — GameLoop + Canvas = tüm oyunların altyapısı
5. **[skydoves/android-skills-mcp](https://github.com/skydoves/android-skills-mcp)** — Claude Code'u Android expert yapan MCP server
