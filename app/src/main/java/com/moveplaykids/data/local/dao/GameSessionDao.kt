package com.moveplaykids.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.moveplaykids.data.local.entity.GameSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GameSessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: GameSessionEntity): Long

    /** En yüksek 10 skoru döner — Faz 2 leaderboard için */
    @Query("SELECT * FROM game_sessions WHERE gameId = :gameId ORDER BY score DESC LIMIT 10")
    fun getTopScores(gameId: String): Flow<List<GameSessionEntity>>

    /** Son 30 günlük oturumları döner — ebeveyn paneli için */
    @Query(
        "SELECT * FROM game_sessions WHERE timestamp > :since ORDER BY timestamp DESC"
    )
    fun getSessionsSince(since: Long): Flow<List<GameSessionEntity>>

    @Query("SELECT SUM(durationMs) FROM game_sessions WHERE timestamp > :since")
    suspend fun getTotalPlaytimeMs(since: Long): Long?
}
