package com.gravitywell.game.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.gravitywell.game.data.datasource.local.datastore.GamePreferences
import com.gravitywell.game.data.datasource.local.room.GameDatabase
import com.gravitywell.game.data.repository.GameRepositoryImpl
import com.gravitywell.game.domain.repository.GameRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "game_preferences")

/**
 * Dependency injection module for data layer.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindGameRepository(
        impl: GameRepositoryImpl
    ): GameRepository

    companion object {
        @Provides
        @Singleton
        fun provideGameDatabase(
            @ApplicationContext context: Context
        ): GameDatabase {
            return Room.databaseBuilder(
                context,
                GameDatabase::class.java,
                "gravity_well_database"
            )
                .fallbackToDestructiveMigration()
                .build()
        }

        @Provides
        fun provideHighScoreDao(
            database: GameDatabase
        ) = database.highScoreDao()

        @Provides
        fun providePlayerStatsDao(
            database: GameDatabase
        ) = database.playerStatsDao()

        @Provides
        fun provideUnlockedSkinDao(
            database: GameDatabase
        ) = database.unlockedSkinDao()

        @Provides
        fun provideDailyPatternDao(
            database: GameDatabase
        ) = database.dailyPatternDao()

        @Provides
        @Singleton
        fun provideDataStore(
            @ApplicationContext context: Context
        ): DataStore<Preferences> = context.dataStore

        @Provides
        @Singleton
        fun provideGamePreferences(
            dataStore: DataStore<Preferences>
        ): GamePreferences = GamePreferences(dataStore)
    }
}
