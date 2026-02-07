package com.gravitywell.game.domain.repository

import com.gravitywell.game.domain.entity.*
import kotlinx.coroutines.flow.Flow

// Type aliases for cleaner code
typealias PlayerStats = com.gravitywell.game.domain.entity.PlayerStats
typealias GravityPattern = com.gravitywell.game.domain.entity.GravityPattern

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
