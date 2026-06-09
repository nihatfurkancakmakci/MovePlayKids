from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.shared import Inches, Pt, RGBColor
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER, TA_JUSTIFY, TA_LEFT
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import cm
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import (
    PageBreak,
    Paragraph,
    SimpleDocTemplate,
    Spacer,
    Table,
    TableStyle,
)


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "outputs"
OUT.mkdir(exist_ok=True)

PDF_PATH = OUT / "MovePlay_Kids_Vize_Raporu_Doldurulmus.pdf"
DOCX_PATH = OUT / "MovePlay_Kids_Vize_Raporu_Doldurulmus.docx"


TIMES = r"C:\Windows\Fonts\times.ttf"
TIMES_BOLD = r"C:\Windows\Fonts\timesbd.ttf"
pdfmetrics.registerFont(TTFont("TimesNewRoman", TIMES))
pdfmetrics.registerFont(TTFont("TimesNewRoman-Bold", TIMES_BOLD))


sections = [
    (
        "PROJENİN ADI",
        [
            "MovePlay Kids - Hareket Tabanlı ve Kamera Destekli Çocuk Keşif/Oyun Uygulaması",
        ],
    ),
    (
        "PROJENİN AMACI, KAPSAM VE HEDEFLERİ",
        [
            "MovePlay Kids projesinin amacı, çocukların tablet veya telefon ekranını yalnızca pasif biçimde izlemesi yerine; hareket ederek oyun oynamasını, çevresindeki nesneleri kamera aracılığıyla keşfetmesini ve güvenli, eğlenceli bir öğrenme deneyimi yaşamasını sağlamaktır. Proje, 4-10 yaş aralığındaki çocuklara yönelik Android tabanlı interaktif bir mobil uygulamadır.",
            "Uygulamada çocuklar el, kol ve vücut hareketleriyle oyunları kontrol edebilir; kamera ile çevresindeki nesneleri tanıtabilir; tanınan nesneler hakkında Türkçe açıklamalar, güvenlik uyarıları ve aktivite önerileri alabilir. Böylece ekran süresi, fiziksel hareket ve merak odaklı keşif ile desteklenen bir deneyime dönüşür.",
            "Projenin hedefleri; hareket tabanlı oyunlarla fiziksel aktiviteyi teşvik etmek, kamera ve yapay zeka destekli keşif modu ile çocuğun günlük nesneleri öğrenmesini sağlamak, ebeveynlere skor/oyun süresi gibi temel takip imkanları sunmak, kamera görüntülerini cihaz üzerinde işleyerek gizlilik ve çocuk güvenliğini korumak ve temel işlevleri internet bağlantısı olmadan çalışabilecek şekilde tasarlamaktır.",
        ],
    ),
    (
        "PROJEDE KULLANILACAK YÖNTEM VE METOTLAR",
        [
            "Proje Kotlin diliyle Android mobil uygulama olarak geliştirilmiştir. Arayüz tarafında Jetpack Compose kullanılmıştır. Compose, çocuklara uygun büyük butonlar, animasyonlu ekranlar, oyun kartları ve dinamik arayüzlerin hızlı ve modern şekilde geliştirilmesini sağlamaktadır [1].",
            "Kamera işlemleri için CameraX tercih edilmiştir. CameraX, Android cihazlarda kamera yaşam döngüsünü güvenli biçimde yönetmekte ve kameradan alınan görüntü karelerini analiz katmanına aktarmaktadır [2]. Hareket takibi için MediaPipe Tasks Vision altyapısı kullanılmıştır. El hareketleri için hand_landmarker.task, vücut hareketleri için pose_landmarker_lite.task modeli kullanılmaktadır [4], [5].",
            "Nesne tanıma tarafında cihaz üzerinde çalışan yapay zeka modelleri kullanılmıştır. Keşif modunda aktif olarak efficientnet_lite2_cls.tflite modeli ile MediaPipe ImageClassifier akışı kullanılmaktadır. Alternatif model olarak efficientdet_lite0.task ve deneme dosyası olarak efficientdet_lite2.tflite proje dosyalarında bulunmaktadır. Nesne tanıma sonuçları uygulamadaki Türkçe nesne kataloğu ile eşleştirilerek çocuk dostu açıklamalara dönüştürülmektedir.",
            "Veri saklama tarafında Room veritabanı ve DataStore kullanılmıştır. Room; oyun oturumları, skorlar ve aktivite kayıtları için, DataStore ise uygulama tercihleri için kullanılmaktadır [8], [9]. Bağımlılık yönetimi için Hilt, asenkron işlemler için Kotlin Coroutines, sesli anlatım için Android TextToSpeech API, oyun sesleri için SoundPool/MediaPlayer yapısı kullanılmaktadır [7], [10].",
            "Projede kullanılan temel teknolojiler: Kotlin 2.1.0, Android SDK 35, Jetpack Compose, CameraX 1.4.1, MediaPipe Tasks Vision 0.10.18, TensorFlow Lite GPU 2.16.1, Room 2.6.1, DataStore 1.1.1, Hilt 2.52, ML Kit object-detection 17.0.2 ve image-labeling 17.0.9.",
        ],
    ),
    (
        "PROJENİN ÜST SEVİYE GÖRÜNÜMÜ",
        [
            "Şekil 1'de MovePlay Kids uygulamasının kavramsal mimari görünümü verilmiştir. Uygulama; kullanıcı arayüzü, hareket oyunları, keşif modu, veri katmanı ve sesli geri bildirim bileşenlerinden oluşmaktadır.",
            "Şekil 1. MovePlay Kids üst seviye mimari şeması",
            "KULLANICI\n   |\n   v\nANA EKRAN (Jetpack Compose)\n   |--------------------|---------------------|-------------------|\n   v                    v                     v                   v\nHAREKET OYUNLARI    KEŞİF MODU           SKOR EKRANI        EBEVEYN PANELİ\n   |                    |                     |                   |\nCompose Canvas       CameraX               Room DB             DataStore\n   |                    |                     |                   |\nMediaPipe Hand/Pose  TFLite/MediaPipe       Skor/Oturum         Ayarlar\n   |                    |\nHareket Yorumlama    Türkçe Nesne Kataloğu\n   |                    |\nOyun Mantığı         Açıklama + Aktivite Önerisi\n   |                    |\n   ----------- Android TextToSpeech / Sesli Geri Bildirim -----------",
            "Bu mimaride kullanıcı arayüzü Jetpack Compose ile oluşturulmuştur. Kamera görüntüleri CameraX ile alınır. Hareket oyunlarında MediaPipe el ve poz modelleri kullanılarak çocuğun hareketleri algılanır. Keşif modunda nesne tanıma modeli çalışır ve çıkan sonuçlar Türkçe nesne kataloğu ile eşleştirilir. Oyun ve aktivite verileri Room veritabanında tutulur. Ebeveyn paneli ve skor ekranı bu verileri kullanıcıya gösterir.",
        ],
    ),
    (
        "BULGULAR",
        [
            "Proje kapsamında Android tabanlı MovePlay Kids uygulamasının temel mimarisi oluşturulmuştur. Uygulama Kotlin dili ve Jetpack Compose arayüz teknolojisi ile geliştirilmiştir. Projede MVVM mimarisi kullanılmış, ekran durumları ViewModel ve StateFlow yapılarıyla yönetilmiştir.",
            "Ana ekran tasarlanmış ve çocuklara uygun hale getirilmiştir. Ana ekranda renkli, büyük ve kolay tıklanabilir butonlar kullanılmıştır. Oyunlar, Keşfet, Skorlar ve Ebeveyn bölümleri ana ekranda yer almaktadır. Ayrıca ana ekrana çocukların ilgisini çekmek için hareketli bir tavşan karakteri eklenmiştir. Bu karakter ekranda dolaşmakta, zıplamakta, bacak hareketi yapmakta, durup etrafa bakmakta ve arkasında yıldız izi bırakmaktadır.",
            "Oyun seçim ekranı geliştirilmiştir. Bu ekranda çocuklar farklı oyunları seçebilmektedir. Oyun kartları renkli, animasyonlu ve büyük tasarlanmıştır. Kartlardaki yazıların taşmaması için boyut düzenlemeleri yapılmış, simgeler daha sevimli hale getirilmiştir. Oyun seçim ekranında Balon Patlatma, Altın Koşusu, Engelden Kaçma ve Şut Çekme oyunları yer almaktadır.",
            "Balon Patlatma oyunu geliştirilmiştir. Bu oyunda çocuk ekrandaki balonları el hareketleriyle patlatmaya çalışmaktadır. Oyunda skor, can ve balon tipleri bulunmaktadır. Farklı balon türleri puan sistemini çeşitlendirmektedir. Yanlış hedeflere basıldığında can sisteminin çalışması için düzenlemeler yapılmıştır.",
            "Runner ve Dodge türünde hareket tabanlı oyun ekranları oluşturulmuştur. Bu oyunlarda çocuğun zıplama, eğilme ve yön değiştirme hareketleriyle oyunu kontrol etmesi hedeflenmiştir. Bu amaçla MediaPipe PoseLandmarker kullanılarak vücut hareketleri algılanmaktadır. Şut Çekme oyunu için de temel ekran ve oyun akışı oluşturulmuştur.",
            "Keşif modu geliştirilmiştir. Bu modda kamera açılır ve çocuk çevresindeki nesneleri kameraya gösterebilir. Kamera akışı CameraX ile alınmaktadır. Nesne tanıma tarafında cihaz üzerinde çalışan yapay zeka modeli kullanılmaktadır. Tanınan nesne, uygulamadaki Türkçe nesne kataloğu ile eşleştirilir. Eşleşme sonucunda çocuğa nesnenin adı, kısa açıklaması ve aktivite önerisi sunulur.",
            "Nesne kataloğu genişletilmiştir. Projede yaklaşık 200 günlük yaşam nesnesi için Türkçe veri oluşturulmuştur. Bu nesneler arasında kitap, kalem, kapı, masa, sandalye, priz, laptop, telefon, cüzdan, çöp kovası, oyuncak, kıyafet, mutfak eşyaları ve temizlik eşyaları gibi çocukların evde veya okulda karşılaşabileceği nesneler bulunmaktadır. Her nesne için Türkçe ad, açıklama, ne işe yaradığı, eğlenceli bilgi ve aktivite önerisi hazırlanmıştır.",
            "Nesne tanıma tarafında model eşleştirme ve etiket dönüştürme çalışmaları yapılmıştır. İngilizce model çıktılarının Türkçe karşılıklara dönüştürülmesi için alias/eşleştirme yapısı geliştirilmiştir. Böylece modelin döndürdüğü etiketler çocuk dostu Türkçe ifadelere çevrilmektedir.",
            "Sesli anlatım sistemi geliştirilmiştir. Android TextToSpeech API kullanılarak çocuğa Türkçe sesli geri bildirim verilmektedir. TTS tarafında Türkçe ses seçimi iyileştirilmiş, cihazdaki en uygun Türkçe ses seçilmeye çalışılmıştır. Pitch ve konuşma hızı ayarları çocuklara daha yumuşak ve arkadaşça gelecek şekilde düzenlenmiştir.",
            "Skor ekranı eklenmiştir. Daha önce ana ekrandaki Skorlar butonu işlevsiz durumdayken, artık skor ekranına yönlendirme yapılmaktadır. Bu ekranda haftalık oyun süresi, oturum sayısı, en yüksek skor ve aktivite sayısı gibi bilgiler gösterilmektedir.",
            "Ebeveyn paneli geliştirilmiştir. Ebeveyn paneline PIN girişi eklenmiş, haftalık oyun süresi, oturum sayısı, en yüksek skor ve aktivite bilgileri gösterilmiştir. Ayrıca ses efektleri, sesli anlatım ve zorlu mod gibi ayar seçenekleri eklenmiştir. Panelde kamera verisinin cihaz üzerinde işlendiğine dair gizlilik notu da bulunmaktadır.",
            "Arayüz genelinde görsel iyileştirmeler yapılmıştır. Butonlar daha renkli, gölgeli, animasyonlu ve çocuk dostu hale getirilmiştir. Menü kartlarında basma animasyonları, hafif büyüyüp küçülme efektleri ve renkli arka planlar kullanılmıştır. Ana ekran, oyun seçimi ve skor ekranı daha canlı bir görsel dile kavuşturulmuştur.",
            "Proje için logo tasarlanmıştır. MovePlay Kids için oyun, hareket ve keşif kavramlarını yansıtan SVG formatında logo ve ikon hazırlanmıştır. Logo ayrıca komisyon sunumu için hazırlanan HTML sunum dosyasına eklenmiştir.",
            "Komisyon sunumu için HTML tabanlı web sunumu hazırlanmıştır. Sunum klasik slayt yapısından çıkarılarak tek sayfa, bölümlendirilmiş ve modern web sitesi görünümüne dönüştürülmüştür. Sunumda projenin amacı, problem, çözüm, iş akışı, teknik mimari, kullanılan teknolojiler, model envanteri, nesne tanıma yapısı, güvenlik yaklaşımı ve yol haritası anlatılmıştır. Sunumdaki telefon mockup alanına taranan nesne örneği olarak gerçekçi kitap görseli eklenmiştir.",
            "Model ve teknoloji envanteri sunuma eklenmiştir. Kullanılan Android SDK, Kotlin, Compose, CameraX, MediaPipe, TFLite, ML Kit, Room, DataStore, Hilt ve Coroutines sürümleri belirtilmiştir. Ayrıca aktif kullanılan model ve yedek/deneme modelleri açıklanmıştır.",
            "Proje genelinde kamera verisinin cihaz üzerinde işlenmesine dikkat edilmiştir. Bu yaklaşım çocuk güvenliği ve gizlilik açısından önemlidir. Kamera görüntülerinin sunucuya gönderilmemesi, projenin güvenlik yaklaşımının temel noktalarından biridir.",
        ],
    ),
    (
        "FİNAL DÖNEMİNE KADAR TAMAMLANMASI PLANLANAN İŞLER",
        [
            "- Nesne tanıma doğruluğunun artırılması",
            "- 200 nesneye özel veri seti oluşturulması",
            "- Özel TFLite model eğitimi",
            "- Keşif modunda daha kararlı sonuç filtreleme",
            "- Keşif albümü eklenmesi",
            "- Rozet ve başarı sistemi eklenmesi",
            "- Günlük hareket hedefi eklenmesi",
            "- Ebeveyn panelinin geliştirilmesi",
            "- Skor geçmişinin oyun bazlı gösterilmesi",
            "- Oyun içi animasyonların artırılması",
            "- Tavşan maskotunun daha fazla tepki vermesi",
            "- Demo modunun eklenmesi",
            "- Uygulama içi hata ve çökme testlerinin tamamlanması",
            "- Farklı Android cihazlarda test yapılması",
            "- Final sunumunun güncellenmesi",
        ],
    ),
    (
        "PROJEDE GELİNEN AŞAMA VE SONRAKİ RAPOR DÖNEMİNE KADAR PLANLANAN FAALİYETLER",
        [
            "Bu raporun verildiği tarih itibarıyla MovePlay Kids projesinin temel Android uygulama yapısı oluşturulmuştur. Ana ekran, oyun seçim ekranı, skor ekranı, ebeveyn paneli, keşif modu ve temel hareket oyunları geliştirilmiştir. Kamera tabanlı keşif sistemi, MediaPipe/TFLite tabanlı model yapısı, Türkçe nesne kataloğu, sesli anlatım sistemi ve temel veri saklama yapısı projeye eklenmiştir.",
            "Arayüz tarafında çocuklara uygun renkli ve animasyonlu tasarım çalışmaları yapılmıştır. Ana ekrana hareketli tavşan maskot eklenmiş, buton ve kart yapıları daha eğlenceli hale getirilmiştir. Komisyon sunumu için HTML tabanlı web sunumu hazırlanmış ve proje teknik detayları bu sunuma eklenmiştir.",
            "Bir sonraki rapor dönemine kadar nesne tanıma doğruluğunun artırılması, özel veri seti hazırlığı, özel TFLite model altyapısı, keşif albümü, rozet sistemi, demo modu ve ebeveyn paneli geliştirmeleri üzerinde çalışılması planlanmaktadır. Ayrıca uygulamanın farklı cihazlarda test edilerek performans, stabilite ve kullanıcı deneyimi açısından iyileştirilmesi hedeflenmektedir.",
        ],
    ),
    (
        "KAYNAKLAR",
        [
            "1. Android Developers. Jetpack Compose Documentation. https://developer.android.com/develop/ui/compose/documentation",
            "2. Android Developers. CameraX Overview. https://developer.android.com/media/camera/camerax",
            "3. Android Developers. CameraX Release Notes. https://developer.android.com/jetpack/androidx/releases/camera",
            "4. Google AI for Developers. MediaPipe Pose Landmarker for Android. https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker/android",
            "5. Google AI for Developers. MediaPipe Hand Landmarker. https://ai.google.dev/edge/mediapipe/solutions/vision/hand_landmarker",
            "6. Google AI for Developers. MediaPipe Object Detector. https://ai.google.dev/edge/mediapipe/solutions/vision/object_detector",
            "7. Android Developers. TextToSpeech. https://developer.android.com/reference/android/speech/tts/TextToSpeech",
            "8. Android Developers. Room Persistence Library. https://developer.android.com/training/data-storage/room",
            "9. Android Developers. DataStore. https://developer.android.com/topic/libraries/architecture/datastore",
            "10. Android Developers. Dependency Injection with Hilt. https://developer.android.com/training/dependency-injection/hilt-android",
        ],
    ),
]


def header(canvas, doc):
    canvas.saveState()
    w, h = A4
    canvas.setFont("TimesNewRoman-Bold", 9)
    canvas.drawString(1.5 * cm, h - 1.0 * cm, "ISUBÜ TEKNOLOJİ FAKÜLTESİ")
    canvas.drawString(1.5 * cm, h - 1.45 * cm, "BİLGİSAYAR MÜHENDİSLİĞİ BÖLÜMÜ")
    canvas.drawString(1.5 * cm, h - 1.9 * cm, "BİLGİSAYAR MÜHENDİSLİĞİNDE PROJE UYGULAMALARI DERSİ VİZE RAPORU")
    canvas.setFont("TimesNewRoman", 8)
    canvas.drawRightString(w - 1.5 * cm, h - 1.0 * cm, "Doküman No: XXX-YYY-0001")
    canvas.drawRightString(w - 1.5 * cm, h - 1.45 * cm, "Yürürlük Tarihi: gg.aa.yyyy")
    canvas.drawRightString(w - 1.5 * cm, h - 1.9 * cm, f"Sayfa No: {doc.page}")
    canvas.line(1.5 * cm, h - 2.25 * cm, w - 1.5 * cm, h - 2.25 * cm)
    canvas.restoreState()


styles = getSampleStyleSheet()
styles.add(ParagraphStyle(
    name="ReportTitle",
    fontName="TimesNewRoman-Bold",
    fontSize=14,
    leading=17,
    alignment=TA_CENTER,
    spaceAfter=12,
))
styles.add(ParagraphStyle(
    name="SectionTitle",
    fontName="TimesNewRoman-Bold",
    fontSize=10.5,
    leading=13,
    alignment=TA_LEFT,
    spaceBefore=10,
    spaceAfter=8,
))
styles.add(ParagraphStyle(
    name="BodyTR",
    fontName="TimesNewRoman",
    fontSize=10,
    leading=13,
    alignment=TA_JUSTIFY,
    spaceAfter=6,
))
styles.add(ParagraphStyle(
    name="DiagramBlock",
    fontName="Courier",
    fontSize=8,
    leading=10,
    alignment=TA_LEFT,
    backColor=colors.HexColor("#F4F4F4"),
    borderPadding=6,
    spaceAfter=8,
))


def build_pdf():
    doc = SimpleDocTemplate(
        str(PDF_PATH),
        pagesize=A4,
        leftMargin=1.7 * cm,
        rightMargin=1.7 * cm,
        topMargin=2.8 * cm,
        bottomMargin=1.6 * cm,
    )
    story = []
    story.append(Paragraph("BİLGİSAYAR MÜHENDİSLİĞİNDE PROJE UYGULAMALARI DERSİ VİZE RAPORU", styles["ReportTitle"]))
    story.append(Spacer(1, 0.3 * cm))
    meta = [
        ["DANIŞMAN ÖĞRETİM ÜYESİ", "........................................................"],
        ["PROJENİN ADI", "MovePlay Kids"],
        ["ÖĞRENCİ NUMARASI", "........................................................"],
        ["ADI / SOYADI", "........................................................"],
        ["CEP TELEFON NO", "........................................................"],
        ["E-POSTA ADRESİ", "........................................................"],
        ["PROJE ARKADAŞI", "Yok / ................................................"],
    ]
    table = Table(meta, colWidths=[5.2 * cm, 10.2 * cm])
    table.setStyle(TableStyle([
        ("FONT", (0, 0), (-1, -1), "TimesNewRoman", 10),
        ("FONT", (0, 0), (0, -1), "TimesNewRoman-Bold", 10),
        ("GRID", (0, 0), (-1, -1), 0.4, colors.grey),
        ("BACKGROUND", (0, 0), (0, -1), colors.HexColor("#EFEFEF")),
        ("VALIGN", (0, 0), (-1, -1), "MIDDLE"),
        ("LEFTPADDING", (0, 0), (-1, -1), 6),
        ("RIGHTPADDING", (0, 0), (-1, -1), 6),
        ("TOPPADDING", (0, 0), (-1, -1), 6),
        ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
    ]))
    story.append(table)
    story.append(PageBreak())

    for title, paragraphs in sections:
        story.append(Paragraph(title, styles["SectionTitle"]))
        for p in paragraphs:
            if "\n" in p:
                story.append(Paragraph(p.replace("\n", "<br/>"), styles["DiagramBlock"]))
            else:
                story.append(Paragraph(p, styles["BodyTR"]))
        story.append(Spacer(1, 0.15 * cm))

    doc.build(story, onFirstPage=header, onLaterPages=header)


def build_docx():
    document = Document()
    section = document.sections[0]
    section.top_margin = Inches(0.8)
    section.bottom_margin = Inches(0.7)
    section.left_margin = Inches(0.7)
    section.right_margin = Inches(0.7)

    styles_doc = document.styles
    styles_doc["Normal"].font.name = "Times New Roman"
    styles_doc["Normal"].font.size = Pt(10)
    styles_doc["Heading 1"].font.name = "Times New Roman"
    styles_doc["Heading 1"].font.size = Pt(11)
    styles_doc["Heading 1"].font.bold = True
    styles_doc["Heading 1"].font.color.rgb = RGBColor(0, 0, 0)

    h = document.add_paragraph()
    h.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = h.add_run("ISUBÜ TEKNOLOJİ FAKÜLTESİ\nBİLGİSAYAR MÜHENDİSLİĞİ BÖLÜMÜ\nBİLGİSAYAR MÜHENDİSLİĞİNDE PROJE UYGULAMALARI DERSİ VİZE RAPORU")
    run.bold = True
    run.font.name = "Times New Roman"
    run.font.size = Pt(11)

    table = document.add_table(rows=7, cols=2)
    table.style = "Table Grid"
    for i, row in enumerate([
        ("DANIŞMAN ÖĞRETİM ÜYESİ", "........................................................"),
        ("PROJENİN ADI", "MovePlay Kids"),
        ("ÖĞRENCİ NUMARASI", "........................................................"),
        ("ADI / SOYADI", "........................................................"),
        ("CEP TELEFON NO", "........................................................"),
        ("E-POSTA ADRESİ", "........................................................"),
        ("PROJE ARKADAŞI", "Yok / ................................................"),
    ]):
        table.cell(i, 0).text = row[0]
        table.cell(i, 1).text = row[1]

    document.add_page_break()

    for title, paragraphs in sections:
        document.add_heading(title, level=1)
        for p in paragraphs:
            para = document.add_paragraph()
            para.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
            run = para.add_run(p)
            run.font.name = "Times New Roman"
            run.font.size = Pt(10)

    document.save(DOCX_PATH)


if __name__ == "__main__":
    build_pdf()
    build_docx()
    print(PDF_PATH)
    print(DOCX_PATH)
