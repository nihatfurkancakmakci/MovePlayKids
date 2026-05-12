# Nesne Tanıma ve Öneri Sistemi

## Genel Bakış

Çocuk tableti odaya doğru tuttuğunda kameranın gördüğü nesneleri tanıyan, sesli anlatan ve bu nesnelerle:
- **Aktivite öneren** (yastık → kale yapma)
- **Oyun tetikleyen** (top → şut çekme oyunu, balon → patlatma oyunu)

sistemin tamamı **on-device** çalışır, internet gerekmez.

---

## Nesne Tanıma Pipeline

```
CameraX ImageProxy
    │
    ▼
┌──────────────────────┐
│  Frame Preprocessing │  → Bitmap dönüşümü, 320x320 resize
└──────────┬───────────┘
           │
           ▼
┌──────────────────────┐
│   MediaPipe Object   │  → efficientdet_lite0.task (GPU delegate)
│   Detector (Kotlin)  │  → Bounding box + label + confidence
└──────────┬───────────┘
           │
           ▼
┌──────────────────────┐
│   Post-processing    │  → Confidence filtreleme (>0.7)
│                      │  → Cooldown kontrolü (30s)
│                      │  → Label → Türkçe çeviri
│                      │  → Oyun tetikleyici mi? kontrol
└──────────┬───────────┘
           │
    ┌──────┴──────┐
    ▼             ▼
Oyun Tetikle   Aktivite Öner
(top, balon)   (diğer nesneler)
    │             │
    └──────┬──────┘
           ▼
┌──────────────────────┐
│  TTS + Compose UI    │  → Bounding box overlay
│                      │  → Sesli soru/öneri
│                      │  → "Hadi Yapalım" / "Başka Bak" butonları
└──────────────────────┘
```

---

## Nesne Veritabanı

### Yapı (Kotlin Data Classes)

```kotlin
data class ObjectEntry(
    val id: String,
    val labelEn: String,           // Model çıktısı (İngilizce COCO label)
    val labelTr: String,           // Türkçe görünen ad
    val descriptionTr: String,     // Çocuğa söylenecek açıklama
    val category: ObjectCategory,
    val activities: List<Activity>,
    val funFact: String? = null,
    val triggerGame: GameTrigger? = null,  // Oyun tetikleyici (top, balon)
)

data class GameTrigger(
    val gameId: String,
    val promptTr: String,          // "Bir top gördüm! Şut çekme oynayalım mı?"
    val confirmLabel: String,      // "Hadi oynayalım!"
)

data class Activity(
    val id: String,
    val title: String,
    val description: String,
    val steps: List<ActivityStep>,
    val difficulty: Difficulty,
    val ageRange: IntRange,
    val estimatedMinutes: Int,
    val physicalActivity: PhysicalLevel,
)

data class ActivityStep(
    val order: Int,
    val instruction: String,
    val durationSeconds: Int,
    val tip: String? = null,
)

enum class ObjectCategory { FURNITURE, TEXTILE, KITCHEN, TOY, STATIONERY, CLOTHING, ELECTRONICS, OTHER }
enum class Difficulty { EASY, MEDIUM, HARD }
enum class PhysicalLevel { LOW, MEDIUM, HIGH }
```

### JSON Katalog Örneği (assets/objects/objects.json)

```json
[
  {
    "id": "sports_ball",
    "labelEn": "sports ball",
    "labelTr": "Top",
    "descriptionTr": "Bir top gördüm! Toplarla çok eğlenceli oyunlar oynanır.",
    "category": "toy",
    "funFact": "Dünyada her gün milyonlarca çocuk topla oynar!",
    "triggerGame": {
      "gameId": "soccer_shot",
      "promptTr": "Bir top gördüm! Şut çekme oyunu oynayalım mı?",
      "confirmLabel": "Hadi oynayalım!"
    },
    "activities": [
      {
        "id": "ball_target",
        "title": "Hedef oyunu oynayalım!",
        "difficulty": "easy",
        "ageRange": [4, 10],
        "estimatedMinutes": 10,
        "physicalActivity": "high",
        "steps": [
          { "order": 1, "instruction": "Yere bir kova veya kutu koy.", "durationSeconds": 15 },
          { "order": 2, "instruction": "3 adım geri git.", "durationSeconds": 5 },
          { "order": 3, "instruction": "Topu kovaya atmaya çalış! Kaç tanesini atabilirsin?", "durationSeconds": 30 }
        ]
      }
    ]
  },
  {
    "id": "balloon",
    "labelEn": "balloon",
    "labelTr": "Balon",
    "descriptionTr": "Renkli bir balon! Balonlarla eğlenceli şeyler yapabiliriz.",
    "category": "toy",
    "triggerGame": {
      "gameId": "balloon_pop",
      "promptTr": "Bir balon gördüm! Balon patlatma oyununu oynayalım mı?",
      "confirmLabel": "Patlatalım!"
    },
    "activities": [
      {
        "id": "balloon_volleyball",
        "title": "Balon voleybolu oynayalım!",
        "difficulty": "easy",
        "ageRange": [4, 10],
        "estimatedMinutes": 5,
        "physicalActivity": "high",
        "steps": [
          { "order": 1, "instruction": "Balonu havayla şişir!", "durationSeconds": 20 },
          { "order": 2, "instruction": "Balonu yere düşürmeden havada tutmaya çalış!", "durationSeconds": 30 },
          { "order": 3, "instruction": "Kaç kez vurabilirsin? Say bakalım!", "durationSeconds": 30 }
        ]
      }
    ]
  },
  {
    "id": "pillow",
    "labelEn": "pillow",
    "labelTr": "Yastık",
    "descriptionTr": "Bu yumuşacık bir yastık! Yastıklarla çok eğlenceli şeyler yapabiliriz.",
    "category": "textile",
    "funFact": "Bir yastığın içinde binlerce minik tüy olabilir!",
    "activities": [
      {
        "id": "pillow-fort",
        "title": "Yastıklardan kale yapalım!",
        "difficulty": "easy",
        "ageRange": [4, 10],
        "estimatedMinutes": 10,
        "physicalActivity": "medium",
        "steps": [
          { "order": 1, "instruction": "Önce odadaki bütün yastıkları topla ve bir yere yığ!", "durationSeconds": 15, "tip": "Ne kadar çok yastık o kadar büyük kale!" },
          { "order": 2, "instruction": "Büyük yastıkları yan yana dizerek kalenin duvarlarını yap.", "durationSeconds": 20 },
          { "order": 3, "instruction": "Küçük yastıkları duvarların üstüne koy, burası kalenin kulesi olsun!", "durationSeconds": 15 },
          { "order": 4, "instruction": "Bir battaniye bul ve üstüne ört. İşte kalenin çatısı tamam!", "durationSeconds": 15, "tip": "Battaniyeyi tutması için kenarlara kitap koyabilirsin." },
          { "order": 5, "instruction": "Tebrikler! Kalen hazır! İçine gir ve keyfini çıkar!", "durationSeconds": 10 }
        ]
      }
    ]
  }
]
```

---

## Tam Nesne-Aktivite/Oyun Kataloğu (MVP)

| Nesne | Oyun Tetikler? | Aktivite 1 | Aktivite 2 | Fiziksel Seviye |
|-------|----------------|-----------|-----------|-----------------|
| Top | Şut çekme oyunu | Hedef oyunu | Sektirme sayma | Yüksek |
| Balon | Balon patlatma oyunu | Balon voleybolu | Balon patlatma yarışı | Yüksek |
| Yastık | — | Kale yapma | Yastık fırlatma | Orta-Yüksek |
| Battaniye | — | Süper kahraman pelerini | Hamak/çadır yapma | Orta |
| Çorap | — | Çorap kukla yapma | Çorap topu ile bowling | Orta |
| Kitap | — | Kitap kulesi yapma | Hikaye uydurma | Düşük-Orta |
| Bardak | — | Bardak piramidi | Bardak müziği | Düşük |
| Kaşık | — | Yumurta taşıma yarışı | Ritim tutma | Orta |
| Tencere | — | Davul çalma | Hazine sandığı | Orta |
| Havlu | — | Pelerin yapma | Çekme yarışı | Yüksek |
| Sandalye | — | Engel parkuru | Tren yapma | Yüksek |
| Boya kalemi | — | Yerde resim çizme | Hazine haritası | Düşük |
| Şapka | — | Şapka değiştirme şovu | Şapkaya top atma | Orta |
| Peluş | — | Peluş hikayesi | Peluş saklambaç | Orta |
| Kova/Sepet | — | Basket oyunu | Toplama yarışı | Yüksek |

---

## Sesli Anlatım Sistemi (Android TTS)

```kotlin
@Singleton
class TTSManager @Inject constructor(
    @ApplicationContext private val context: Context,
) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private val _isReady = MutableStateFlow(false)
    val isReady = _isReady.asStateFlow()

    init {
        tts = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("tr", "TR")
            _isReady.value = true
        }
    }

    suspend fun speak(text: String, mode: SpeechMode = SpeechMode.NORMAL) {
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1f)
        }
        val pitch = when (mode) {
            SpeechMode.EXCITED -> 1.2f
            SpeechMode.CALM    -> 1.0f
            SpeechMode.NORMAL  -> 1.1f
        }
        val speed = when (mode) {
            SpeechMode.EXCITED -> 0.9f
            SpeechMode.CALM    -> 0.75f
            SpeechMode.NORMAL  -> 0.85f
        }
        tts?.setPitch(pitch)
        tts?.setSpeechRate(speed)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
    }

    fun stop() = tts?.stop()
    fun shutdown() = tts?.shutdown()
}

enum class SpeechMode { NORMAL, EXCITED, CALM }
```

### Konuşma Akışı

```kotlin
// Nesne tanındığında çalışacak sıra
suspend fun onObjectDetected(entry: ObjectEntry) {
    // 1. Oyun tetikleyici mi?
    entry.triggerGame?.let { trigger ->
        ttsManager.speak(trigger.promptTr, SpeechMode.EXCITED)
        showGameTriggerDialog(trigger)
        return
    }

    // 2. Normal nesne anlatımı
    ttsManager.speak("Bu bir ${entry.labelTr}!", SpeechMode.EXCITED)
    delay(500)
    ttsManager.speak(entry.descriptionTr, SpeechMode.NORMAL)

    // 3. Eğlenceli bilgi (%50 ihtimalle)
    entry.funFact?.takeIf { Random.nextBoolean() }?.let {
        delay(300)
        ttsManager.speak("Biliyor musun? $it", SpeechMode.CALM)
    }

    // 4. Aktivite önerisi
    val activity = selectBestActivity(entry)
    delay(300)
    ttsManager.speak(activity.title, SpeechMode.EXCITED)

    // 5. Butonları göster
    showActivityButtons(activity)
}
```

---

## Tekrar Engelleme ve Akıllı Seçim

### Cooldown Sistemi

```kotlin
class ObjectCooldownManager {
    private val lastSeen = mutableMapOf<String, Long>()
    private val COOLDOWN_MS = 30_000L

    fun shouldAnnounce(objectId: String): Boolean {
        val lastTime = lastSeen[objectId] ?: return true
        return System.currentTimeMillis() - lastTime > COOLDOWN_MS
    }

    fun markSeen(objectId: String) {
        lastSeen[objectId] = System.currentTimeMillis()
    }
}
```

### Aktivite Seçim Algoritması

```kotlin
fun selectBestActivity(
    entry: ObjectEntry,
    userAge: Int,
    recentActivities: List<String>,
): Activity {
    val candidates = entry.activities.filter { a ->
        userAge in a.ageRange && a.id !in recentActivities
    }

    return candidates
        .ifEmpty { entry.activities }
        .maxByOrNull { a ->
            // Fiziksel aktivite seviyesi yüksek olanları tercih et
            when (a.physicalActivity) {
                PhysicalLevel.HIGH   -> 3
                PhysicalLevel.MEDIUM -> 2
                PhysicalLevel.LOW    -> 1
            }
        } ?: entry.activities.first()
}
```

---

## Nesne Koleksiyonu (Faz 2)

### Veri Modeli

```kotlin
@Entity(tableName = "discovered_objects")
data class DiscoveredObjectEntity(
    @PrimaryKey val objectId: String,
    val firstDiscoveredAt: Long,
    val timesDiscovered: Int,
    val activitiesCompleted: String,  // JSON array olarak saklanır
)

@Entity(tableName = "earned_badges")
data class EarnedBadgeEntity(
    @PrimaryKey val badgeId: String,
    val earnedAt: Long,
)
```

### Rozet Sistemi
| Rozet | Koşul |
|-------|-------|
| Küçük Kaşif | İlk 5 nesneyi keşfet |
| Mutfak Şefi | 5 mutfak nesnesini keşfet |
| Tekstil Uzmanı | 5 tekstil nesnesini keşfet |
| Süper Kaşif | 30 farklı nesneyi keşfet |
| Aktivite Kralı | 10 aktiviteyi tamamla |
| Hareket Ustası | 20 aktiviteyi tamamla |
| Top Ustası | Şut çekme oyununu 5 kez oyna |
| Kaşif Yıldız | Oyun tetikleyici nesneyi 3 farklı türde bul |
