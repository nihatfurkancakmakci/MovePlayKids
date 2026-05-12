package com.moveplaykids.service.sound

import android.content.Context
import android.media.MediaPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Oyun ve Keşif modu için arka plan müzik yöneticisi.
 * - Loop desteği
 * - Fade-in / Fade-out geçişleri
 * - Ses seviyesi kontrolü
 * - Otomatik durma/devam (lifecycle)
 */
enum class MusicTrack(val resName: String) {
    BALLOON("bg_music"),
    RUNNER("bg_music"),
    DODGE("bg_music"),
    SOCCER("bg_music"),
    EXPLORE("bg_music"),
    HOME("bg_music"),
}

@Singleton
class MusicManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private var mediaPlayer: MediaPlayer? = null
    private var currentTrack: MusicTrack? = null
    private var fadeJob: Job? = null
    private var baseVolume: Float = 0.25f  // Kısık ses (genel müzik)
    private var isMuted: Boolean = false

    /**
     * Müzik parçasını başlat. Aynı parça çalıyorsa yeniden başlatmaz.
     * Fade-in ile yumuşak geçiş yapar.
     */
    fun play(track: MusicTrack, loop: Boolean = true, fadeDurationMs: Long = 1500L) {
        if (isMuted) return
        if (currentTrack == track && mediaPlayer?.isPlaying == true) return

        stop(fadeDurationMs = 0) // Öncekini hemen durdur

        val resId = context.resources.getIdentifier(track.resName, "raw", context.packageName)
        if (resId == 0) return // Dosya yoksa sessizce atla

        try {
            mediaPlayer = MediaPlayer.create(context, resId)?.apply {
                isLooping = loop
                setVolume(0f, 0f) // Fade-in için sıfırdan başla
                start()
            }
            currentTrack = track

            // Fade-in
            fadeJob?.cancel()
            fadeJob = CoroutineScope(Dispatchers.Main).launch {
                fadeVolume(from = 0f, to = baseVolume, durationMs = fadeDurationMs)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Müziği durdur. Fade-out ile yumuşak geçiş.
     */
    fun stop(fadeDurationMs: Long = 1000L) {
        fadeJob?.cancel()
        if (fadeDurationMs > 0 && mediaPlayer?.isPlaying == true) {
            fadeJob = CoroutineScope(Dispatchers.Main).launch {
                fadeVolume(from = baseVolume, to = 0f, durationMs = fadeDurationMs)
                releasePlayer()
            }
        } else {
            releasePlayer()
        }
    }

    /** Geçici duraklat (telefon geldiğinde vs.) */
    fun pause() {
        try { mediaPlayer?.pause() } catch (_: Exception) {}
    }

    /** Devam et */
    fun resume() {
        if (isMuted) return
        try { mediaPlayer?.start() } catch (_: Exception) {}
    }

    /** Ses seviyesini ayarla (0.0 - 1.0) */
    fun setVolume(volume: Float) {
        baseVolume = volume.coerceIn(0f, 1f)
        try { mediaPlayer?.setVolume(baseVolume, baseVolume) } catch (_: Exception) {}
    }

    /** Müziği tamamen kapat/aç */
    fun setMuted(muted: Boolean) {
        isMuted = muted
        if (muted) {
            pause()
        } else if (currentTrack != null) {
            resume()
        }
    }

    /** TTS konuşurken müziği kıs, bitince geri aç */
    fun duckForSpeech() {
        try { mediaPlayer?.setVolume(baseVolume * 0.2f, baseVolume * 0.2f) } catch (_: Exception) {}
    }

    fun unduckForSpeech() {
        try { mediaPlayer?.setVolume(baseVolume, baseVolume) } catch (_: Exception) {}
    }

    fun release() {
        fadeJob?.cancel()
        releasePlayer()
    }

    // ── Yardımcılar ──────────────────────────────────────────────────────────

    private fun releasePlayer() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        currentTrack = null
    }

    private suspend fun fadeVolume(from: Float, to: Float, durationMs: Long) {
        val steps = 20
        val stepMs = durationMs / steps
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val vol = from + (to - from) * t
            try { mediaPlayer?.setVolume(vol, vol) } catch (_: Exception) {}
            delay(stepMs)
        }
    }
}
