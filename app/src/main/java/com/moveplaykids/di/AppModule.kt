package com.moveplaykids.di

import android.content.Context
import com.moveplaykids.ml.MLManager
import com.moveplaykids.ml.movement.MovementInterpreter
import com.moveplaykids.service.sound.SoundManager
import com.moveplaykids.service.tts.TTSManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideTTSManager(@ApplicationContext context: Context): TTSManager =
        TTSManager(context)

    @Provides
    @Singleton
    fun provideSoundManager(@ApplicationContext context: Context): SoundManager =
        SoundManager(context).also { it.load() }

    @Provides
    @Singleton
    fun provideMovementInterpreter(): MovementInterpreter = MovementInterpreter()

    @Provides
    @Singleton
    fun provideMLManager(
        @ApplicationContext context: Context,
        movementInterpreter: MovementInterpreter,
    ): MLManager = MLManager(context, movementInterpreter)
}
