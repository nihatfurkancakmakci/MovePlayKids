# UI/UX Tasarım Kuralları

## Tasarım Felsefesi

> 4 yaşında bir çocuk, yardım almadan uygulamayı kullanabilmeli.

---

## Hedef Kitle Analizi

| Yaş | Okuma | Motor Beceri | Dikkat Süresi | UI Stratejisi |
|-----|-------|-------------|---------------|---------------|
| 4-5 | Yok | Gelişmekte | 5-10 dk | Sadece ikon + ses, çok büyük butonlar |
| 6-7 | Başlangıç | Orta | 10-15 dk | İkon + kısa kelimeler, büyük butonlar |
| 8-10 | Var | İyi | 15-25 dk | İkon + metin, standart butonlar |

---

## Renk Paleti

```
Birincil Renkler:
┌──────────────────────────────────────────────┐
│  #FF6B6B  Mercan (Ana aksiyon rengi)         │
│  #4ECDC4  Turkuaz (İkincil aksiyonlar)       │
│  #FFE66D  Güneş sarısı (Vurgu/ödüller)      │
│  #95E1D3  Mint yeşili (Başarı)               │
│  #F38181  Pembe (Kalpler/canlar)             │
└──────────────────────────────────────────────┘

Arka Plan:
┌──────────────────────────────────────────────┐
│  #F7F7F7  Açık gri (Ana arka plan)           │
│  #2C3E50  Koyu lacivert (Ebeveyn paneli)     │
│  #E8F4FD  Buz mavisi (Bilgi kartları)        │
└──────────────────────────────────────────────┘

Oyun Temaları:
┌──────────────────────────────────────────────┐
│  Balon Patlatma:  Gökyüzü gradyanı           │
│  Koşu Oyunu:      Orman yeşili               │
│  Engel Kaçma:     Mor/pembe                  │
│  Şut Çekme:       Çim yeşili + gece mavi     │
│  Keşif Modu:      Kamera üzerinde overlay    │
└──────────────────────────────────────────────┘
```

### Compose Theme Tanımı

```kotlin
// ui/theme/Color.kt
val Coral = Color(0xFFFF6B6B)
val Turquoise = Color(0xFF4ECDC4)
val SunYellow = Color(0xFFFFE66D)
val MintGreen = Color(0xFF95E1D3)
val SoftPink = Color(0xFFF38181)
val DarkNavy = Color(0xFF2C3E50)

// ui/theme/Theme.kt
@Composable
fun MovePlayTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = lightColorScheme(
        primary = Coral,
        secondary = Turquoise,
        tertiary = SunYellow,
        background = Color(0xFFF7F7F7),
        surface = Color.White,
    )
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MovePlayTypography,
        shapes = MovePlayShapes,
        content = content,
    )
}
```

---

## Tipografi

```kotlin
// ui/theme/Type.kt
val MovePlayTypography = Typography(
    // Nunito font ailesi — rounded, child-friendly
    displayLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 48.sp,     // Skor gösterimi
    ),
    headlineLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,     // Ekran başlıkları
    ),
    titleMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,     // Kart başlıkları
    ),
    bodyLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,     // Genel metin
    ),
    labelLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,     // Buton metni
    ),
)
```

---

## Buton Tasarımı

### Boyut Kuralları
```
Minimum dokunma alanı:   48 × 48 dp (Material You)
Önerilen (4-7 yaş):     64 × 64 dp
Ana aksiyonlar:          80 dp yükseklik veya tam genişlik
Butonlar arası mesafe:   minimum 16 dp
Ekran kenarından:        minimum 16 dp
```

### Compose Bileşenleri

```kotlin
@Composable
fun KidsActionButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "button_scale",
    )

    val haptic = LocalHapticFeedback.current

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = modifier
            .heightIn(min = 64.dp)
            .scale(scale),
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        shape = RoundedCornerShape(32.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
    ) {
        icon?.let {
            Icon(it, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
```

---

## Ekran Düzenleri

### Ana Menü

```kotlin
@Composable
fun HomeScreen(onNavigate: (Screen) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        // Avatar + İsim
        AvatarSection()

        // 2x2 grid menü
        LazyVerticalGrid(columns = GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            item { MenuCard(icon = Icons.Rounded.SportsEsports, label = "Oyunlar", onClick = { onNavigate(Screen.Games) }) }
            item { MenuCard(icon = Icons.Rounded.Explore, label = "Keşfet", onClick = { onNavigate(Screen.Explore) }) }
            item { MenuCard(icon = Icons.Rounded.EmojiEvents, label = "Skorlar", onClick = { onNavigate(Screen.Scores) }) }
            item { MenuCard(icon = Icons.Rounded.Settings, label = "Ebeveyn", onClick = { onNavigate(Screen.Parent) }) }
        }
    }
}
```

### Keşif Modu Ekranı (Kamera + Overlay)

```
┌──────────────────────────────────┐
│ [←] [Ön/Arka Kamera 🔄]         │
│ ╔══════════════════════════════╗ │
│ ║                              ║ │
│ ║    [CameraX PreviewView]     ║ │
│ ║                              ║ │
│ ║    ┌─ ─ ─ ─ ─ ─┐           ║ │
│ ║    │  YASTIK     │ ← bbox   ║ │
│ ║    └─ ─ ─ ─ ─ ─┘           ║ │
│ ║                              ║ │
│ ╚══════════════════════════════╝ │
│                                  │
│  "Yastıklardan kale yapalım mı?"│
│                                  │
│  ┌──────────┐  ┌──────────┐    │
│  │ Hadi     │  │ Başka    │    │
│  │ Yapalım! │  │ Bak 👀   │    │
│  └──────────┘  └──────────┘    │
└──────────────────────────────────┘
```

---

## Animasyon Kuralları

### Genel İlkeler
- Her etkileşim animasyonlu olmalı
- Animasyonlar 200-400ms (hızlı ama algılanabilir)
- Spring animasyonları tercih et (doğal hareket hissi)
- Abartılı (juicy) geri bildirimler: büyüme, parıltı, zıplama

### Compose Animation Kataloğu

```kotlin
// Skor sayaç animasyonu
@Composable
fun AnimatedScore(score: Int) {
    val animatedScore by animateIntAsState(
        targetValue = score,
        animationSpec = tween(durationMillis = 400, easing = EaseOutCubic),
        label = "score_counter",
    )
    Text(
        text = animatedScore.toString(),
        style = MaterialTheme.typography.displayLarge,
    )
}

// Rozet kazanma animasyonu (Lottie)
@Composable
fun BadgeEarnedAnimation(onComplete: () -> Unit) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.badge_earned))
    LottieAnimation(
        composition = composition,
        iterations = 1,
        isPlaying = true,
    )
    LaunchedEffect(Unit) { delay(1500); onComplete() }
}

// Combo ateş efekti
@Composable
fun ComboIndicator(combo: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "combo_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            tween(400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "combo_scale",
    )
    Text(
        text = "${combo}x COMBO!",
        modifier = Modifier.scale(scale),
        color = Color(0xFFFF6F00),
        style = MaterialTheme.typography.headlineLarge,
    )
}
```

### Animasyon Tablosu

| Olay | Animasyon | Süre |
|------|-----------|------|
| Ekran geçişi | slideInHorizontally + fadeIn | 300ms |
| Buton basma | scale spring (0.92 → 1.0) | 200ms |
| Puan kazanma | animateIntAsState + yukarı kayma | 400ms |
| Balon patlama | Canvas parçacık yayılma | 300ms |
| Altın toplama | sparkle + skor'a uçma | 500ms |
| Combo | sonsuz pulse scale | sürekli |
| Seviye atlama | Lottie konfeti | 1500ms |
| Rozet kazanma | Lottie + dönerek büyüme | 1000ms |
| Nesne tanıma | bounding box pulse + glow | 400ms |
| Hata/çarpışma | shake animasyonu | 200ms |

---

## Sesli Yönlendirme (VUI)

### İlkeler
- Her önemli ekranda sesli açıklama
- İlk ziyarette otomatik anlatım (DataStore ile "ilk kez mi?" takibi)
- Tekrar ziyarette anlatım yok
- Sesli anlatım sırasında ilgili UI elemanı pulse animasyonuyla vurgulanır

### Ekran Anlatımları

| Ekran | İlk Ziyaret TTS |
|-------|-----------------|
| Ana Menü | "Merhaba! Oynamak için oyunlar butonuna, keşfetmek için keşfet butonuna bas!" |
| Oyun Seçim | "Hangi oyunu oynamak istersin? Birini seç!" |
| Balon Patlatma | "Ellerini kullanarak balonları patlat! Hazır mısın?" |
| Koşu Oyunu | "Vücudunu sağa sola eğerek altınları topla! Engellere dikkat!" |
| Keşif Modu | "Tableti odana doğru tut, ne gördüğümü söyleyeyim!" |
| Şut Çekme | "Parmağınla ekranda kaydırarak şut çek! Kaleyi bul!" |

---

## Erişilebilirlik

### Minimum Gereksinimler
- Renk kontrast oranı: minimum 4.5:1 (WCAG AA)
- Dokunma alanı: minimum 48x48dp
- Metin boyutu: minimum 16sp
- TalkBack uyumu: tüm bileşenlerde `contentDescription`
- Azaltılmış hareket: `LocalReduceMotion` ile animasyonları durdur

```kotlin
@Composable
fun KidsActionButton(...) {
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 0.92f else 1f,
        ...
    )
}
```

---

## Ebeveyn Paneli UI

Kasıtlı olarak "yetişkin" tasarım — çocuğun ilgisini çekmez:
- Koyu tema (`DarkNavy` arka plan)
- Standart boyut butonlar ve metin
- PIN girişi: rakamlar her girişte karıştırılır

```kotlin
@Composable
fun ParentDashboard(viewModel: ParentViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkNavy)
            .padding(24.dp),
    ) {
        Text("Ebeveyn Paneli", color = Color.White, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(24.dp))

        // Günlük özet kartı
        DailySummaryCard(uiState.dailySummary)

        // Haftalık grafik
        WeeklyActivityChart(uiState.weeklyData)

        // Ayarlar
        SettingsSection(uiState.settings, onSettingChanged = viewModel::onSettingChanged)
    }
}
```
