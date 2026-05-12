package com.moveplaykids.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.moveplaykids.data.local.dao.ActivityLogDao
import com.moveplaykids.data.local.dao.GameSessionDao
import com.moveplaykids.data.local.entity.ActivityLogEntity
import com.moveplaykids.data.local.entity.GameSessionEntity

@Database(
    entities = [GameSessionEntity::class, ActivityLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MovePlayDatabase : RoomDatabase() {
    abstract fun gameSessionDao(): GameSessionDao
    abstract fun activityLogDao(): ActivityLogDao
}
