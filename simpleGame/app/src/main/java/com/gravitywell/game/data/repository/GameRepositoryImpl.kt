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
                pattern = emptyList() // Pattern would be deserialized from JSON
            )
        } else {
            // Generate new pattern for today
            val newSeed = System.currentTimeMillis()
            val newPattern = DailyPatternEntity(
                date = today,
                seed = newSeed,
                sector = 1,
                pattern_data = "" // Would serialize pattern to JSON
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

    override fun observecom.gravitywell.game.domain.entity.PlayerStats(): Flow<com.gravitywell.game.domain.entity.PlayerStats> {
        return playerStatsDao.getcom.gravitywell.game.domain.entity.PlayerStats()
            .map { entity ->
                entity?.toDomain() ?: com.gravitywell.game.domain.entity.PlayerStats()
            }
    }

    override suspend fun updatePlayerStats(stats: com.gravitywell.game.domain.entity.PlayerStats) {
        // Create or update player stats entity
        val existing = playerStatsDao.getPlayerStatsSync()
        val entity = stats.toEntity(id = 0)

        if (existing == null) {
            playerStatsDao.insertPlayerStats(entity)
        }
        // For updates, we use individual methods to handle increments properly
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

    /**
     * Records a completed game and updates stats.
     */
    suspend fun recordGame(
        score: Int,
        distance: Float,
        collectibles: Int,
        perfectOrbits: Int,
        streak: Int
    ) {
        val existing = playerStatsDao.getPlayerStatsSync()
        val isNewHighScore = saveHighScore(score)

        if (existing == null) {
            // First game - create initial stats
            val stats = PlayerStatsEntity(
                total_games_played = 1,
                total_distance = distance,
                total_collectibles = collectibles,
                perfect_orbits = perfectOrbits,
                longest_streak = streak,
                total_score = score,
                games_for_average = 1,
                average_score = score.toFloat(),
                login_streak = incrementLoginStreak(),
                last_login_date = gamePreferences.getTodayDate(),
                last_played_date = gamePreferences.getTodayDate()
            )
            playerStatsDao.insertPlayerStats(stats)
        } else {
            // Update existing stats
            playerStatsDao.incrementGamesPlayed()
            playerStatsDao.addDistance(distance)
            playerStatsDao.incrementCollectibles()
            if (perfectOrbits > 0) playerStatsDao.incrementPerfectOrbits()
            playerStatsDao.updateLongestStreak(streak)
            playerStatsDao.updateAverageScore(score)
            playerStatsDao.updateLastPlayedDate(gamePreferences.getTodayDate())

            if (isNewHighScore) {
                incrementLoginStreak()
            }
        }
    }

    private fun createInitialGameState() = GameState(
        status = GameStatus.READY,
        particle = Particle(
            x = DEFAULT_SCREEN_WIDTH / 2,
            y = DEFAULT_SCREEN_HEIGHT / 2
        ),
        gravityWells = persistentListOf(),
        obstacles = persistentListOf(),
        score = 0,
        distance = 0f,
        sector = 1,
        streak = 0,
        particlesCollected = 0,
        gameTimeMillis = 0L
    )

    private companion object {
        const val DEFAULT_SCREEN_WIDTH = 1080f
        const val DEFAULT_SCREEN_HEIGHT = 2340f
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
    total_score = (averageScore * 1).toInt(), // Approximate
    games_for_average = 1,
    average_score = averageScore,
    login_streak = 0,
    last_login_date = "",
    last_played_date = lastPlayedDate
)
