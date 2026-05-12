package com.moveplaykids.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_sessions")
data class GameSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameId: String,           // "balloon_pop", "endless_runner" …
    val score: Int,
    val durationMs: Long,
    val difficultyLevel: Int,
    val timestamp: Long = System.currentTimeMillis(),
)
