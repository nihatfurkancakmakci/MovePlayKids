package com.moveplaykids.game.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GameLoop(
    private val targetFps: Int = 60,
    private val onTick: (deltaMs: Long) -> Unit,
) {
    private var job: Job? = null
    private val targetFrameMs = 1000L / targetFps

    fun start(scope: CoroutineScope) {
        job?.cancel()
        job = scope.launch(Dispatchers.Default) {
            var lastTime = System.currentTimeMillis()
            while (isActive) {
                val now = System.currentTimeMillis()
                val delta = (now - lastTime).coerceAtMost(100L) // max 100ms delta
                onTick(delta)
                lastTime = now
                val sleepMs = targetFrameMs - (System.currentTimeMillis() - now)
                if (sleepMs > 0) delay(sleepMs)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    val isRunning get() = job?.isActive == true
}
