package com.moveplaykids.service.tts

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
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

enum class VoiceDataStatus {
    READY,
    NEEDS_DOWNLOAD,
    LOW_QUALITY_ONLY,
    NOT_INITIALIZED,
}

@Singleton
class TTSManager @Inject constructor(
    @ApplicationContext private val context: Context,
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isEnabled: Boolean = true

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _voiceDataStatus = MutableStateFlow(VoiceDataStatus.NOT_INITIALIZED)
    val voiceDataStatus: StateFlow<VoiceDataStatus> = _voiceDataStatus.asStateFlow()

    private val _selectedVoiceName = MutableStateFlow<String?>("Yuksek kaliteli Turkce ses")
    val selectedVoiceName: StateFlow<String?> = _selectedVoiceName.asStateFlow()

    init {
        tts = TextToSpeech(context, this, GOOGLE_TTS_ENGINE)
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return

        val result = tts?.setLanguage(Locale.forLanguageTag("tr-TR"))
        val ok = result != TextToSpeech.LANG_MISSING_DATA &&
            result != TextToSpeech.LANG_NOT_SUPPORTED

        if (ok) {
            selectBestTurkishVoice()
            configureAudioAttributes()
            _isReady.value = true
        } else {
            _voiceDataStatus.value = VoiceDataStatus.NEEDS_DOWNLOAD
        }
    }

    private fun selectBestTurkishVoice() {
        val voices = tts?.voices ?: return
        val turkishVoices = voices.filter { voice ->
            voice.locale.language.equals("tr", ignoreCase = true) &&
                !voice.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }

        if (turkishVoices.isEmpty()) {
            _voiceDataStatus.value = VoiceDataStatus.NEEDS_DOWNLOAD
            return
        }

        val best = turkishVoices.maxByOrNull { voice ->
            val qualityScore = voice.quality * 200
            val offlineBonus = if (voice.isNetworkConnectionRequired) 0 else 4000
            qualityScore + offlineBonus
        }

        best?.let { voice ->
            tts?.voice = voice
            _selectedVoiceName.value = voice.name
            _voiceDataStatus.value = when {
                !voice.isNetworkConnectionRequired && voice.quality >= Voice.QUALITY_HIGH -> VoiceDataStatus.READY
                !voice.isNetworkConnectionRequired -> VoiceDataStatus.LOW_QUALITY_ONLY
                else -> VoiceDataStatus.NEEDS_DOWNLOAD
            }
        }
    }

    private fun configureAudioAttributes() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        tts?.setAudioAttributes(attrs)
    }

    fun hasHighQualityOfflineVoice(): Boolean = _voiceDataStatus.value == VoiceDataStatus.READY

    fun requestVoiceDataDownload(): Boolean =
        startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA))

    fun openTTSSettings(): Boolean =
        startActivity(Intent(ACTION_TTS_SETTINGS))

    fun reinitialize() {
        shutdown()
        _voiceDataStatus.value = VoiceDataStatus.NOT_INITIALIZED
        _selectedVoiceName.value = null
        tts = TextToSpeech(context, this, GOOGLE_TTS_ENGINE)
    }

    fun ensureVoiceDataAvailable() {
        if (tts == null) reinitialize()
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        if (!enabled) stop()
    }

    fun speak(
        text: String,
        mode: SpeechMode = SpeechMode.NORMAL,
        queueMode: Int = TextToSpeech.QUEUE_FLUSH,
    ) {
        if (!isEnabled || !_isReady.value) return
        applyMode(mode)
        tts?.speak(text, queueMode, Bundle(), UUID.randomUUID().toString())
    }

    fun speakQueue(text: String, mode: SpeechMode = SpeechMode.NORMAL) =
        speak(text, mode, TextToSpeech.QUEUE_ADD)

    suspend fun speakAndAwait(text: String, mode: SpeechMode = SpeechMode.NORMAL) {
        if (!isEnabled || !_isReady.value) return
        applyMode(mode)
        val utteranceId = UUID.randomUUID().toString()

        suspendCancellableCoroutine { cont ->
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit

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

    fun isSpeaking(): Boolean = tts?.isSpeaking == true

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _isReady.value = false
    }

    private fun applyMode(mode: SpeechMode) {
        val (pitch, speed) = when (mode) {
            SpeechMode.EXCITED -> 1.05f to 1.02f
            SpeechMode.NORMAL -> 1.00f to 0.95f
            SpeechMode.CALM -> 0.97f to 0.88f
        }
        tts?.setPitch(pitch)
        tts?.setSpeechRate(speed)
    }

    private fun startActivity(intent: Intent): Boolean = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }

    companion object {
        private const val GOOGLE_TTS_ENGINE = "com.google.android.tts"
        private const val ACTION_TTS_SETTINGS = "com.android.settings.TTS_SETTINGS"
    }
}
