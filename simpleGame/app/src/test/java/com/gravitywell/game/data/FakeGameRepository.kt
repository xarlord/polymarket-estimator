package com.gravitywell.game.data

import com.gravitywell.game.domain.entity.*
import com.gravitywell.game.domain.repository.GameRepository
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Fake implementation of GameRepository for testing.
 * Uses in-memory state instead of actual database.
 */
class FakeGameRepository : GameRepository {

    private val gameState = MutableStateFlow(createInitialState())
    private var highScore = 0
    private var loginStreak = 0
    private val unlockedSkins = mutableSetOf("default")
    private val playerStats = MutableStateFlow(PlayerStats())

    override fun observeGameState(): Flow<GameState> = gameState

    override suspend fun updateGameState(state: GameState) {
        gameState.value = state
    }

    override suspend fun resetGame(): GameState {
        val newState = createInitialState()
        gameState.value = newState
        return newState
    }

    override suspend fun getHighScore(): Int = highScore

    override suspend fun saveHighScore(score: Int): Boolean {
        return if (score > highScore) {
            highScore = score
            true
        } else {
            false
        }
    }

    override suspend fun getDailyPattern(): GravityPattern {
        return GravityPattern(
            seed = TEST_SEED,
            date = TEST_DATE,
            sector = 1,
            pattern = emptyList()
        )
    }

    override fun observePlayerStats(): Flow<PlayerStats> = playerStats

    override suspend fun updatePlayerStats(stats: PlayerStats) {
        playerStats.value = stats
    }

    override suspend fun getUnlockedSkins(): List<String> = unlockedSkins.toList()

    override suspend fun unlockSkin(skinId: String): Boolean {
        return if (skinId !in unlockedSkins) {
            unlockedSkins.add(skinId)
            true
        } else {
            false
        }
    }

    override suspend fun getLoginStreak(): Int = loginStreak

    override suspend fun incrementLoginStreak(): Int {
        loginStreak++
        return loginStreak
    }

    // Test helpers

    fun setHighScore(score: Int) {
        highScore = score
    }

    fun setLoginStreak(streak: Int) {
        loginStreak = streak
    }

    fun clearUnlockedSkins() {
        unlockedSkins.clear()
        unlockedSkins.add("default")
    }

    fun getCurrentState() = gameState.value

    private fun createInitialState() = GameState(
        status = GameStatus.READY,
        particle = Particle(
            x = 540f,
            y = 1170f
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
        const val TEST_SEED = 12345L
        const val TEST_DATE = "2026-02-06"
    }
}
