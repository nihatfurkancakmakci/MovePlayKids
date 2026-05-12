package com.moveplaykids.ui.screens.parent

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moveplaykids.data.repository.GameSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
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

        sessionRepository.getRecentSessions(sinceDays = 7)
            .onEach { sessions ->
                _stats.value = _stats.value.copy(
                    weeklySessionCount = sessions.size,
                    highScore = sessions.maxOfOrNull { it.score } ?: 0,
                )
            }
            .launchIn(viewModelScope)
    }

    fun updateSoundEnabled(enabled: Boolean) { soundEnabled = enabled }
    fun updateTtsEnabled(enabled: Boolean) { ttsEnabled = enabled }
    fun updateHardMode(enabled: Boolean) { hardMode = enabled }
}
