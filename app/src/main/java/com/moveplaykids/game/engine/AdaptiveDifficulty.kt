package com.moveplaykids.game.engine

class AdaptiveDifficulty {
    private var successCount = 0
    private var totalCount = 0

    var level = 1
        private set

    fun recordAction(success: Boolean) {
        if (success) successCount++
        totalCount++
        if (totalCount >= EVAL_INTERVAL) evaluate()
    }

    private fun evaluate() {
        val rate = successCount.toFloat() / totalCount
        when {
            rate > 0.80f && level < MAX_LEVEL -> level++
            rate < 0.40f && level > 1 -> level--
        }
        successCount = 0
        totalCount = 0
    }

    fun reset() {
        level = 1
        successCount = 0
        totalCount = 0
    }

    val speedMultiplier get() = 1f + (level - 1) * 0.10f
    val spawnIntervalMs get() = maxOf(600L, 2000L - (level - 1) * 140L)
    val maxBalloons get() = 3 + (level - 1)

    companion object {
        const val EVAL_INTERVAL = 20
        const val MAX_LEVEL = 10
    }
}
