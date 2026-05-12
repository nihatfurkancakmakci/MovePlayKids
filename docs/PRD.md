# Product Requirements Document (PRD)

## MovePlay Kids — Ürün Gereksinimleri

### Vizyon

Çocukların tablet/telefon kullanımını pasif tüketimden aktif, fiziksel katılımlı bir deneyime dönüştürmek. Ekran başında hareketsiz oturmak yerine, vücutlarını kullanarak oyun oynayan ve çevrelerindeki dünyayı keşfeden çocuklar yetiştirmek.

---

### Problem

- Çocuklar günde ortalama 3-5 saat hareketsiz şekilde ekran kullanıyor
- Ebeveynler ekran süresini kısıtlamakta zorlanıyor
- Mevcut "eğitici" uygulamalar hâlâ pasif tüketim modeli üzerine kurulu
- Çocukların fiziksel aktivite ve yaratıcı oyun ihtiyaçları karşılanmıyor

### Çözüm

Dört temel modülden oluşan bir Android uygulaması:

1. **Hareket Oyunları** — MediaPipe ile vücut/el takibi yaparak çocuğun fiziksel hareketleriyle kontrol ettiği oyunlar
2. **Keşif Modu** — Kamera ile odadaki nesneleri tanıyıp çocuğa sesli anlatan ve bu nesnelerle yaratıcı aktiviteler öneren sistem
3. **Nesne → Oyun Tetikleme** — Kamera top görürse şut oyunu, balon görürse patlatma oyunu otomatik başlar (çocuğun onayıyla)
4. **Ebeveyn Paneli** — Çocuğun aktivite özeti, hareket süresi, oynanan oyunlar

---

### Hedef Kullanıcılar

| Segment | Yaş | Özellikler |
|---------|-----|------------|
| Birincil | 4-7 yaş | Okuma bilmiyor/başlangıç, görsel-sesli yönlendirme gerekli |
| İkincil | 7-10 yaş | Temel okuma var, daha karmaşık oyun mekanikleri |
| Ebeveyn | — | Çocuğun aktivitelerini takip etmek istiyor |

---

### Temel Özellikler (MVP)

#### Modül 1: Hareket Oyunları

| Özellik | Açıklama | Öncelik |
|---------|----------|---------|
| Balon Patlatma | Ekranda beliren balonları el/kol hareketleriyle patlatma | P0 |
| Altın Toplama | Endless runner, vücut sola/sağa/yukarı/aşağı hareketiyle kontrol | P0 |
| Engelden Kaçma | Gelen engellerden eğilerek/zıplayarak kaçma | P0 |
| Şut Çekme | Top görüldüğünde tetiklenen; parmakla şut çekme oyunu | P0 |
| Skor Sistemi | Toplanan puanlar, en yüksek skor takibi (Room DB) | P1 |
| Adaptif Zorluk | Yaşa ve performansa göre otomatik ayarlanan zorluk | P1 |

#### Modül 2: Keşif Modu

| Özellik | Açıklama | Öncelik |
|---------|----------|---------|
| Nesne Tanıma | Ön/arka kamera ile odadaki nesneleri tanıma (MediaPipe, on-device) | P0 |
| Sesli Anlatım | Tanınan nesneyi çocuğa Türkçe sesli anlatma (Android TTS) | P0 |
| Nesne → Oyun Tetikleme | Top → şut oyunu, balon → patlatma oyunu (sesli onay ile) | P0 |
| Aktivite Önerisi | Nesneye uygun yaratıcı aktivite önerme (yastık → kale yapma) | P0 |
| Adım Adım Rehber | Çocuk kabul ederse aktiviteyi adım adım sesli anlatma | P0 |
| Nesne Koleksiyonu | Tanınan nesnelerin bir albümde toplanması | P1 |

#### Modül 3: Ebeveyn Paneli

| Özellik | Açıklama | Öncelik |
|---------|----------|---------|
| Aktivite Özeti | Günlük/haftalık hareket süresi, oynanan oyunlar | P1 |
| Süre Limiti | Ebeveynin günlük kullanım süresi belirlemesi | P1 |
| Yaş Ayarı | Çocuğun yaşına göre içerik filtreleme | P1 |

---

### Başarı Metrikleri

| Metrik | Hedef |
|--------|-------|
| Ortalama oturum süresi | > 15 dakika |
| Hareket oranı (aktif / toplam süre) | > %60 |
| Haftalık geri dönüş | > %40 |
| Ebeveyn memnuniyeti | > 4.2 / 5 |

---

### Kısıtlamalar

1. **Gizlilik**: Kamera görüntüleri cihaz dışına çıkmaz. Tüm ML işlemi on-device.
2. **Yaş uygunluğu**: Reklam yok, uygulama içi satın alma yok (MVP'de).
3. **Bağlantı**: Çekirdek özellikler internet olmadan çalışmalı.
4. **Platform**: Android — Min SDK 26 (Android 8.0), Target SDK 35.
5. **Performans**: Minimum 30fps, hedef 60fps. MediaPipe inference < 100ms.
6. **Dil**: MVP'de sadece Türkçe, ileride çoklu dil desteği.

---

### Fazlar

| Faz | Süre | Kapsam |
|-----|------|--------|
| Faz 1 (MVP) | 8 hafta | Balon patlatma + Altın toplama + Keşif modu + Nesne tetikleyici + TTS |
| Faz 2 | 4 hafta | Şut çekme oyunu + Engelden kaçma + Aktivite rehberi + Ebeveyn paneli |
| Faz 3 | 4 hafta | Nesne koleksiyonu + Zorluk seviyeleri + Supabase sync + Çoklu dil |
