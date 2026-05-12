package com.moveplaykids.service.tts

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

enum class SpeechMode { NORMAL, EXCITED, CALM }

@Singleton
class TTSManager @Inject constructor(
    @ApplicationContext private val context: Context,
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    init {
        tts = TextToSpeech(context, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("tr", "TR"))
            val ok = result != TextToSpeech.LANG_MISSING_DATA &&
                     result != TextToSpeech.LANG_NOT_SUPPORTED
            if (ok) {
                selectBestVoice()   // En kaliteli Türkçe sesi seç
                _isReady.value = true
            }
        }
    }

    /**
     * En kaliteli Türkçe sesi seç.
     * Öncelik: çocuk/kadın sesi > ağ sesi > yüksek kalite yerel ses.
     * Eğer ağ sesi varsa (Google Cloud TTS), onu seçer — çok daha doğal.
     */
    private fun selectBestVoice() {
        val voices = tts?.voices ?: return
        val turkishVoices = voices.filter { it.locale.language == "tr" }
        if (turkishVoices.isEmpty()) return

        // Kalite skoru: çocuk/kadın sesi bonus + ağ sesi bonus + kalite
        val best = turkishVoices.maxByOrNull { voice ->
            val name = voice.name.lowercase()
            // Çocuk veya kadın sesi tercih et
            val childBonus = when {
                "child" in name || "kid" in name -> 5000
                "female" in name || "kadın" in name || "-e" in name || "-c" in name || "-a" in name -> 3000
                else -> 0
            }
            val networkBonus = if (voice.isNetworkConnectionRequired) 1000 else 0
            childBonus + networkBonus + voice.quality
        }
        best?.let { tts?.voice = it }
    }

    // ── Temel konuşma ─────────────────────────────────────────────────────────

    fun speak(
        text: String,
        mode: SpeechMode = SpeechMode.NORMAL,
        queueMode: Int = TextToSpeech.QUEUE_FLUSH,
    ) {
        if (!_isReady.value) return
        applyMode(mode)
        tts?.speak(text, queueMode, Bundle(), UUID.randomUUID().toString())
    }

    fun speakQueue(text: String, mode: SpeechMode = SpeechMode.NORMAL) =
        speak(text, mode, TextToSpeech.QUEUE_ADD)

    /**
     * Konuş — cümle tamamen bitene kadar bekle, sonra devam et.
     * Bu fonksiyon sayesinde açıklama yarıda kesilmez.
     * suspend fonksiyon: viewModelScope.launch { } içinde kullan.
     */
    suspend fun speakAndAwait(text: String, mode: SpeechMode = SpeechMode.NORMAL) {
        if (!_isReady.value) return
        applyMode(mode)
        val utteranceId = UUID.randomUUID().toString()

        suspendCancellableCoroutine { cont ->
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(Unit)
                }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(Unit)
                }
                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId && cont.isActive) cont.resume(Unit)
                }
            })
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), utteranceId)

            cont.invokeOnCancellation { tts?.stop() }
        }
    }

    // ── Yardımcılar ──────────────────────────────────────────────────────────

    /**
     * Ses ayarları:
     * - Aşırı yüksek pitch veya düşük speed robotik yapar.
     * - Pitch 1.1f - 1.15f çocuksu/genç ton hissi için idealdir, çok abartılmaz.
     * - Speed 1.0f - 1.05f akıcı, normal bir konuşma sağlar.
     */
    private fun applyMode(mode: SpeechMode) {
        val (pitch, speed) = when (mode) {
            SpeechMode.EXCITED -> 1.15f to 1.05f   // Hafif daha ince ve akıcı
            SpeechMode.NORMAL  -> 1.10f to 1.0f    // Normal doğal hız
            SpeechMode.CALM    -> 1.05f to 0.95f   // Sakin, biraz yavaşlatılmış ama akıcı
        }
        tts?.setPitch(pitch)
        tts?.setSpeechRate(speed)
    }

    fun isSpeaking() = tts?.isSpeaking == true
    fun stop()       = tts?.stop()

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _isReady.value = false
    }
}
