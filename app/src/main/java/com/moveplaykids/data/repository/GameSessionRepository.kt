package com.moveplaykids.data.repository

import com.moveplaykids.data.local.dao.GameSessionDao
import com.moveplaykids.data.local.entity.GameSessionEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameSessionRepository @Inject constructor(
    private val dao: GameSessionDao,
) {
    suspend fun saveSession(
        gameId: String,
        score: Int,
        durationMs: Long,
        difficultyLevel: Int,
    ): Long = dao.insert(
        GameSessionEntity(
            gameId = gameId,
            score = score,
            durationMs = durationMs,
            difficultyLevel = difficultyLevel,
        )
    )

    fun getTopScores(gameId: String): Flow<List<GameSessionEntity>> =
        dao.getTopScores(gameId)

    fun getRecentSessions(sinceDays: Int = 30): Flow<List<GameSessionEntity>> {
        val since = System.currentTimeMillis() - sinceDays * 86_400_000L
        return dao.getSessionsSince(since)
    }

    suspend fun getTotalPlaytimeMs(sinceDays: Int = 7): Long {
        val since = System.currentTimeMillis() - sinceDays * 86_400_000L
        return dao.getTotalPlaytimeMs(since) ?: 0L
    }
}
