package com.gravitywell.game.data.repository

import com.gravitywell.game.data.datasource.local.datastore.GamePreferences
import com.gravitywell.game.data.datasource.local.room.dao.*
import com.gravitywell.game.data.model.*
import com.gravitywell.game.domain.entity.*
import com.gravitywell.game.domain.repository.GameRepository
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of GameRepository using Room and DataStore.
 */
@Singleton
class GameRepositoryImpl @Inject constructor(
    private val highScoreDao: HighScoreDao,
    private val playerStatsDao: PlayerStatsDao,
    private val unlockedSkinDao: UnlockedSkinDao,
    private val dailyPatternDao: DailyPatternDao,
    private val gamePreferences: GamePreferences
) : GameRepository {

    // In-memory game state (not persisted to DB during gameplay)
    private val gameState = MutableStateFlow(createInitialGameState())

    override fun observeGameState(): Flow<GameState> = gameState.asStateFlow()

    override suspend fun updateGameState(state: GameState) {
        gameState.value = state
    }

    override suspend fun resetGame(): GameState {
        val newState = createInitialGameState()
        gameState.value = newState
        gamePreferences.clearCurrentGame()
        return newState
    }

    override suspend fun getHighScore(): Int {
        return highScoreDao.getHighScoreSync() ?: 0
    }

    override suspend fun saveHighScore(score: Int): Boolean {
        val currentHigh = highScoreDao.getHighScoreSync() ?: 0
        return if (score > currentHigh) {
            highScoreDao.insertHighScore(
                HighScoreEntity(score = score, updated_at = System.currentTimeMillis())
            )
            true
        } else {
            false
        }
    }

    override suspend fun getDailyPattern(): com.gravitywell.game.domain.entity.GravityPattern {
        val today = gamePreferences.getTodayDate()
        val existing = dailyPatternDao.getPatternForDateSync(today)

        return if (existing != null) {
            com.gravitywell.game.domain.entity.GravityPattern(
                seed = existing.seed,
                date = existing.date,
                sector = existing.sector,
                pattern = emptyList()
            )
        } else {
            val newSeed = System.currentTimeMillis()
            val newPattern = DailyPatternEntity(
                date = today,
                seed = newSeed,
                sector = 1,
                pattern_data = ""
            )
            dailyPatternDao.insertPattern(newPattern)

            com.gravitywell.game.domain.entity.GravityPattern(
                seed = newSeed,
                date = today,
                sector = 1,
                pattern = emptyList()
            )
        }
    }

    override fun observePlayerStats(): Flow<com.gravitywell.game.domain.entity.PlayerStats> {
        return playerStatsDao.getPlayerStats()
            .map { entity ->
                entity?.toDomain() ?: com.gravitywell.game.domain.entity.PlayerStats()
            }
    }

    override suspend fun updatePlayerStats(stats: com.gravitywell.game.domain.entity.PlayerStats) {
        val existing = playerStatsDao.getPlayerStatsSync()
        val entity = stats.toEntity(id = 0)

        if (existing == null) {
            playerStatsDao.insertPlayerStats(entity)
        }
    }

    override suspend fun getUnlockedSkins(): List<String> {
        return unlockedSkinDao.getUnlockedSkinsSync()
            .map { it.skin_id }
    }

    override suspend fun unlockSkin(skinId: String): Boolean {
        val isUnlocked = unlockedSkinDao.isSkinUnlocked(skinId)
        return if (!isUnlocked) {
            val result = unlockedSkinDao.unlockSkin(
                UnlockedSkinEntity(skin_id = skinId)
            )
            result > 0
        } else {
            false
        }
    }

    override suspend fun getLoginStreak(): Int {
        return gamePreferences.getLoginStreak().first()
    }

    override suspend fun incrementLoginStreak(): Int {
        return gamePreferences.updateLoginStreak()
    }

    companion object {
        /**
         * Creates initial game state for new game.
         */
        fun createInitialGameState(): GameState {
            return GameState(
                status = GameStatus.READY,
                gravityWells = persistentListOf(),
                obstacles = persistentListOf(),
                score = 0,
                distance = 0f,
                sector = 1,
                streak = 0
            )
        }

        private const val DEFAULT_SCREEN_WIDTH = 1080f
        private const val DEFAULT_SCREEN_HEIGHT = 2340f
    }
}

// Extension functions for entity conversion

private fun PlayerStatsEntity.toDomain() = com.gravitywell.game.domain.entity.PlayerStats(
    totalGamesPlayed = total_games_played,
    totalDistance = total_distance,
    totalCollectibles = total_collectibles,
    perfectOrbits = perfect_orbits,
    longestStreak = longest_streak,
    averageScore = average_score,
    lastPlayedDate = last_played_date
)

private fun com.gravitywell.game.domain.entity.PlayerStats.toEntity(id: Int) = PlayerStatsEntity(
    id = id,
    total_games_played = totalGamesPlayed,
    total_distance = totalDistance,
    total_collectibles = totalCollectibles,
    perfect_orbits = perfectOrbits,
    longest_streak = longestStreak,
    total_score = (averageScore * 1).toInt(),
    games_for_average = 1,
    average_score = averageScore,
    login_streak = 0,
    last_login_date = "",
    last_played_date = lastPlayedDate
)
