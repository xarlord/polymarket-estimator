package com.gravitywell.game.performance

import com.gravitywell.game.data.FakeGameRepository
import com.gravitywell.game.domain.entity.*
import com.gravitywell.game.domain.usecase.*
import kotlinx.coroutines.Dispatchers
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
 * Tests ensure the game performs well under various load conditions.
 */
@DisplayName("Performance Tests")
class PerformanceTest {

    private lateinit var repository: FakeGameRepository
    private lateinit var gamePhysics: GamePhysicsUseCase
    private lateinit var obstacleGenerator: ObstacleGeneratorUseCase

    companion object {
        private val testDispatcher = UnconfinedTestDispatcher()

        @BeforeAll
        @JvmStatic
        fun setupDispatchers() {
            Dispatchers.setMain(testDispatcher)
        }

        @AfterAll
        @JvmStatic
        fun tearDownDispatchers() {
            Dispatchers.resetMain()
        }
    }

    @BeforeEach
    fun setup() {
        repository = FakeGameRepository()
        obstacleGenerator = ObstacleGeneratorUseCase(repository)
        gamePhysics = GamePhysicsUseCase(repository, obstacleGenerator)
    }

    // ============================================================
    // Game Physics Performance
    // ============================================================

    @Nested
    @DisplayName("Game Physics Performance")
    inner class GamePhysicsPerformance {

        @Test
        fun `can handle 1000 physics updates within 100ms`() = runTest {
            val gameState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(x = 540f, y = 1000f),
                gravityWells = listOf(
                    GravityWell("well1", 500f, 1100f, radius = 100f)
                )
            )

            val time = measureTime {
                repeat(1000) {
                    gamePhysics(gameState, 0.016f, 1080f, 2340f)
                }
            }

            assertTrue(time.inWholeMilliseconds < 100,
                "Expected 1000 updates to take < 100ms, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `can handle rapid gravity reversals without lag`() = runTest {
            val gameState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(x = 540f, y = 1000f)
            )

            val time = measureTime {
                repeat(100) {
                    val reversed = gameState.copy(
                        particle = gameState.particle.copy(
                            gravityDirection = if (gameState.particle.gravityDirection == GravityDirection.DOWN)
                                GravityDirection.UP else GravityDirection.DOWN
                        )
                    )
                    gamePhysics(reversed, 0.016f, 1080f, 2340f)
                }
            }

            assertTrue(time.inWholeMilliseconds < 50,
                "Expected 100 reversals to take < 50ms, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `maintains consistent performance with many gravity wells`() = runTest {
            val wells = (1..50).map { i ->
                GravityWell("well$i", 100f + i * 20f, 500f + i * 30f, radius = 80f)
            }

            val gameState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(x = 540f, y = 1000f),
                gravityWells = wells
            )

            val time = measureTime {
                repeat(100) {
                    gamePhysics(gameState, 0.016f, 1080f, 2340f)
                }
            }

            assertTrue(time.inWholeMilliseconds < 200,
                "Expected 100 updates with 50 wells to take < 200ms, took ${time.inWholeMilliseconds}ms")
        }
    }

    // ============================================================
    // Obstacle Generation Performance
    // ============================================================

    @Nested
    @DisplayName("Obstacle Generation Performance")
    inner class ObstacleGenerationPerformance {

        @Test
        fun `can generate maximum obstacle density quickly`() = runTest {
            val gameState = GameState(
                status = GameStatus.PLAYING,
                sector = 10, // High difficulty sector
                distance = 50000f // Long distance
            )

            val time = measureTime {
                repeat(100) {
                    obstacleGenerator(gameState)
                }
            }

            assertTrue(time.inWholeMilliseconds < 500,
                "Expected 100 obstacle generations to take < 500ms, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `obstacle generation doesn't degrade over time`() = runTest {
            val gameState = GameState(
                status = GameStatus.PLAYING,
                distance = 1000f
            )

            val times = mutableListOf<Long>()

            // Generate obstacles over many "sectors"
            repeat(10) { sector ->
                val sectorState = gameState.copy(sector = sector + 1, distance = (sector + 1) * 1000f)

                val time = measureTime {
                    repeat(10) {
                        obstacleGenerator(sectorState)
                    }
                }
                times.add(time.inWholeMilliseconds)
            }

            // Last generation shouldn't be significantly slower than first
            val firstGen = times.first()
            val lastGen = times.last()

            assertTrue(lastGen < firstGen * 2,
                "Last generation ($lastGen ms) should not be > 2x slower than first ($firstGen ms)")
        }
    }

    // ============================================================
    // State Update Performance
    // ============================================================

    @Nested
    @DisplayName("State Update Performance")
    inner class StateUpdatePerformance {

        @Test
        fun `can handle rapid score updates`() = runTest {
            val time = measureTime {
                repeat(1000) { i ->
                    repository.updateGameState(GameState(score = i))
                }
            }

            assertTrue(time.inWholeMilliseconds < 100,
                "Expected 1000 score updates to take < 100ms, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `can handle rapid particle position updates`() = runTest {
            val time = measureTime {
                repeat(1000) { i ->
                    repository.updateGameState(
                        GameState(
                            particle = Particle(x = 540f, y = 1000f + i)
                        )
                    )
                }
            }

            assertTrue(time.inWholeMilliseconds < 150,
                "Expected 1000 position updates to take < 150ms, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `can handle complex state updates`() = runTest {
            val wells = (1..20).map { i ->
                GravityWell("well$i", x = i * 50f, y = i * 60f, radius = 80f)
            }

            val time = measureTime {
                repeat(500) { i ->
                    repository.updateGameState(
                        GameState(
                            score = i * 10,
                            distance = i * 100f,
                            sector = i / 100,
                            streak = i % 10,
                            gravityWells = wells
                        )
                    )
                }
            }

            assertTrue(time.inWholeMilliseconds < 200,
                "Expected 500 complex updates to take < 200ms, took ${time.inWholeMilliseconds}ms")
        }
    }

    // ============================================================
    // Memory Stress Tests
    // ============================================================

    @Nested
    @DisplayName("Memory Stress Tests")
    inner class MemoryStressTests {

        @Test
        fun `can handle repeated game sessions without memory bloat`() = runTest {
            val initialMemory = getMemoryUsage()

            repeat(100) {
                // Start game
                val gameState = GameState(status = GameStatus.PLAYING)
                repository.updateGameState(gameState)

                // Simulate gameplay
                repeat(100) { i ->
                    gamePhysics(gameState, 0.016f, 1080f, 2340f)
                }

                // End game
                repository.resetGame()
            }

            val finalMemory = getMemoryUsage()
            val memoryIncrease = finalMemory - initialMemory

            // Memory increase should be minimal (less than 50MB)
            assertTrue(memoryIncrease < 50_000_000,
                "Memory increase ($memoryIncrease bytes) should be < 50MB after 100 sessions")
        }

        @Test
        fun `can handle many collectibles without memory issues`() = runTest {
            val initialMemory = getMemoryUsage()

            val collectibles = (1..1000).map { i ->
                Collectible(
                    id = "collectible_$i",
                    x = (i % 20) * 100f,
                    y = (i / 20) * 50f,
                    radius = 30f,
                    points = 10
                )
            }

            val gameState = GameState(
                status = GameStatus.PLAYING,
                collectibles = collectibles
            )

            repeat(100) {
                gamePhysics(gameState, 0.016f, 1080f, 2340f)
            }

            val finalMemory = getMemoryUsage()
            val memoryIncrease = finalMemory - initialMemory

            assertTrue(memoryIncrease < 10_000_000,
                "Memory increase ($memoryIncrease bytes) should be < 10MB with 1000 collectibles")
        }

        @Test
        fun `can handle extensive obstacle arrays`() = runTest {
            val initialMemory = getMemoryUsage()

            val obstacles = (1..500).map { i ->
                Obstacle(
                    id = "obstacle_$i",
                    x = (i % 10) * 200f,
                    y = i * 20f,
                    width = 80f,
                    height = 80f
                )
            }

            val gameState = GameState(
                status = GameStatus.PLAYING,
                obstacles = obstacles
            )

            repeat(50) {
                gamePhysics(gameState, 0.016f, 1080f, 2340f)
            }

            val finalMemory = getMemoryUsage()
            val memoryIncrease = finalMemory - initialMemory

            assertTrue(memoryIncrease < 20_000_000,
                "Memory increase ($memoryIncrease bytes) should be < 20MB with 500 obstacles")
        }
    }

    // ============================================================
    // Data Persistence Performance
    // ============================================================

    @Nested
    @DisplayName("Data Persistence Performance")
    inner class DataPersistencePerformance {

        @Test
        fun `high score save is fast`() = runTest {
            val time = measureTime {
                repeat(100) { i ->
                    repository.saveHighScore(i * 100)
                }
            }

            assertTrue(time.inWholeMilliseconds < 100,
                "Expected 100 high score saves to take < 100ms, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `player stats update is fast`() = runTest {
            val time = measureTime {
                repeat(100) { i ->
                    repository.updatePlayerStats(
                        PlayerStats(
                            totalGamesPlayed = i,
                            totalDistance = i * 100f,
                            totalCollectibles = i * 5
                        )
                    )
                }
            }

            assertTrue(time.inWholeMilliseconds < 150,
                "Expected 100 stats updates to take < 150ms, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `skin unlock is fast`() = runTest {
            val time = measureTime {
                repeat(50) { i ->
                    repository.unlockSkin("skin_$i")
                }
            }

            assertTrue(time.inWholeMilliseconds < 50,
                "Expected 50 skin unlocks to take < 50ms, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `retrieving data is fast`() = runTest {
            // Setup data
            repository.saveHighScore(10000)
            repository.updatePlayerStats(
                PlayerStats(totalGamesPlayed = 100, totalDistance = 10000f)
            )

            val time = measureTime {
                repeat(1000) {
                    repository.getHighScore()
                    repository.observePlayerStats()
                }
            }

            assertTrue(time.inWholeMilliseconds < 100,
                "Expected 1000 retrievals to take < 100ms, took ${time.inWholeMilliseconds}ms")
        }
    }

    // ============================================================
    // Collision Detection Performance
    // ============================================================

    @Nested
    @DisplayName("Collision Detection Performance")
    inner class CollisionDetectionPerformance {

        @Test
        fun `can detect collisions with many wells efficiently`() = runTest {
            val wells = (1..100).map { i ->
                GravityWell("well$i", i * 10f, i * 20f, radius = 50f)
            }

            val particle = Particle(x = 500f, y = 1000f, radius = 10f)

            val time = measureTime {
                repeat(1000) {
                    wells.forEach { well ->
                        particle.collidesWith(well)
                    }
                }
            }

            assertTrue(time.inWholeMilliseconds < 200,
                "Expected 1000*100 collision checks to take < 200ms, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `can detect collisions with many obstacles efficiently`() = runTest {
            val obstacles = (1..200).map { i ->
                Obstacle("obs_$i", i * 5f, i * 10f, 80f, 80f)
            }

            val particle = Particle(x = 500f, y = 1000f, radius = 10f)

            val time = measureTime {
                repeat(1000) {
                    obstacles.forEach { obstacle ->
                        particle.collidesWith(obstacle)
                    }
                }
            }

            assertTrue(time.inWholeMilliseconds < 300,
                "Expected 1000*200 collision checks to take < 300ms, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `can detect collectible collisions efficiently`() = runTest {
            val collectibles = (1..500).map { i ->
                Collectible("col_$i", i * 2f, i * 4f, 30f, 10)
            }

            val particle = Particle(x = 500f, y = 1000f, radius = 10f)

            val time = measureTime {
                repeat(500) {
                    collectibles.forEach { collectible ->
                        particle.collidesWith(collectible)
                    }
                }
            }

            assertTrue(time.inWholeMilliseconds < 200,
                "Expected 500*500 collision checks to take < 200ms, took ${time.inWholeMilliseconds}ms")
        }
    }

    // ============================================================
    // Stress Tests
    // ============================================================

    @Nested
    @DisplayName("Stress Tests")
    inner class StressTests {

        @Test
        fun `can handle extreme score values`() = runTest {
            val extremeScore = Int.MAX_VALUE

            repository.updateGameState(GameState(score = extremeScore))

            val retrieved = repository.observeGameState().first()
            assertEquals(extremeScore, retrieved.score)
        }

        @Test
        fun `can handle extreme distance values`() = runTest {
            val extremeDistance = Float.MAX_VALUE

            repository.updateGameState(GameState(distance = extremeDistance))

            val retrieved = repository.observeGameState().first()
            assertEquals(extremeDistance, retrieved.distance)
        }

        @Test
        fun `can handle extreme sector values`() = runTest {
            val extremeSector = 1000

            repository.updateGameState(GameState(sector = extremeSector))

            val retrieved = repository.observeGameState().first()
            assertEquals(extremeSector, retrieved.sector)
        }

        @Test
        fun `can handle maximum streak values`() = runTest {
            val maximumStreak = 1000

            repository.updateGameState(GameState(streak = maximumStreak))

            val retrieved = repository.observeGameState().first()
            assertEquals(maximumStreak, retrieved.streak)
        }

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
    }

    // ============================================================
    // Concurrent Operations
    // ============================================================

    @Nested
    @DisplayName("Concurrent Operations")
    inner class ConcurrentOperations {

        @Test
        fun `can handle simultaneous state updates and reads`() = runTest {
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
    }

    // ============================================================
    // Helper Functions
    // ============================================================

    private fun getMemoryUsage(): Long {
        val runtime = Runtime.getRuntime()
        runtime.gc() // Suggest garbage collection before measuring
        return runtime.totalMemory() - runtime.freeMemory()
    }
}
