package com.moveplaykids.ui.screens.parent

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moveplaykids.data.repository.ActivityLogRepository
import com.moveplaykids.data.repository.GameSessionRepository
import com.moveplaykids.service.sound.MusicManager
import com.moveplaykids.service.sound.SoundManager
import com.moveplaykids.service.tts.TTSManager
import com.moveplaykids.service.tts.VoiceDataStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ParentStats(
    val weeklyPlaytimeFormatted: String = "0 dk",
    val weeklySessionCount: Int = 0,
    val highScore: Int = 0,
    val activityCount: Int = 0,
)

@HiltViewModel
class ParentViewModel @Inject constructor(
    private val sessionRepository: GameSessionRepository,
    private val activityLogRepository: ActivityLogRepository,
    private val soundManager: SoundManager,
    private val musicManager: MusicManager,
    private val ttsManager: TTSManager,
) : ViewModel() {

    private val _stats = MutableStateFlow(ParentStats())
    val stats: StateFlow<ParentStats> = _stats.asStateFlow()

    var soundEnabled by mutableStateOf(true)
        private set
    var ttsEnabled by mutableStateOf(true)
        private set
    var hardMode by mutableStateOf(false)
        private set

    init {
        loadStats()
    }

    private fun loadStats() {
        viewModelScope.launch {
            val playtimeMs = sessionRepository.getTotalPlaytimeMs(sinceDays = 7)
            val playtimeMins = (playtimeMs / 60_000).toInt()
            val formatted = if (playtimeMins < 60) "$playtimeMins dk" else "${playtimeMins / 60} sa ${playtimeMins % 60} dk"

            _stats.value = _stats.value.copy(weeklyPlaytimeFormatted = formatted)
        }

        viewModelScope.launch {
            _stats.value = _stats.value.copy(
                activityCount = activityLogRepository.countActivitiesSince(sinceDays = 7),
            )
        }

        sessionRepository.getRecentSessions(sinceDays = 7)
            .onEach { sessions ->
                _stats.value = _stats.value.copy(
                    weeklySessionCount = sessions.size,
                    highScore = sessions.maxOfOrNull { it.score } ?: 0,
                )
            }
            .launchIn(viewModelScope)
    }

    /** Ses verisi durumu (READY, NEEDS_DOWNLOAD, LOW_QUALITY_ONLY, NOT_INITIALIZED) */
    val voiceDataStatus: StateFlow<VoiceDataStatus> = ttsManager.voiceDataStatus

    /** Seçili ses adı */
    val selectedVoiceName: StateFlow<String?> = ttsManager.selectedVoiceName

    fun updateSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
        soundManager.setEnabled(enabled)
        musicManager.setMuted(!enabled)
    }

    fun updateTtsEnabled(enabled: Boolean) {
        ttsEnabled = enabled
        ttsManager.setEnabled(enabled)
    }

    fun updateHardMode(enabled: Boolean) { hardMode = enabled }
}
