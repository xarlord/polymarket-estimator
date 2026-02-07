package com.gravitywell.game.data.datasource.local.room

import androidx.room.Database
import androidx.room.RoomDatabase
import com.gravitywell.game.data.model.HighScoreEntity
import com.gravitywell.game.data.model.PlayerStatsEntity
import com.gravitywell.game.data.model.UnlockedSkinEntity
import com.gravitywell.game.data.model.DailyPatternEntity
import com.gravitywell.game.data.datasource.local.room.dao.HighScoreDao
import com.gravitywell.game.data.datasource.local.room.dao.PlayerStatsDao
import com.gravitywell.game.data.datasource.local.room.dao.UnlockedSkinDao
import com.gravitywell.game.data.datasource.local.room.dao.DailyPatternDao

/**
 * Room database for Gravity Well game.
 * Stores high scores, player stats, and unlocked skins.
 *
 * Note: TypeConverters temporarily removed - need to be implemented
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
abstract class GameDatabase : RoomDatabase() {
    abstract fun highScoreDao(): HighScoreDao
    abstract fun playerStatsDao(): PlayerStatsDao
    abstract fun unlockedSkinDao(): UnlockedSkinDao
    abstract fun dailyPatternDao(): DailyPatternDao
}
