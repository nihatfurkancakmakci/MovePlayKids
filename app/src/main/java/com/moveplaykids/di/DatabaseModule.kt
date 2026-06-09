package com.moveplaykids.di

import android.content.Context
import androidx.room.Room
import com.moveplaykids.data.local.MovePlayDatabase
import com.moveplaykids.data.local.dao.ActivityLogDao
import com.moveplaykids.data.local.dao.GameSessionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MovePlayDatabase =
        Room.databaseBuilder(
            context,
            MovePlayDatabase::class.java,
            "moveplay_db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideGameSessionDao(db: MovePlayDatabase): GameSessionDao = db.gameSessionDao()

    @Provides
    fun provideActivityLogDao(db: MovePlayDatabase): ActivityLogDao = db.activityLogDao()
}
