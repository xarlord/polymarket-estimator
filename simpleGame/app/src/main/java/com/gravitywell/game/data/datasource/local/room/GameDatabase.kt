package com.gravitywell.game.data.datasource.local.room

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.gravitywell.game.data.datasource.local.room.converters.GameStatusConverter
import com.gravitywell.game.data.datasource.local.room.converters.GravityDirectionConverter
import com.gravitywell.game.data.datasource.local.room.converters.GravityWellTypeConverter
import com.gravitywell.game.data.datasource.local.room.converters.ObstacleTypeConverter
import com.gravitywell.game.data.model.*

/**
 * Room database for Gravity Well game.
 * Stores high scores, player stats, and unlocked skins.
 */
@Database(
    entities = [
        HighScoreEntity::class,
        PlayerStatsEntity::class,
        UnlockedSkinEntity::class,
        DailyPatternEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(
    GameStatusConverter::class,
    GravityDirectionConverter::class,
    GravityWellTypeConverter::class,
    ObstacleTypeConverter::class
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun highScoreDao(): HighScoreDao
    abstract fun playerStatsDao(): PlayerStatsDao
    abstract fun unlockedSkinDao(): UnlockedSkinDao
    abstract fun dailyPatternDao(): DailyPatternDao
}
