package com.gravitywell.game.performance

import com.gravitywell.game.data.FakeGameRepository
import com.gravitywell.game.domain.entity.*
import com.gravitywell.game.domain.usecase.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.TimeSource
import kotlin.time.measureTime

/**
 * Performance and stress tests for game systems.
 * Tests ensure of game performs well under various load conditions.
 */
@DisplayName("Performance Tests")
class PerformanceTestFixed {

    private lateinit var repository: FakeGameRepository
    private lateinit var gamePhysicsUseCase: GamePhysicsUseCase

    @BeforeEach
    fun setup() {
        repository = FakeGameRepository()
        gamePhysicsUseCase = GamePhysicsUseCase(repository)
    }

    // ============================================================
    // Extreme Value Tests - FIXED VERSION
    // ============================================================

    @Test
    fun `can handle extreme distance values`() = runTest {
        val extremeDistance = Float.MAX_VALUE

        // Update repository THEN observe (not observe first)
        repository.updateGameState(GameState(distance = extremeDistance))

        // Use drop(1) to skip initial state with zeros, then get first()
        val retrieved = repository.observeGameState().drop(1).first()

        assertEquals(extremeDistance, retrieved.distance)
    }

    @Test
    fun `can handle extreme sector values`() = runTest {
        val extremeSector = 1000

        repository.updateGameState(GameState(sector = extremeSector))

        val retrieved = repository.observeGameState().drop(1).first()
        assertEquals(extremeSector, retrieved.sector)
    }

    @Test
    fun `can handle maximum streak values`() = runTest {
        val maximumStreak = 1000

        repository.updateGameState(GameState(streak = maximumStreak))

        val retrieved = repository.observeGameState().drop(1).first()
        assertEquals(maximumStreak, retrieved.streak)
    }

    // ============================================================
    // Existing Tests (kept from original)
    // ============================================================

    @Test
    fun `can handle very long game sessions`() = runTest {
        val gameState = GameState(
            status = GameStatus.PLAYING,
            gameTimeMillis = 0L
        )

        val time = measureTime {
            // Simulate 1 hour of gameplay (at 60 FPS)
            repeat(216000) { // 60fps * 3600 seconds
                gamePhysics(gameState, 0.016f, 1080f, 2340f)
            }
        }

        // Should complete in reasonable time (< 5 seconds for 1 hour simulation)
        assertTrue(time.inWholeMilliseconds < 5000,
                "Expected 1 hour simulation to take < 5 seconds, took ${time.inWholeMilliseconds}ms")
    }

    @Test
    fun `can handle rapid game start and stop cycles`() = runTest {
        val resetGame = ResetGameUseCase(repository)
        val startGame = StartGameUseCase(repository)

        val time = measureTime {
            repeat(1000) {
                val started = startGame(GameState())
                gamePhysics(started, 0.016f, 1080f, 2340f)
                resetGame()
            }
        }

        assertTrue(time.inWholeMilliseconds < 5000,
                "Expected 1000 start/stop cycles to take < 5 seconds, took ${time.inWholeMilliseconds}ms")
    }

    @Test
    fun `can handle simultaneous state updates and reads`() = runTest {
        val gameState = GameState(status = GameStatus.PLAYING)

        val time = measureTime {
            // Simulate concurrent operations
            repeat(100) { i ->
                repository.updateGameState(GameState(score = i))
                repository.observeGameState().first()
            }
        }

        assertTrue(time.inWholeMilliseconds < 100,
                "Expected 100 concurrent operations to take < 100ms, took ${time.inWholeMilliseconds}ms")
    }

    @Test
    fun `can handle mixed physics and state updates`() = runTest {
        val gameState = GameState(status = GameStatus.PLAYING)

        val time = measureTime {
            repeat(500) { i ->
                gamePhysics(gameState, 0.016f, 1080f, 2340f)
                repository.updateGameState(GameState(score = i))
            }
        }

        assertTrue(time.inWholeMilliseconds < 200,
                "Expected 500 mixed operations to take < 200ms, took ${time.inWholeMilliseconds}ms")
    }

    // ============================================================
    // Concurrent Operations
    // ============================================================

    @Nested
    @DisplayName("Concurrent Operations")
    inner class ConcurrentOperations {

        @Test
        fun `can handle simultaneous state updates and reads - working version`() = runTest {
            val gameState = GameState(status = GameStatus.PLAYING)

            val time = measureTime {
                // Simulate concurrent operations
                repeat(100) { i ->
                    repository.updateGameState(GameState(score = i))
                    repository.observeGameState().first()
                }
            }

            assertTrue(time.inWholeMilliseconds < 100,
                        "Expected 100 concurrent operations to take < 100ms, took ${time.inWholeMilliseconds}ms")
        }
    }
}
