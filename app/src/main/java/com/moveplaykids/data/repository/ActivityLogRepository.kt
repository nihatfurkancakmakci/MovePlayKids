package com.moveplaykids.data.repository

import com.moveplaykids.data.local.dao.ActivityLogDao
import com.moveplaykids.data.local.entity.ActivityLogEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ActivityLogRepository @Inject constructor(
    private val dao: ActivityLogDao,
) {
    suspend fun saveActivity(
        objectLabelEn: String,
        activityId: String,
        completedSteps: Int,
        totalSteps: Int,
    ): Long = dao.insert(
        ActivityLogEntity(
            objectLabelEn = objectLabelEn,
            activityId = activityId,
            completedSteps = completedSteps,
            totalSteps = totalSteps,
        )
    )

    suspend fun countActivitiesSince(sinceDays: Int = 7): Int {
        val since = System.currentTimeMillis() - sinceDays * 86_400_000L
        return dao.countActivitiesSince(since)
    }
}
