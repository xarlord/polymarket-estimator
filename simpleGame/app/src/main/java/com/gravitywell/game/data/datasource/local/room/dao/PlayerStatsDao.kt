package com.gravitywell.game.data.datasource.local.room.dao

import androidx.room.*
import com.gravitywell.game.data.model.PlayerStatsEntity
import kotlinx.coroutines.flow.Flow

/**
 * DAO for player statistics operations.
 */
@Dao
interface PlayerStatsDao {
    /**
     * Gets player stats as a Flow.
     */
    @Query("SELECT * FROM player_stats WHERE id = 0")
    fun getPlayerStats(): Flow<PlayerStatsEntity?>

    /**
     * Gets player stats synchronously.
     */
    @Query("SELECT * FROM player_stats WHERE id = 0")
    suspend fun getPlayerStatsSync(): PlayerStatsEntity?

    /**
     * Inserts or updates player stats.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayerStats(stats: PlayerStatsEntity)

    /**
     * Updates total games played.
     */
    @Query("UPDATE player_stats SET total_games_played = total_games_played + 1 WHERE id = 0")
    suspend fun incrementGamesPlayed(): Int

    /**
     * Updates total distance traveled.
     */
    @Query("UPDATE player_stats SET total_distance = total_distance + :distance WHERE id = 0")
    suspend fun addDistance(distance: Float): Int

    /**
     * Updates total collectibles gathered.
     */
    @Query("UPDATE player_stats SET total_collectibles = total_collectibles + 1 WHERE id = 0")
    suspend fun incrementCollectibles(): Int

    /**
     * Updates perfect orbits count.
     */
    @Query("UPDATE player_stats SET perfect_orbits = perfect_orbits + 1 WHERE id = 0")
    suspend fun incrementPerfectOrbits(): Int

    /**
     * Updates longest streak if new streak is longer.
     */
    @Query("UPDATE player_stats SET longest_streak = MAX(longest_streak, :streak) WHERE id = 0")
    suspend fun updateLongestStreak(streak: Int): Int

    /**
     * Updates average score with new score.
     */
    @Query("""
        UPDATE player_stats
        SET total_score = total_score + :score,
            games_for_average = games_for_average + 1,
            average_score = (total_score + :score) / (games_for_average + 1)
        WHERE id = 0
    """)
    suspend fun updateAverageScore(score: Int): Int

    /**
     * Updates last played date.
     */
    @Query("UPDATE player_stats SET last_played_date = :date WHERE id = 0")
    suspend fun updateLastPlayedDate(date: String): Int

    /**
     * Gets current login streak.
     */
    @Query("SELECT login_streak FROM player_stats WHERE id = 0")
    suspend fun getLoginStreak(): Int?

    /**
     * Updates login streak.
     */
    @Query("UPDATE player_stats SET login_streak = :streak, last_login_date = :date WHERE id = 0")
    suspend fun updateLoginStreak(streak: Int, date: String): Int

    /**
     * Resets login streak (for missed days).
     */
    @Query("UPDATE player_stats SET login_streak = 1, last_login_date = :date WHERE id = 0")
    suspend fun resetLoginStreak(date: String): Int
}
