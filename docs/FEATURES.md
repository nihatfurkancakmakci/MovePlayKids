# Detaylı Özellik Spesifikasyonları

## F1: MediaPipe Hareket Takibi

### Açıklama
CameraX ile alınan kamera karelerini MediaPipe Tasks Android SDK'ya besleyerek çocuğun vücut ve el hareketlerini gerçek zamanlı takip etme.

### Teknik Detay
- **Model:** MediaPipe Pose Landmarker (33 landmark) + Hand Landmarker (21 landmark/el)
- **Çalışma modu:** LIVE_STREAM (asenkron callback)
- **Delegate:** GPU (OpenGL ES / Vulkan), low-end cihazlarda CPU fallback
- **Hedef FPS:** 30fps kamera girişi, inference her frame'de
- **Koordinat sistemi:** Normalize [0,1] → ekran piksel koordinatlarına dönüştürülür

### Tanınan Hareketler

| Hareket | Algılama Yöntemi | Kullanım |
|---------|-----------------|----------|
| Sağa/Sola kayma | Omuz merkezi x-eksenindeki sapma | Şerit değiştirme |
| Yukarı zıplama | Kalça landmark'ının ani yukarı hareketi | Zıplama |
| Aşağı eğilme | Omuz-kalça normalize mesafesinin azalması | Eğilme |
| El açma/kapama | Parmak uçları ile avuç içi mesafesi | Balon patlatma |
| El sallama | Bilek landmark'ının hızlı ileri-geri hareketi | Menü etkileşimi |

### Kabul Kriterleri
- [ ] CameraX açıldıktan 2 saniye içinde pose detection başlar
- [ ] En az 2 metre mesafeden tam vücut algılanır
- [ ] Düşük ışıkta çalışır (uyarı mesajıyla)
- [ ] Hareket algılama gecikmesi < 100ms
- [ ] Yanlış pozitif hareket < %5
- [ ] Uygulama arka plana geçince kamera ve MediaPipe durur (lifecycle-aware)

---

## F2: Balon Patlatma Oyunu

### Açıklama
Ekranda rastgele pozisyonlarda beliren renkli balonları el hareketleriyle patlatma oyunu. Compose Canvas üzerinde render edilir, kamera görüntüsü arka planda görünür.

### Oyun Mekanikleri

```
1. Ekranın alt kısmından balonlar yükselir
2. MovementInterpreter'dan gelen el pozisyonu ekrana yansıtılır
3. El pozisyonu balon üzerinde → balon patlar (PopParticle efekti)
4. Her patlayan balon = +puan (balon tipine göre)
5. Kaçan balon = -1 can (3 can başlangıç)
6. Zorluk: süre ilerledikçe hız ve sayı artar (AdaptiveDifficultyController)
```

### Balon Tipleri

| Tip | Puan | Görsel | Özellik |
|-----|------|--------|---------|
| Normal | 10 | Tek renk, standart | — |
| Altın | 50 | Parlak altın, küçük | Hızlı hareket eder |
| Gökkuşağı | 30 | Renk değişen, büyük | Patladığında 3'e bölünür |
| Bomba | -20 | Siyah, kırmızı yanıp sönen | Patlatılmamalı |

### Kabul Kriterleri
- [ ] Balonlar smooth animasyonla yükselir (60fps Canvas)
- [ ] El-balon çarpışma doğru çalışır
- [ ] PopParticle efekti ve ses var
- [ ] Oyun sonu ekranı skor ile gösterilir, Room DB'ye kaydedilir
- [ ] 3 zorluk seviyesi çalışır

---

## F3: Altın Toplama / Koşu Oyunu

### Açıklama
Endless runner. Karakter otomatik koşar, çocuk vücuduyla sola/sağa/yukarı/aşağı hareket ederek altınları toplar ve engellerden kaçar.

### Kontroller
| Hareket | Oyun Aksiyonu |
|---------|---------------|
| Vücudu sola eğ | Sol şeride geç |
| Vücudu sağa eğ | Sağ şeride geç |
| Zıpla | Engelin üstünden atla |
| Eğil | Alçak engelin altından geç |

### Skor Sistemi
- Her altın: +10 puan
- Her 100 metre: +50 puan
- Combo: 5 üst üste altın = 2x çarpan
- Engele çarpma: Hız yavaşlar, 3 çarpışmada oyun biter

### Kabul Kriterleri
- [ ] Şeritler arası smooth geçiş (200ms spring animasyonu)
- [ ] Zıplama ve eğilme animasyonları doğal görünür
- [ ] Altın toplama ses efekti çalışır
- [ ] Hız kademeli olarak artar (her 100m +5%)
- [ ] En iyi skor kaydedilir

---

## F4: Şut Çekme Oyunu (Nesne Tetikli)

### Açıklama
Kamera **top** nesnesi tanıdığında otomatik tetiklenen oyun. Çocuk onayladıktan sonra parmakla ekranda şut çekerek kaleye gol atmaya çalışır.

### Tetikleme Akışı
```
1. ObjectDetector "sports ball" algılar (confidence > 0.7)
2. CooldownManager: 30 saniye içinde daha önce tetiklenmediyse devam
3. TTS: "Bir top gördüm! Şut çekme oyunu oynayalım mı?"
4. Ekranda büyük "Hadi Oynayalım!" / "Hayır" butonları
5. Onay → SoccerShotGameScreen açılır
```

### Oyun Mekanikleri
```
Parmak ile sürükle → bırak → top fırlar
Kale sağ-orta ekranda sabit (Seviye 1-3)
Kaleci Seviye 4+'ten itibaren sola-sağa hareket eder
Gol: Lottie efekti + "GOOOL!" TTS
Miss: Komik ses + "Bir daha dene!"
5 şut sonunda oyun biter, skor gösterilir
```

### Kabul Kriterleri
- [ ] Top tanındığında sesli soru sorulur
- [ ] Parmak sürükleme gesture doğru yön hesaplar
- [ ] Top parabolik yol çizer Canvas'ta
- [ ] Gol efekti çalışır
- [ ] Skor Room DB'ye kaydedilir

---

## F5: Engelden Kaçma Oyunu

### Açıklama
Ekranın sağından gelen engellerden çocuğun tam vücudunu kullanarak kaçtığı oyun. Çocuğun silueti Pose landmark'larından Canvas'ta çizilir.

### Engel Yönleri ve Kaçınma
- Üstten gelen → eğil
- Alttan gelen → zıpla
- Sağdan gelen → sola kaç
- Soldan gelen → sağa kaç

### Kabul Kriterleri
- [ ] Siluet ekranda gerçek zamanlı güncellenir
- [ ] Engel çarpışma alanı adil ve tutarlı
- [ ] Her 30 saniyede zorluk artışı
- [ ] Seviye 1-3'te sesli uyarı çalışır

---

## F6: Keşif Modu — Nesne Tanıma

### Açıklama
Çocuk tableti odaya doğru tuttuğunda kameranın gördüğü nesneleri tanıyıp sesli olarak anlatan mod. On-device, internet gerekmez.

### Akış
```
1. Çocuk "Keşfet" butonuna basar
2. Kamera açılır (ön veya arka — çocuk seçer)
3. ObjectDetector gerçek zamanlı nesneleri tanır
4. Tanınan nesne etrafında animasyonlu renkli çerçeve
5. ObjectCooldownManager: 30s'de bir aynı nesne için işlem yapılır
6. Nesne oyun tetikleyici mi?
   → Evet: TTS ile "Top gördüm! Oynayalım mı?" + butonlar
   → Hayır: TTS ile "Bu bir yastık!" + aktivite önerisi
7. "Hadi Yapalım" → adım adım rehber
   "Başka Bak" → kamera devam eder
```

### TTS Konfigürasyonu
- **Dil:** tr-TR (Android TextToSpeech)
- **Hız:** 0.85 (çocuklar için yavaşlatılmış)
- **Ton:** Neşeli, teşvik edici (pitch 1.1)
- **Ebeveyn ayarından değiştirilebilir**

### Kabul Kriterleri
- [ ] Arka ve ön kamera ile çalışır
- [ ] Bounding box çizilir (Compose overlay)
- [ ] TTS Türkçe ve anlaşılır konuşur
- [ ] Aynı nesne 30 saniyede bir tekrar anlatılır
- [ ] Top ve balon görüldüğünde oyun tetiklenir

---

## F7: Aktivite Öneri ve Rehber Sistemi

### Açıklama
Tanınan nesnelere göre çocuğa yaratıcı, fiziksel aktiviteler öneren ve adım adım sesli rehberlik eden sistem.

### Rehber Sistemi Davranışı
- Her adım TTS ile okunur (SpeechMode.CALM, yavaş ve net)
- Adımlar arası süre: `step.durationSeconds` kadar bekleme
- "Devam" butonu ile sonraki adıma geçilir
- İstediği zaman çıkabilir (geri butonu)
- Tamamlandığında: Lottie konfeti + TTS "Tebrikler, harika iş çıkardın!"

### Kabul Kriterleri
- [ ] En az 30 nesne için aktivite öneri var
- [ ] Adım adım rehber TTS ile sesli çalışır
- [ ] Çocuk istediği zaman çıkabilir
- [ ] Tamamlama kutlaması çalışır
- [ ] Tamamlanan aktivite Room DB'ye kaydedilir

---

## F8: Ebeveyn Paneli

### Açıklama
PIN korumalı, çocuğun aktivite geçmişini gösteren ve uygulama ayarlarını yöneten panel.

### Özellikler

**Aktivite Özeti (Room DB'den):**
- Bugün harcanan süre (oyun / keşif / toplam)
- Bu hafta günlük hareket grafiği (Compose Canvas bar chart)
- En çok oynanan oyunlar
- Keşfedilen nesne sayısı

**Ayarlar (DataStore):**
- Günlük süre limiti (30dk / 1sa / 2sa / sınırsız)
- Yaş grubu seçimi (4-5 / 6-7 / 8-10)
- TTS hızı ayarı (Slider)
- Ses efektleri açık/kapalı
- Müzik açık/kapalı

### Kabul Kriterleri
- [ ] 4 haneli PIN ile erişim (BCrypt hash, DataStore'da saklanır)
- [ ] PIN tuşları her girişte karışık sırada görünür
- [ ] Aktivite grafikleri Room'dan doğru veri çeker
- [ ] Süre limiti dolunca kilit ekranı gösterilir
- [ ] Yaş ayarı oyun zorluğunu etkiler
