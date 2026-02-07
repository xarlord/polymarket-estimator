package com.gravitywell.game.data.datasource.local.room.dao

import androidx.room.*
import com.gravitywell.game.data.model.HighScoreEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO for high score operations.
 */
@Dao
interface HighScoreDao {
    /**
     * Gets the current high score as a Flow.
     */
    @Query("SELECT score FROM high_scores WHERE id = 0")
    fun getHighScore(): Flow<Int?>

    /**
     * Gets the current high score synchronously.
     */
    @Query("SELECT score FROM high_scores WHERE id = 0")
    suspend fun getHighScoreSync(): Int?

    /**
     * Inserts or updates the high score.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighScore(highScore: HighScoreEntity)

    /**
     * Updates the high score if the new score is higher.
     * Returns true if the score was updated.
     */
    @Query("""
        UPDATE high_scores
        SET score = :newScore, updated_at = :timestamp
        WHERE id = 0 AND score < :newScore
    """)
    suspend fun updateIfHigher(newScore: Int, timestamp: Long): Int
}
