package com.moveplaykids.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val objectLabelEn: String,
    val activityId: String,
    val completedSteps: Int,
    val totalSteps: Int,
    val timestamp: Long = System.currentTimeMillis(),
)
