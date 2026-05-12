# CLAUDE.md - Proje Rehberi

## Proje Adı: MovePlay Kids

**Tek Cümle:** Çocukların tablet ekranlarını hareketsiz kullanmak yerine, vücut hareketleriyle oyun oynamalarını ve kamerayla çevrelerini keşfetmelerini sağlayan interaktif bir Android uygulaması.

## Hızlı Başlangıç

```bash
# Android Studio ile aç
# File > Open > proje klasörünü seç

# Gradle sync
./gradlew sync

# Debug build + cihaza yükle
./gradlew installDebug

# Unit testleri çalıştır
./gradlew test

# Instrumented testleri çalıştır (cihaz gerekli)
./gradlew connectedAndroidTest
```

## Teknoloji Kararları

| Katman | Teknoloji | Neden |
|--------|-----------|-------|
| Dil | Kotlin | Android native, coroutine desteği, null safety |
| UI Framework | Jetpack Compose | Declarative UI, animasyon, modern Android |
| Hareket Takibi | MediaPipe Tasks Android SDK | Google resmi SDK, GPU hızlandırma, düşük gecikme |
| Nesne Tanıma | MediaPipe Object Detector + TFLite | On-device, offline, hızlı inference |
| Kamera | CameraX | Lifecycle-aware, frame analiz desteği |
| Oyun Render | Compose Canvas + Custom View | Native 2D, 60fps, zero bridge overhead |
| Animasyon | Compose Animation API | Spring, tween, infinite, GPU destekli |
| Ses / TTS | Android TextToSpeech API | Platform-native, Türkçe dil desteği |
| Ses Efektleri | SoundPool + MediaPlayer | Düşük gecikme ses çalma |
| State | ViewModel + StateFlow (MVVM) | Lifecycle-safe, reaktif |
| DI | Hilt | Standart Android DI |
| Lokal DB | Room + DataStore | Tip-güvenli ORM + Preferences |
| Backend | Supabase (Faz 2) | Kotlin ktor client, gerçek zamanlı sync |
| Fizik | Özel 2D fizik (Kotlin) | Bağımlılıksız, oyuna özel |

## Proje Yapısı

```
app/
├── src/main/
│   ├── java/com/moveplaykids/
│   │   ├── ui/
│   │   │   ├── screens/
│   │   │   │   ├── home/           # Ana menü
│   │   │   │   ├── games/
│   │   │   │   │   ├── balloon/    # Balon patlatma
│   │   │   │   │   ├── runner/     # Altın toplama (endless runner)
│   │   │   │   │   ├── dodge/      # Engelden kaçma
│   │   │   │   │   └── soccer/     # Top → şut çekme (nesne tetikli)
│   │   │   │   ├── explore/        # Keşif modu
│   │   │   │   └── parent/         # Ebeveyn paneli
│   │   │   ├── components/         # Ortak Compose bileşenleri
│   │   │   └── theme/              # Renkler, tipografi, şekiller
│   │   ├── domain/
│   │   │   ├── model/              # Data class'lar
│   │   │   └── repository/         # Repository interface'leri
│   │   ├── data/
│   │   │   ├── local/
│   │   │   │   ├── dao/            # Room DAO'ları
│   │   │   │   ├── entity/         # Room entity'leri
│   │   │   │   └── datastore/      # DataStore preferences
│   │   │   ├── repository/         # Repository implementasyonları
│   │   │   └── objects/            # Nesne-aktivite JSON veritabanı
│   │   ├── ml/
│   │   │   ├── mediapipe/          # Pose + Hand Landmarker
│   │   │   ├── objectdetection/    # Object Detector
│   │   │   └── movement/           # Hareket yorumlama katmanı
│   │   ├── game/
│   │   │   ├── engine/             # Oyun döngüsü (GameLoop)
│   │   │   ├── physics/            # 2D fizik (çarpışma, hız)
│   │   │   └── models/             # Oyun nesneleri (Balon, Engel vs.)
│   │   ├── service/
│   │   │   ├── tts/                # TextToSpeech servisi
│   │   │   └── analytics/          # Çocuk aktivite takibi
│   │   └── di/                     # Hilt modülleri
│   ├── res/
│   │   ├── raw/                    # MediaPipe .task model dosyaları
│   │   ├── drawable/               # Görseller, vektörler
│   │   └── values/                 # Strings, colors, dimens
│   └── AndroidManifest.xml
├── build.gradle.kts
└── proguard-rules.pro
```

## Kritik Kurallar

1. **Çocuk Güvenliği Öncelikli**: COPPA/KVKK uyumlu olmalı. Kişisel veri toplanmaz. Kamera görüntüleri cihazda işlenir, sunucuya gönderilmez.
2. **Offline-First**: Tüm oyunlar ve nesne tanıma internet olmadan çalışmalı.
3. **Performans**: 30fps altına düşmemeli. MediaPipe inference < 100ms olmalı.
4. **Erişilebilirlik**: Büyük butonlar (min 48x48dp), yüksek kontrast, sesli yönlendirme.
5. **Yaş Grubu**: 4-10 yaş. UI'da metin minimumda, ikonlar ve sesli anlatım ağırlıklı.
6. **Android Öncelikli**: Min SDK 26 (Android 8.0), Target SDK 35. CameraX + GPU delegate zorunlu.
7. **Nesne → Oyun Tetikleme**: Kamera top görürse → şut oyunu öner, balon görürse → patlatma oyunu başlat.

## Dokümantasyon Haritası

| Dosya | İçerik |
|-------|--------|
| [docs/PRD.md](docs/PRD.md) | Ürün gereksinimleri |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Teknik mimari |
| [docs/FEATURES.md](docs/FEATURES.md) | Detaylı özellik spesifikasyonları |
| [docs/GAME_DESIGN.md](docs/GAME_DESIGN.md) | Oyun mekanikleri ve tasarım |
| [docs/MEDIAPIPE.md](docs/MEDIAPIPE.md) | MediaPipe entegrasyon detayları |
| [docs/OBJECT_RECOGNITION.md](docs/OBJECT_RECOGNITION.md) | Nesne tanıma ve öneri sistemi |
| [docs/DATABASE.md](docs/DATABASE.md) | Veritabanı şeması |
| [docs/UI_UX.md](docs/UI_UX.md) | Çocuklara yönelik UI/UX kuralları |
| [docs/IMPLEMENTATION_ROADMAP.md](docs/IMPLEMENTATION_ROADMAP.md) | Geliştirme yol haritası |
| [docs/GITHUB_REPOS.md](docs/GITHUB_REPOS.md) | Referans repolar ve Claude MCP araçları |
