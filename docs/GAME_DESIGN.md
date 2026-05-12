# Oyun Tasarım Dokümanı

## Tasarım Felsefesi

> Her oyun mekaniği bir fiziksel harekete bağlı olmalı. Çocuk hareket etmeden puan kazanamamalı.

### Temel İlkeler
1. **Hareket = Kontrol**: Dokunmatik ekran yok, sadece vücut hareketleri
2. **Anlık Geri Bildirim**: Her hareket anında görsel + sesli yanıt üretmeli
3. **Kademeli Zorluk**: Çocuğu hayal kırıklığına uğratmadan challenge etmeli
4. **Pozitif Pekiştirme**: Başarısızlık cezalandırmaz, başarı ödüllendirilir
5. **Nesne → Oyun Tetikleme**: Gerçek dünya nesneleri oyun başlatabilir

---

## Ortak Oyun Sistemleri

### Hareket Algılama Pipeline

```kotlin
// Tüm oyunların kullandığı ortak veri sınıfı
data class MovementEvent(
    val type: MovementType,
    val confidence: Float,    // 0-1 güven skoru
    val magnitude: Float,     // Hareketin büyüklüğü
    val timestamp: Long,
)

enum class MovementType {
    LEAN_LEFT, LEAN_RIGHT, JUMP, DUCK, HAND_GRAB, HAND_WAVE
}

// Gürültü filtreleme + cooldown sistemi
class MovementEventFilter {
    private val cooldowns = mutableMapOf<MovementType, Long>()
    private val COOLDOWN_MS = 300L

    fun filter(event: MovementEvent): MovementEvent? {
        val lastTime = cooldowns[event.type] ?: 0L
        if (System.currentTimeMillis() - lastTime < COOLDOWN_MS) return null
        if (event.confidence < MIN_CONFIDENCE) return null
        cooldowns[event.type] = System.currentTimeMillis()
        return event
    }

    companion object {
        const val MIN_CONFIDENCE = 0.5f
    }
}
```

### Hareket Eşikleri

| Parametre | Değer | Açıklama |
|-----------|-------|----------|
| LEAN_THRESHOLD | 0.15f | Normalize x-offset (sola/sağa eğilme) |
| JUMP_THRESHOLD | 0.10f | Normalize y-offset (yukarı) |
| DUCK_THRESHOLD | 0.12f | Omuz-kalça mesafe azalması oranı |
| GRAB_DISTANCE | 0.08f | Parmak-avuç normalize mesafesi |
| COOLDOWN_MS | 300 | Aynı hareket tekrar algılama süresi |
| SMOOTHING_FRAMES | 5 | Kaç frame ortalaması alınacak |

### Skor Sistemi

```kotlin
data class ScoreState(
    val score: Int = 0,
    val combo: Int = 0,
    val comboMultiplier: Float = 1f,
    val difficultyMultiplier: Float = 1f,
) {
    fun addScore(basePoints: Int): ScoreState {
        val earned = (basePoints * comboMultiplier * difficultyMultiplier).toInt()
        val newCombo = combo + 1
        return copy(
            score = score + earned,
            combo = newCombo,
            comboMultiplier = when {
                newCombo >= 10 -> 3f
                newCombo >= 5  -> 2f
                newCombo >= 3  -> 1.5f
                else           -> 1f
            }
        )
    }

    fun resetCombo() = copy(combo = 0, comboMultiplier = 1f)
}
```

### Adaptif Zorluk Sistemi

```kotlin
class AdaptiveDifficultyController {
    private var successCount = 0
    private var totalCount = 0
    var difficultyLevel = 1
        private set

    fun recordAction(success: Boolean) {
        if (success) successCount++
        totalCount++

        if (totalCount % 30 == 0) evaluate() // Her 30 aksiyonda değerlendir
    }

    private fun evaluate() {
        val successRate = successCount.toFloat() / totalCount
        when {
            successRate > 0.80f && difficultyLevel < 10 -> difficultyLevel++
            successRate < 0.40f && difficultyLevel > 1  -> difficultyLevel--
        }
        successCount = 0
        totalCount = 0
    }

    val speedMultiplier get() = 1f + (difficultyLevel - 1) * 0.1f
    val spawnRateMs get() = maxOf(500, 2000 - (difficultyLevel - 1) * 150)
}
```

---

## Oyun 1: Balon Patlatma — Detaylı Tasarım

### Oyun Alanı
- Kamera görüntüsü arka planda (çocuk kendini görür)
- Balonlar Compose Canvas üzerinde render edilir
- El pozisyonu parlak bir yıldız ikonu ile gösterilir

### Spawn Sistemi

```kotlin
data class Balloon(
    val id: UUID = UUID.randomUUID(),
    val type: BalloonType,
    var position: Offset,
    val riseSpeed: Float,
    var isPopped: Boolean = false,
)

enum class BalloonType(val points: Int, val color: Color) {
    NORMAL(10, Color(0xFF64B5F6)),
    GOLDEN(50, Color(0xFFFFD700)),
    RAINBOW(30, Color(0xFFE040FB)),
    BOMB(-20, Color(0xFF212121)),
}

class BalloonSpawner(private val difficulty: AdaptiveDifficultyController) {
    fun spawnBalloon(screenWidth: Float): Balloon {
        val margin = screenWidth * 0.1f
        val x = Random.nextFloat() * (screenWidth - 2 * margin) + margin
        val type = when (Random.nextFloat()) {
            in 0f..0.10f -> BalloonType.BOMB
            in 0.10f..0.20f -> BalloonType.GOLDEN
            in 0.20f..0.30f -> BalloonType.RAINBOW
            else -> BalloonType.NORMAL
        }
        return Balloon(
            type = type,
            position = Offset(x, screenHeight),
            riseSpeed = Random.nextFloat() * 2f + 2f * difficulty.speedMultiplier,
        )
    }
}
```

### Patlama Efekti (Compose Canvas)

```kotlin
data class PopParticle(
    var position: Offset,
    val velocity: Offset,
    val color: Color,
    var alpha: Float = 1f,
    var radius: Float = 8f,
)

// Canvas'ta her frame güncellenir
fun DrawScope.drawParticles(particles: List<PopParticle>) {
    particles.forEach { p ->
        drawCircle(color = p.color.copy(alpha = p.alpha), radius = p.radius, center = p.position)
    }
}
```

### Sesler
| Olay | Ses |
|------|-----|
| Normal balon patlaması | Neşeli "pop" |
| Altın balon patlaması | Parlak "bling" |
| Bomba patlaması | Komik "boing" + üzgün ses |
| Combo | Artan tonlu "ding-ding-ding" |
| Oyun sonu | Alkış sesi |

---

## Oyun 2: Altın Toplama (Endless Runner) — Detaylı Tasarım

### Kontroller
| Hareket | Oyun Aksiyonu |
|---------|---------------|
| Vücudu sola eğ | Sol şeride geç |
| Vücudu sağa eğ | Sağ şeride geç |
| Zıpla | Engelin üstünden atla |
| Eğil | Alçak engelin altından geç |

### Yol ve Şerit Sistemi

```kotlin
data class RunnerState(
    val currentLane: Int = 1,      // 0=sol, 1=orta, 2=sağ
    val isJumping: Boolean = false,
    val isDucking: Boolean = false,
    val speed: Float = 5f,
    val score: Int = 0,
    val distanceMeters: Float = 0f,
    val coins: List<Coin> = emptyList(),
    val obstacles: List<Obstacle> = emptyList(),
    val powerUps: List<PowerUp> = emptyList(),
    val lives: Int = 3,
)

data class Obstacle(
    val lane: Int,
    var yPosition: Float,
    val type: ObstacleType,        // BLOCK, LOW_BARRIER, OVERHEAD
)

// Prosedurel yol üretimi
class LevelGenerator {
    fun generateSegment(difficulty: Int): List<Obstacle> {
        val obstacles = mutableListOf<Obstacle>()
        val coinPatterns = listOf(
            ::straightLine,
            ::arcPattern,
            ::zigzagPattern,
        )
        // Her segmentte rastgele engel + coin deseni
        repeat(difficulty.coerceIn(1, 5)) {
            obstacles += spawnObstacle(difficulty)
        }
        return obstacles
    }
}
```

### Power-up'lar
| Power-up | Efekt | Süre |
|----------|-------|------|
| Mıknatıs | Altınlar otomatik çekilir | 5 saniye |
| Kalkan | Bir engelden korur | Tek kullanım |
| 2x Puan | Tüm puanlar iki katı | 8 saniye |
| Yavaşlatma | Oyun hızı %50 azalır | 5 saniye |

---

## Oyun 3: Engelden Kaçma — Detaylı Tasarım

### Konsept
Çocuğun tam vücudunu kullanması gereken oyun. Ekranda çocuğun silueti gösterilir ve farklı yönlerden gelen engellerden fiziksel hareketlerle kaçınır.

### Siluet Sistemi (Compose Canvas)

```kotlin
// Pose landmark'larından vücut çevresi çizimi
fun DrawScope.drawBodySilhouette(
    landmarks: List<NormalizedLandmark>,
    canvasSize: Size,
    color: Color = Color(0x8000E5FF),
) {
    val points = landmarks.map { lm ->
        Offset(lm.x() * canvasSize.width, lm.y() * canvasSize.height)
    }
    // Konveks hull hesapla → Path çiz → gradient fill
    val path = buildBodyPath(points)
    drawPath(path, brush = Brush.verticalGradient(listOf(color, color.copy(alpha = 0.3f))))
}
```

### Engel Desenleri
```
Seviye 1-3 (Isınma):
- Tek yönden, yavaş, belirgin engeller
- TTS: "Dikkat! Yukarıdan geliyor, eğil!"

Seviye 4-6 (Normal):
- İki yönden, orta hız
- Sesli uyarı sadece yeni engel tiplerinde

Seviye 7-10 (Zorlu):
- Çoklu engeller, hızlı
- Sadece görsel uyarı
```

---

## Oyun 4: Nesne Tetikli Şut Çekme — Detaylı Tasarım (YENİ)

### Konsept
Kamera odada **top** tanırsa, uygulama çocuğa sorar: "Bir top gördüm! Şut çekme oyunu oynayalım mı?"
Çocuk kabul ederse kamera aktif kalır, ekranda bir kale belirir ve çocuk **parmağıyla** ekrana şut çeker.

### Tetikleme Mekanizması

```kotlin
// Nesne → Oyun eşleştirmesi
val OBJECT_TO_GAME = mapOf(
    "sports ball" to GameTrigger(
        gameId = "soccer_shot",
        promptTr = "Bir top gördüm! Şut çekme oyunu oynayalım mı?",
        confirmLabel = "Hadi oynayalım!",
    ),
    "balloon" to GameTrigger(
        gameId = "balloon_pop",
        promptTr = "Balon var! Balon patlatma oyunu oynayalım mı?",
        confirmLabel = "Patlatalım!",
    ),
    // top, balon dışındaki nesneler aktivite öneriyor (OBJECT_RECOGNITION.md)
)

data class GameTrigger(
    val gameId: String,
    val promptTr: String,
    val confirmLabel: String,
)
```

### Şut Çekme Oyunu Mekanikleri

```
Oyun Alanı:
┌──────────────────────────────────┐
│       [Kamera Görüntüsü]        │
│                                  │
│                                  │
│   ┌──────────────────────┐      │
│   │  G O L   K A L E S İ │ ←   │  Kale Compose Canvas ile çizilir
│   └──────────────────────┘      │
│                                  │
│  ← Parmakla sürükle ve bırak →  │  Şut yönü belirlenir
└──────────────────────────────────┘

Kontrol:
- Parmakla ekranda yay çizerek güç ve yön belirlenir
- Bırakınca top animasyonla fırlar
- Kaleciyi göstermek için kamera arka planda kalır
- Top kaleye girerse: Gol animasyonu + "GOOOL!" TTS
- Top çerçeve dışına çıkarsa: Komik ses + "Bir daha dene!"
```

### Zorluk Artışı
- **Seviye 1-3:** Sabit kale, büyük
- **Seviye 4-6:** Kaleci sola-sağa hareket eder
- **Seviye 7+:** Kale küçülür, kaleci hızlanır

---

## Ortak UI Elementleri

### Oyun HUD (Compose)

```kotlin
@Composable
fun GameHUD(
    score: Int,
    combo: Int,
    lives: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Skor — animasyonlu sayaç
        AnimatedScore(score)
        // Combo
        if (combo >= 3) ComboIndicator(combo)
        // Canlar
        LivesDisplay(lives)
    }
}
```

### Oyun Sonu Ekranı

```
┌──────────────────────────────────┐
│                                  │
│          ⭐ Harika! ⭐           │
│                                  │
│        Skorun: 1250              │
│     En İyi Skorun: 2100          │
│                                  │
│    🏃 45 hareket yaptın!         │
│    ⏱️ 3 dakika oynadın           │
│                                  │
│   ┌──────────┐ ┌──────────┐    │
│   │ Tekrar 🔄│ │  Ana Menü │   │
│   └──────────┘ └──────────┘    │
└──────────────────────────────────┘
```

---

## Ses Tasarımı

### Ses Efektleri (SoundPool)

```kotlin
@Singleton
class SoundManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .build()
        )
        .build()

    private val sounds = mutableMapOf<SoundId, Int>()

    fun load() {
        SoundId.entries.forEach { id ->
            sounds[id] = soundPool.load(context, id.resId, 1)
        }
    }

    fun play(id: SoundId, volume: Float = 1f) {
        sounds[id]?.let { soundPool.play(it, volume, volume, 1, 0, 1f) }
    }
}

enum class SoundId(val resId: Int) {
    POP(R.raw.balloon_pop),
    BLING(R.raw.golden_bling),
    BOING(R.raw.bomb_boing),
    COIN(R.raw.coin_collect),
    COMBO_3(R.raw.combo_3),
    COMBO_5(R.raw.combo_5),
    GOAL(R.raw.goal_cheer),
    APPLAUSE(R.raw.applause),
    UI_TAP(R.raw.ui_tap),
}
```

### Müzik (MediaPlayer)
- Her oyunun kendine özel arka plan müziği
- `AudioManager` ile ses seviyesi kontrolü
- Ebeveyn panelinden müzik kapatılabilir
