package com.gravitywell.game.data.datasource.local.room.dao

import androidx.room.*
import com.gravitywell.game.data.model.DailyPatternEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO for daily gravity pattern operations.
 */
@Dao
interface DailyPatternDao {
    /**
     * Gets today's pattern as a Flow.
     */
    @Query("SELECT * FROM daily_patterns WHERE date = :date LIMIT 1")
    fun getPatternForDate(date: String): Flow<DailyPatternEntity?>

    /**
     * Gets today's pattern synchronously.
     */
    @Query("SELECT * FROM daily_patterns WHERE date = :date LIMIT 1")
    suspend fun getPatternForDateSync(date: String): DailyPatternEntity?

    /**
     * Inserts or updates a daily pattern.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPattern(pattern: DailyPatternEntity)

    /**
     * Gets the most recent pattern.
     */
    @Query("SELECT * FROM daily_patterns ORDER BY date DESC LIMIT 1")
    suspend fun getMostRecentPattern(): DailyPatternEntity?
}
