package com.moveplaykids.ui.screens.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moveplaykids.data.repository.ActivityLogRepository
import com.moveplaykids.domain.model.Activity
import com.moveplaykids.domain.model.ActivityStep
import com.moveplaykids.domain.model.Difficulty
import com.moveplaykids.domain.model.GameTrigger
import com.moveplaykids.domain.model.ObjectEntry
import com.moveplaykids.domain.model.PhysicalLevel
import com.moveplaykids.ml.MLManager
import com.moveplaykids.ml.objectdetection.MLKitObjectDetector.MLKitDetection
import com.moveplaykids.service.tts.SpeechMode
import com.moveplaykids.service.tts.TTSManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

// ── UI State ─────────────────────────────────────────────────────────────────
data class ExploreUiState(
    val detectedObjects: List<DetectedObjectUi> = emptyList(),
    val currentObjectEntry: ObjectEntry? = null,
    val suggestedActivity: Activity? = null,
    val pendingGameTrigger: GameTrigger? = null,
    val currentActivityStep: Int = 0,
    val phase: ExplorePhase = ExplorePhase.SCANNING,
    val liveLabel: String = "",          // ML Kit ham label — UI'da gosterilir
)

data class DetectedObjectUi(
    val label: String,
    val confidence: Float,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

enum class ExplorePhase { SCANNING, ANNOUNCING, SUGGESTING, ACTIVITY_GUIDE }

// ── ViewModel ─────────────────────────────────────────────────────────────────
@HiltViewModel
class ExploreViewModel @Inject constructor(
    private val mlManager: MLManager,
    private val ttsManager: TTSManager,
    private val objectRepository: ObjectRepository,
    private val activityLogRepository: ActivityLogRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ExploreUiState())
    val state: StateFlow<ExploreUiState> = _state.asStateFlow()

    private val cooldown = ObjectCooldownManager()
    private val recentActivities = mutableListOf<String>()

    // Stabilite takibi
    private var stableLabel: String = ""
    private var stableCount: Int = 0

    init {
        mlManager.mlKitDetections
            .onEach { detections -> handleDetections(detections) }
            .launchIn(viewModelScope)
    }

    fun startExplore() {
        mlManager.startObjectMode()
    }

    // —— ALGILAMA: liveLabel her frame, duyuru sadece stabilite saglandiktan sonra ——
    private fun handleDetections(detections: List<MLKitDetection>) {
        if (_state.value.phase != ExplorePhase.SCANNING) return
        if (detections.isEmpty()) return

        // Canli etiketleri her zaman Turkce goster
        val topRaw = detections.first().label
        val topTranslated = translateLabel(topRaw)
        
        val labelSummary = detections.take(3).joinToString("  |  ") {
            "${translateLabel(it.label)} %d%%".format((it.confidence * 100).toInt())
        }
        _state.update { it.copy(liveLabel = labelSummary) }

        // Türkçe çeviri üzerinden stabilite takibi (Flicker önleyici)
        // Çünkü İngilizce etiket wallet -> purse -> wallet diye titreşebilir, ama ikisi de "cüzdan"dır.
        if (topTranslated == stableLabel) {
            stableCount++
        } else {
            stableLabel = topTranslated
            stableCount = 1
        }

        // Stabilite: 5 kez aynı Türkçe etiketi gördüyse duyur (3'üzeri)
        if (stableCount < 5) return

        // Güven aralığı kontrolü: Üst 2 sonuç arasındaki fark %15'ten azsa, hala emin değiliz
        if (detections.size >= 2) {
            val gap = detections[0].confidence - detections[1].confidence
            if (gap < 0.15f && stableCount < 8) return
        }

        // DB aramasini TUM etiketlere yap
        val (matchedEntry, matchedLabel) = detections
            .map { d -> Pair(objectRepository.findByLabelEn(d.label), d.label) }
            .firstOrNull { (e, _) -> e != null }
            ?: Pair(null, detections.first().label)

        val cooldownKey = matchedEntry?.id ?: matchedLabel
        if (!cooldown.shouldAnnounce(cooldownKey)) return
        cooldown.markSeen(cooldownKey)
        
        // Bir sonraki nesne için sıfırla
        stableCount = 0
        stableLabel = ""

        if (matchedEntry != null) {
            announceKnownObject(matchedEntry)
        } else {
            announceUnknownObject(matchedLabel)
        }
    }

    // ── BILINEN NESNE AKISI — 3 Adımlı Açıklama ──────────────────────────────
    private fun announceKnownObject(entry: ObjectEntry) {
        viewModelScope.launch {
            _state.update { it.copy(currentObjectEntry = entry, phase = ExplorePhase.ANNOUNCING) }

            // 1. Nesne adı
            ttsManager.speakAndAwait("Bak, bu bir ${entry.labelTr}!", SpeechMode.EXCITED)
            delay(300)

            // 2. Ne olduğu + ne işe yaradığı
            ttsManager.speakAndAwait(entry.descriptionTr, SpeechMode.NORMAL)
            entry.whatItDoesTr?.let { whatItDoes ->
                delay(400)
                ttsManager.speakAndAwait(whatItDoes, SpeechMode.NORMAL)
            }

            // 3. İlginç bilgi — HER ZAMAN söyle (eskiden %70 şanstı)
            entry.funFact?.let { fact ->
                delay(400)
                ttsManager.speakAndAwait("Biliyor musun? $fact", SpeechMode.CALM)
            }

            delay(500)

            // 4. Oyun teklifi
            entry.triggerGame?.let { trigger ->
                ttsManager.speakAndAwait(trigger.promptTr, SpeechMode.EXCITED)
                _state.update { it.copy(pendingGameTrigger = trigger, phase = ExplorePhase.SUGGESTING) }
                return@launch
            }

            // 5. Aktivite teklifi
            val activity = selectBestActivity(entry)
            ttsManager.speakAndAwait(
                "${entry.labelTr} ile \"${activity.title}\" yapmak ister misin?",
                SpeechMode.EXCITED,
            )
            _state.update { it.copy(suggestedActivity = activity, phase = ExplorePhase.SUGGESTING) }
        }
    }

    // ── BILINMEYEN NESNE — ML Kit etiketini Turkce'ye cevir ──────────────────
    private fun announceUnknownObject(labelEn: String) {
        viewModelScope.launch {
            _state.update { it.copy(phase = ExplorePhase.ANNOUNCING) }
            val labelTr = translateLabel(labelEn)

            ttsManager.speakAndAwait("Bir $labelTr görüyorum!", SpeechMode.EXCITED)
            delay(400)

            // ── YENİ: Her nesne için mutlaka bir bilgi ver
            val info = generateGenericInfo(labelTr)
            val funFact = generateGenericFunFact(labelTr)
            val genericActivity = buildGenericActivity(labelTr)
            
            // UI'da bilgi kartının anında görünmesi için sanal bir nesne yarat
            val fakeEntry = com.moveplaykids.domain.model.ObjectEntry(
                id = "generic_${labelEn.hashCode()}",
                labelEn = labelEn,
                labelTr = labelTr,
                descriptionTr = info,
                funFact = funFact,
                category = com.moveplaykids.domain.model.ObjectCategory.OTHER,
                activities = listOf(genericActivity)
            )
            _state.update { it.copy(phase = ExplorePhase.ANNOUNCING, currentObjectEntry = fakeEntry) }

            ttsManager.speakAndAwait(info, SpeechMode.NORMAL)
            delay(400)
            
            // Bilinmeyen nesne de olsa FunFact (ilginç bilgi) söyle
            ttsManager.speakAndAwait("Biliyor muydun? $funFact", SpeechMode.EXCITED)
            delay(400)

            // ── TEHLİKELİ EŞYA KONTROLÜ
            val l = labelTr.lowercase()
            if ("çakmak" in l || "kibrit" in l || "bıçak" in l || "makas" in l || "ilaç" in l) {
                ttsManager.speakAndAwait(
                    "Lütfen dikkatli ol! Bu nesneyle oynamak tehlikeli olabilir. Sadece büyüklerin yanında durmalı!", 
                    SpeechMode.CALM
                )
                stableCount = 0
                stableLabel = ""
                _state.update { it.copy(phase = ExplorePhase.SCANNING, currentObjectEntry = null, suggestedActivity = null) }
                return@launch
            }

            ttsManager.speakAndAwait(
                "$labelTr ile birlikte eğlenceli bir oyun uyduralım mı?",
                SpeechMode.EXCITED,
            )
            _state.update { it.copy(suggestedActivity = genericActivity, phase = ExplorePhase.SUGGESTING) }
        }
    }

    // Bilinmeyen nesneler (veritabanında olmayanlar) için otomatik genel bilgi üretici
    private fun generateGenericInfo(labelTr: String): String {
        val l = labelTr.lowercase()
        return when {
            "insan" in l ->
                "Merhaba! İnsanlar dünyadaki en akıllı canlılardır ve birbirleriyle iletişim kurmayı çok severler."
            "telefon" in l || "bilgisayar" in l || "ekran" in l || "kumanda" in l ->
                "$labelTr çok akıllı bir teknoloji ürünüdür! İşlerimizi kolaylaştırır."
            "kutu" in l || "kasa" in l ->
                "$labelTr eşyalarımızı saklamak ve düzenli tutmak için harikadır!"
            "şişe" in l || "bardak" in l || "termos" in l ->
                "$labelTr içeceklerimizi taşımamızı sağlar! Bol bol su içmeyi unutma!"
            "elma" in l || "muz" in l || "portakal" in l || "çilek" in l ->
                "$labelTr çok sağlıklı bir yiyecektir! Bize bolca vitamin ve enerji verir."
            "cüzdan" in l || "para" in l || "kart" in l || "çanta" in l ->
                "$labelTr değerli eşyalarımızı güvenle taşımamıza yardımcı olur!"
            "kalem" in l || "kitap" in l || "silgi" in l ->
                "$labelTr öğrenmek ve yaratıcı şeyler yapmak için en iyi arkadaşımızdır."
            "masa" in l || "sandalye" in l || "koltuk" in l || "yatak" in l ->
                "$labelTr evimizde dinlenmemizi ve rahat etmemizi sağlayan bir eşyadır."
            "kulaklık" in l || "hoparlör" in l ->
                "$labelTr ile en sevdiğimiz müzikleri dinleyebiliriz! Müzik ruhun gıdasıdır."
            "ayakkabı" in l || "şapka" in l || "tişört" in l || "kıyafet" in l ->
                "$labelTr giymek için tasarlandı. Bizi korur ve dışarıda rahat etmemizi sağlar."
            "oyuncak" in l || "top" in l || "araba" in l ->
                "$labelTr ile oynamak çok eğlencelidir! Birlikte harika vakit geçirebiliriz."
            "çakmak" in l || "kibrit" in l || "bıçak" in l || "makas" in l || "ilaç" in l ->
                "$labelTr dikkatli olmamız gereken bir nesnedir."
            else ->
                "$labelTr etrafımızda görebileceğimiz, kendine has çok ilginç bir nesnedir!"
        }
    }

    private fun generateGenericFunFact(labelTr: String): String {
        val l = labelTr.lowercase()
        return when {
            "insan" in l -> "İnsan beyni, dünyadaki en gelişmiş bilgisayardan bile daha karmaşıktır!"
            "telefon" in l || "bilgisayar" in l || "ekran" in l || "kumanda" in l -> "İlk bilgisayarlar koca bir oda büyüklüğündeydi ve çok ağırdı!"
            "kutu" in l || "kasa" in l -> "Karton kutular 200 yıldan daha uzun süredir kullanılmaktadır."
            "şişe" in l || "bardak" in l || "termos" in l -> "Eski zamanlarda insanlar suyu taşımak için hayvan derilerinden testiler yapardı!"
            "elma" in l || "muz" in l || "portakal" in l || "çilek" in l -> "Meyvelerin içindeki vitaminler bizi hastalıklara karşı koruyan minik kahramanlardır!"
            "cüzdan" in l || "para" in l || "kart" in l || "çanta" in l -> "İlk kağıt para Çin'de icat edilmiştir!"
            "kalem" in l || "kitap" in l || "silgi" in l -> "Tek bir kurşun kalemle yaklaşık 50 kilometre uzunluğunda bir çizgi çizebilirsin!"
            "masa" in l || "sandalye" in l || "koltuk" in l || "yatak" in l -> "Eski Mısırlılar mobilyalarını altından ve değerli taşlardan süsleyerek yapardı."
            "kulaklık" in l || "hoparlör" in l -> "Müzik dinlemek bitkilerin bile daha hızlı büyümesini sağlayabilir!"
            "ayakkabı" in l || "şapka" in l || "tişört" in l || "kıyafet" in l -> "Eski zamanlarda ayakkabılar sadece otlardan ve hayvan derilerinden yapılırdı."
            "oyuncak" in l || "top" in l || "araba" in l -> "Tekerlek binlerce yıl önce icat edilmiştir ve o zamandan beri dünyayı değiştirmiştir."
            "çakmak" in l || "kibrit" in l || "bıçak" in l || "makas" in l || "ilaç" in l -> "Sadece büyükler kullanmalıdır."
            else -> "Dünyada etrafımızdaki her eşyanın anlatacak çok ilginç bir tarihi vardır!"
        }
    }

    // ImageNet 1000 etiketlerini Türkçe'ye çevir — içeriyor mu kontrolü
    private fun translateLabel(en: String): String {
        val l = en.lowercase()
        return when {
            // Bilgisayar aksesuarları
            "notebook" in l && "computer" !in l -> "defter"
            "laptop" in l || "computer" in l -> "dizüstü bilgisayar"
            "mouse" in l -> "fare"
            "keyboard" in l -> "klavye"
            "headphone" in l || "earphone" in l -> "kulaklık"
            "monitor" in l || "screen" in l || "display" in l -> "ekran"
            "printer" in l || "copier" in l -> "yazıcı"
            "tablet" in l -> "tablet"
            "charger" in l -> "şarj aleti"
            "cable" in l || "power cord" in l -> "kablo"
            "battery" in l -> "pil"
            "outlet" in l || "socket" in l -> "priz"
            "controller" in l || "joystick" in l -> "oyun kolu"
            "modem" in l || "router" in l -> "modem"
            "flash drive" in l || "usb" in l -> "USB bellek"
            "calculator" in l -> "hesap makinesi"
            "night light" in l || "night lamp" in l -> "gece lambası"
            "alarm clock" in l -> "alarm saati"
            "fan" in l -> "vantilatör"
            "air conditioner" in l || "aircon" in l -> "klima"
            "hair dryer" in l || "blow dryer" in l -> "saç kurutma makinesi"
            "washing machine" in l || "washer" in l -> "çamaşır makinesi"
            "dishwasher" in l -> "bulaşık makinesi"
            "iron" in l -> "ütü"
            
            // Telefon & Elektronik
            "phone" in l || "cellular telephone" in l || "dial telephone" in l || "ipod" in l -> "cep telefonu"
            "remote control" in l -> "kumanda"
            "television" in l || "tv" in l -> "televizyon"
            "speaker" in l || "loudspeaker" in l -> "hoparlör"
            "camera" in l || "reflex camera" in l -> "kamera"
            "microphone" in l -> "mikrofon"
            
            // Cüzdan, Kart, Para
            "wallet" in l || "purse" in l || "pouch" in l -> "cüzdan"
            "money" in l || "cash" in l || "banknote" in l || "bill" in l || "coin" in l -> "para"
            "card" in l || "credit card" in l || "identity" in l -> "kart"
            
            // Tehlikeli & Kesici
            "lighter" in l || "igniter" in l || "match" in l -> "çakmak/kibrit"
            "knife" in l || "cleaver" in l || "dagger" in l || "sword" in l -> "bıçak"
            "scissors" in l -> "makas"
            "syringe" in l || "pill bottle" in l -> "ilaç"
            
            // Günlük Eşyalar
            "vacuum flask" in l || "thermos" in l -> "termos"
            "bottle" in l || "water bottle" in l || "jug" in l || "flask" in l -> "şişe"
            "cup" in l || "coffee mug" in l || "mug" in l || "goblet" in l -> "bardak"
            "carton" in l || "crate" in l || "box" in l -> "kutu"
            "umbrella" in l -> "şemsiye"
            "backpack" in l || "bag" in l || "satchel" in l -> "çanta"
            "glasses" in l || "sunglass" in l || "spectacles" in l -> "gözlük"
            "clock" in l || "watch" in l || "analog clock" in l -> "saat"
            "mirror" in l -> "ayna"
            "key" in l || "padlock" in l -> "anahtar"
            "toothbrush" in l -> "diş fırçası"
            
            // İnsan & Giyim (Barbershop, suit, jean vb. insan olarak gruplanabilir)
            "person" in l || "barbershop" in l || "groom" in l || "hair" in l || "wig" in l -> "insan"
            "shoe" in l || "sneaker" in l || "boot" in l || "sandal" in l || "loafer" in l || "clog" in l -> "ayakkabı"
            "shirt" in l || "jersey" in l || "t-shirt" in l || "sweatshirt" in l -> "tişört"
            "jean" in l || "suit" in l || "trousers" in l || "sock" in l -> "kıyafet"
            "hat" in l || "cap" in l || "helmet" in l -> "şapka"
            
            // Mutfak
            "fork" in l -> "çatal"
            "spoon" in l -> "kaşık"
            "bowl" in l || "soup bowl" in l -> "kase"
            "plate" in l || "dish" in l || "tray" in l -> "tabak"
            "frying pan" in l -> "tava"
            "pan" in l || "pot" in l || "wok" in l -> "tencere"
            "stove" in l -> "ocak"
            "oven" in l -> "fırın"
            "microwave" in l -> "mikrodalga"
            "sink" in l -> "lavabo"
            "faucet" in l || "tap" in l -> "musluk"
            "kettle" in l -> "su ısıtıcısı"
            "thermos" in l || "vacuum flask" in l -> "termos"
            "jar" in l -> "kavanoz"
            "lid" in l -> "kapak"
            "container" in l -> "saklama kabı"
            "grater" in l -> "rende"
            "ladle" in l -> "kepçe"
            "strainer" in l || "colander" in l || "sieve" in l -> "süzgeç"
            "teapot" in l -> "çaydanlık"
            "coffee pot" in l -> "cezve"
            "straw" in l -> "pipet"
            "cutting board" in l -> "kesme tahtası"
            
            // Mobilya & Ev
            "refrigerator" in l || "fridge" in l || "icebox" in l -> "buzdolabı"
            "door handle" in l -> "kapı kolu"
            "door" in l || "doorway" in l -> "kapı"
            "window" in l || "window shade" in l -> "pencere"
            "wall" in l -> "duvar"
            "carpet" in l || "rug" in l -> "halı"
            "lamp" in l || "table lamp" in l || "desk lamp" in l || "floor lamp" in l -> "lamba"
            "curtain" in l || "drape" in l -> "perde"
            "blanket" in l -> "battaniye"
            "quilt" in l || "duvet" in l || "comforter" in l -> "yorgan"
            "bed sheet" in l || "sheet" in l -> "çarşaf"
            "nightstand" in l || "bedside" in l -> "komodin"
            "coffee table" in l || "side table" in l -> "sehpa"
            "stool" in l -> "tabure"
            "pillow" in l || "cushion" in l -> "yastık"
            "hanger" in l -> "askı"
            "chair" in l || "seat" in l -> "sandalye"
            "desk" in l || "table" in l -> "masa"
            "bed" in l -> "yatak"
            "sofa" in l || "couch" in l -> "koltuk"
            "wardrobe" in l || "cabinet" in l -> "dolap"
            "drawer" in l -> "çekmece"
            "shelf" in l || "bookcase" in l -> "raf"
            
            // Kitap ve Kırtasiye
            "book" in l || "comic book" in l || "binder" in l -> "kitap"
            "pencil" in l || "pen" in l -> "kalem"
            "eraser" in l -> "silgi"
            "ruler" in l -> "cetvel"
            "glue" in l -> "yapıştırıcı"
            "tape" in l -> "bant"
            "paper" in l -> "kağıt"
            "marker" in l -> "keçeli kalem"
            "sharpener" in l -> "kalemtıraş"
            "pencil case" in l -> "kalem kutusu"
            "paint brush" in l || "paintbrush" in l -> "boya fırçası"
            
            // Yiyecek
            "banana" in l -> "muz"
            "apple" in l -> "elma"
            "orange" in l || "lemon" in l -> "portakal/limon"
            "strawberry" in l -> "çilek"
            "bread" in l -> "ekmek"
            "egg" in l -> "yumurta"
            "milk" in l -> "süt kutusu"
            "ice cream" in l || "icecream" in l -> "dondurma"
            "chocolate" in l -> "çikolata"
            "biscuit" in l || "cookie" in l -> "bisküvi"
            "cracker" in l -> "kraker"
            "pasta" in l || "noodle" in l -> "makarna"
            "rice" in l -> "pirinç"
            "pizza" in l || "burger" in l || "hotdog" in l -> "yiyecek"
            
            // Oyuncak & Spor
            "teddy" in l || "plush" in l || "doll" in l -> "oyuncak"
            "stuffed" in l -> "peluş oyuncak"
            "building block" in l || "lego" in l -> "oyuncak blok"
            "puzzle" in l -> "yapboz"
            "toy train" in l -> "oyuncak tren"
            "toy car" in l -> "oyuncak araba"
            "toy robot" in l || "robot toy" in l -> "oyuncak robot"
            "puppet" in l || "marionette" in l -> "kukla"
            "play dough" in l || "playdough" in l -> "oyun hamuru"
            "scooter" in l -> "scooter"
            "skateboard" in l -> "kaykay"
            "ball" in l || "football" in l || "basketball" in l || "tennis" in l -> "top"
            "car" in l || "cab" in l || "sports car" in l || "jeep" in l -> "araba"
            "bicycle" in l || "bike" in l -> "bisiklet"

            // Temizlik, banyo, sağlık
            "soap" in l -> "sabun"
            "shampoo" in l -> "şampuan"
            "toothpaste" in l -> "diş macunu"
            "comb" in l -> "tarak"
            "cream" in l -> "krem"
            "sunscreen" in l || "sunblock" in l -> "güneş kremi"
            "perfume" in l -> "parfüm"
            "cologne" in l -> "kolonya"
            "sanitizer" in l -> "dezenfektan"
            "cotton" in l -> "pamuk"
            "bandage" in l || "band-aid" in l -> "yara bandı"
            "thermometer" in l -> "termometre"
            "paper towel" in l -> "havlu kağıt"
            "detergent" in l -> "deterjan"
            "sponge" in l -> "bulaşık süngeri"
            "dish soap" in l -> "bulaşık deterjanı"
            "laundry basket" in l || "hamper" in l -> "çamaşır sepeti"
            "clothespin" in l || "clothes peg" in l -> "mandal"
            "mop" in l -> "paspas"
            "bucket" in l || "pail" in l -> "kova"
            "dustpan" in l -> "faraş"
            "cleaning cloth" in l || "rag" in l -> "toz bezi"
            "toilet paper" in l -> "tuvalet kağıdı"
            "trash" in l || "garbage" in l || "waste bin" in l -> "çöp kutusu"
            "medicine" in l || "pill bottle" in l -> "ilaç kutusu"
            "broom" in l -> "süpürge"
            "vacuum" in l -> "elektrikli süpürge"
            "stroller" in l || "baby carriage" in l || "pram" in l -> "bebek arabası"

            // Kıyafet
            "shirt" in l || "jersey" in l || "t-shirt" in l || "sweatshirt" in l -> "tişört"
            "pants" in l || "trousers" in l || "jeans" in l -> "pantolon"
            "jacket" in l || "coat" in l -> "ceket"
            "dress" in l -> "elbise"
            "skirt" in l -> "etek"
            "sweater" in l || "pullover" in l -> "kazak"
            "pajamas" in l || "pyjama" in l -> "pijama"
            "scarf" in l -> "atkı"
            "beanie" in l -> "bere"
            "belt" in l -> "kemer"
            "hair clip" in l || "hairpin" in l -> "saç tokası"
            "hair tie" in l -> "toka"
            "bracelet" in l -> "bileklik"
            "ring" in l -> "yüzük"
            "necklace" in l -> "kolye"
            "glove" in l || "mitten" in l -> "eldiven"
            "slipper" in l -> "terlik"
            
            // Hayvanlar (çok genel)
            "dog" in l || "hound" in l || "terrier" in l || "spaniel" in l -> "köpek"
            "cat" in l || "tabby" in l -> "kedi"
            "bird" in l -> "kuş"
            
            else -> en.split(",").first().trim() // Bulunamazsa ilk kelimeyi göster
        }
    }

    /**
     * Benzer nesneleri gruplama — kapı/buzdolabı karışmasını önle.
     * Aynı gruba düşen nesneler arasında en mantıklısını seç.
     */
    private fun resolveConfusedLabel(label: String, allDetections: List<MLKitDetection>): String {
        val trLabel = translateLabel(label)
        // Benzer nesne grupları
        val confusionGroups = mapOf(
            setOf("buzdolabı", "dolap", "kapı") to "buzdolabı",  // dikdörtgen büyük nesneler
            setOf("masa", "tezgah", "sıra") to "masa",
            setOf("koltuk", "sandalye") to "sandalye",
            setOf("bardak", "kase", "kupa") to "bardak",
            setOf("telefon", "kumanda", "hesap makinesi") to "telefon",
        )
        // Eğer üst sonuçlar aynı gruba düşüyorsa, grubun varsayılanını kullan
        val topLabels = allDetections.take(3).map { translateLabel(it.label) }.toSet()
        for ((group, defaultLabel) in confusionGroups) {
            if (topLabels.any { it in group }) {
                // Veritabanında hangisi varsa onu tercih et
                val dbMatch = topLabels.firstOrNull { l -> objectRepository.findByLabelTr(l) != null }
                return dbMatch ?: defaultLabel
            }
        }
        return trLabel
    }

    // Veritabaninda olmayan nesneler icin generic aktivite
    private fun buildGenericActivity(labelTr: String): Activity = Activity(
        id               = "generic_$labelTr",
        title            = "$labelTr ile ne yapilabilir",
        description      = "$labelTr ile harika seyler yapabiliriz!",
        physicalActivity = PhysicalLevel.MEDIUM,
        difficulty       = Difficulty.EASY,
        estimatedMinutes = 10,
        steps            = listOf(
            ActivityStep(0, "$labelTr'na bak! Ne ise yarar?", 30),
            ActivityStep(1, "$labelTr ile hayalinde ne yapadin?", 60, "Hayal gucun siniri yok!"),
            ActivityStep(2, "$labelTr'ndan esinlenerek dans et!", 90),
        ),
    )

    // ── AKTIVITE KABUL/RED ────────────────────────────────────────────────────
    fun onAcceptActivity() {
        val activity = _state.value.suggestedActivity ?: return
        _state.update { it.copy(phase = ExplorePhase.ACTIVITY_GUIDE, currentActivityStep = 0) }
        viewModelScope.launch {
            ttsManager.speak("Super! Hadi baslayalim!", SpeechMode.EXCITED)
            delay(1000)
            speakStep(activity, 0)
        }
    }

    fun onNextStep() {
        val activity = _state.value.suggestedActivity ?: return
        val next = _state.value.currentActivityStep + 1
        if (next >= activity.steps.size) {
            finishActivity(activity)
        } else {
            _state.update { it.copy(currentActivityStep = next) }
            speakStep(activity, next)
        }
    }

    private fun speakStep(activity: Activity, index: Int) {
        val step = activity.steps.getOrNull(index) ?: return
        viewModelScope.launch {
            ttsManager.speak("${index + 1}. adim: ${step.instruction}", SpeechMode.CALM)
            step.tip?.let { tip ->
                delay(1800)
                ttsManager.speakQueue("Ipucu: $tip", SpeechMode.NORMAL)
            }
        }
    }

    private fun finishActivity(activity: Activity) {
        recentActivities.add(activity.id)
        val objectLabelEn = _state.value.currentObjectEntry?.labelEn ?: "unknown"
        viewModelScope.launch {
            activityLogRepository.saveActivity(
                objectLabelEn = objectLabelEn,
                activityId = activity.id,
                completedSteps = activity.steps.size,
                totalSteps = activity.steps.size,
            )
            ttsManager.speak("Tebrikler! Sen gercekten harikasın!", SpeechMode.EXCITED)
            delay(2000)
            stableCount = 0
            stableLabel = ""
            _state.update {
                it.copy(phase = ExplorePhase.SCANNING, currentObjectEntry = null, suggestedActivity = null)
            }
        }
    }

    fun onDeclineActivity() {
        ttsManager.speak("Tamam, baska bir sey bulalim!", SpeechMode.NORMAL)
        stableCount = 0
        stableLabel = ""
        _state.update { it.copy(phase = ExplorePhase.SCANNING, currentObjectEntry = null, suggestedActivity = null) }
    }

    // ── OYUN TETIKLEYICI ─────────────────────────────────────────────────────
    fun onGameTriggerAccepted(): String? {
        val gameId = _state.value.pendingGameTrigger?.gameId
        stableCount = 0
        stableLabel = ""
        _state.update { it.copy(pendingGameTrigger = null, phase = ExplorePhase.SCANNING) }
        return gameId
    }

    fun onGameTriggerDeclined() {
        ttsManager.speak("Tamam! Kesfetemye devam edelim.", SpeechMode.NORMAL)
        stableCount = 0
        stableLabel = ""
        _state.update { it.copy(pendingGameTrigger = null, phase = ExplorePhase.SCANNING, currentObjectEntry = null) }
    }

    fun processFrame(imageProxy: androidx.camera.core.ImageProxy) {
        mlManager.processFrame(imageProxy)
    }

    // ── YARDIMCI ─────────────────────────────────────────────────────────────
    private fun selectBestActivity(entry: ObjectEntry): Activity =
        entry.activities
            .filter { it.id !in recentActivities }
            .ifEmpty { entry.activities }
            .maxByOrNull {
                when (it.physicalActivity) {
                    PhysicalLevel.HIGH -> 3; PhysicalLevel.MEDIUM -> 2; PhysicalLevel.LOW -> 1
                }
            } ?: entry.activities.first()

    override fun onCleared() {
        mlManager.stopAll()
        ttsManager.stop()
    }
}

// ── Cooldown ──────────────────────────────────────────────────────────────────
// Artık sadece ardışık "spam" engellemek için çok kısa bir süre var (2 saniye).
// Önceden 25 saniyeydi, bu yüzden kullanıcı aynı şeyi tarattığında sistem susuyordu.
class ObjectCooldownManager(private val cooldownMs: Long = 2_000L) {
    private val lastAnnounced = mutableMapOf<String, Long>()

    fun shouldAnnounce(id: String): Boolean {
        val now = System.currentTimeMillis()
        val last = lastAnnounced[id] ?: 0L
        return (now - last) > cooldownMs
    }

    fun markSeen(id: String) {
        lastAnnounced[id] = System.currentTimeMillis()
    }
}
