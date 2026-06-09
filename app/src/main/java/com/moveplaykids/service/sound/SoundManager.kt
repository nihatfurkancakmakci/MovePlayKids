package com.moveplaykids.service.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.moveplaykids.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class SoundId(val resId: Int) {
    BALLOON_POP(R.raw.balloon_pop),
    GOLDEN_BLING(R.raw.golden_bling),
    BOMB_BOING(R.raw.bomb_boing),
    COIN_COLLECT(R.raw.coin),
    COMBO_3(R.raw.combo_3),
    COMBO_5(R.raw.combo_5),
    GOAL_CHEER(R.raw.goal_cheer),
    APPLAUSE(R.raw.applause),
    UI_TAP(R.raw.ui_tap),
    FAIL(R.raw.fail),
    KICK(R.raw.kick),
}

@Singleton
class SoundManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val soundIds = mutableMapOf<SoundId, Int>()
    private var isEnabled: Boolean = true

    fun load() {
        SoundId.entries.forEach { id ->
            soundIds[id] = soundPool.load(context, id.resId, 1)
        }
    }

    fun play(id: SoundId, volume: Float = 1f) {
        if (!isEnabled) return
        soundIds[id]?.let { soundPool.play(it, volume, volume, 1, 0, 1f) }
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
    }

    fun release() = soundPool.release()
}
