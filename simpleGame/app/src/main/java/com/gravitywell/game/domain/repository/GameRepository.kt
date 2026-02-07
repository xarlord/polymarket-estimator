package com.gravitywell.game.domain.repository

import com.gravitywell.game.domain.entity.*
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for game data operations.
 * Abstracts data sources (local cache, remote if needed).
 */
interface GameRepository {

    /**
     * Observes the current game state.
     */
    fun observeGameState(): Flow<GameState>

    /**
     * Updates the game state.
     */
    suspend fun updateGameState(state: GameState)

    /**
     * Resets game to initial state.
     */
    suspend fun resetGame(): GameState

    /**
     * Loads high score from persistent storage.
     */
    suspend fun getHighScore(): Int

    /**
     * Saves new high score if it's higher than current.
     * Returns true if score was saved as new high score.
     */
    suspend fun saveHighScore(score: Int): Boolean

    /**
     * Gets current daily gravity pattern.
     */
    suspend fun getDailyPattern(): GravityPattern

    /**
     * Observes player statistics.
     */
    fun observePlayerStats(): Flow<PlayerStats>

    /**
     * Updates player statistics.
     */
    suspend fun updatePlayerStats(stats: PlayerStats)

    /**
     * Gets unlocked particle skins.
     */
    suspend fun getUnlockedSkins(): List<String>

    /**
     * Unlocks a new particle skin.
     */
    suspend fun unlockSkin(skinId: String): Boolean

    /**
     * Gets current login streak.
     */
    suspend fun getLoginStreak(): Int

    /**
     * Increments login streak for daily play.
     */
    suspend fun incrementLoginStreak(): Int
}

/**
 * Gravity pattern for daily challenge.
 */
data class GravityPattern(
    val seed: Long,
    val date: String,
    val sector: Int,
    val pattern: List<GravityWell>
)

/**
 * Player statistics.
 */
data class PlayerStats(
    val totalGamesPlayed: Int = 0,
    val totalDistance: Float = 0f,
    val totalCollectibles: Int = 0,
    val perfectOrbits: Int = 0,
    val longestStreak: Int = 0,
    val averageScore: Float = 0f,
    val lastPlayedDate: String = ""
)
