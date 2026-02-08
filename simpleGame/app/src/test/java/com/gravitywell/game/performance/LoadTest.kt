package com.gravitywell.game.performance

import com.gravitywell.game.data.FakeGameRepository
import com.gravitywell.game.domain.entity.*
import com.gravitywell.game.domain.usecase.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertTrue
import kotlin.time.measureTime

/**
 * Load and stress tests for extreme game conditions.
 * Tests system behavior under maximum load.
 */
@DisplayName("Load Tests")
class LoadTest {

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
    // Maximum Entity Load Tests
    // ============================================================

    @Nested
    @DisplayName("Maximum Entity Load")
    inner class MaximumEntityLoad {

        @Test
        fun `handles maximum gravity wells on screen`() = runTest {
            // Create maximum number of wells that could fit on screen
            val wells = mutableListOf<GravityWell>()
            for (x in 0..10) {
                for (y in 0..20) {
                    wells.add(
                        GravityWell(
                            id = "well_${x}_$y",
                            x = x * 100f,
                            y = y * 100f,
                            radius = 50f
                        )
                    )
                }
            }

            val gameState = GameState(
                status = GameStatus.PLAYING,
                gravityWells = wells
            )

            val time = measureTime {
                repeat(60) { // 1 second at 60fps
                    gamePhysics(gameState, 0.016f, 1080f, 2340f)
                }
            }

            assertTrue(time.inWholeMilliseconds < 1000,
                "Expected 231 wells for 1 second to take < 1 second, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `handles maximum obstacles on screen`() = runTest {
            // Create obstacle field
            val obstacles = mutableListOf<Obstacle>()
            for (x in 0..5) {
                for (y in 0..15) {
                    obstacles.add(
                        Obstacle(
                            id = "obs_${x}_$y",
                            x = x * 180f,
                            y = y * 150f,
                            width = 100f,
                            height = 100f
                        )
                    )
                }
            }

            val gameState = GameState(
                status = GameStatus.PLAYING,
                obstacles = obstacles
            )

            val time = measureTime {
                repeat(60) {
                    gamePhysics(gameState, 0.016f, 1080f, 2340f)
                }
            }

            assertTrue(time.inWholeMilliseconds < 1000,
                "Expected 96 obstacles for 1 second to take < 1 second, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `handles maximum collectibles on screen`() = runTest {
            // Create collectible field
            val collectibles = mutableListOf<Collectible>()
            for (x in 0..8) {
                for (y in 0..18) {
                    collectibles.add(
                        Collectible(
                            id = "col_${x}_$y",
                            x = x * 120f,
                            y = y * 120f,
                            radius = 25f,
                            points = 10
                        )
                    )
                }
            }

            val gameState = GameState(
                status = GameStatus.PLAYING,
                collectibles = collectibles
            )

            val time = measureTime {
                repeat(60) {
                    gamePhysics(gameState, 0.016f, 1080f, 2340f)
                }
            }

            assertTrue(time.inWholeMilliseconds < 1000,
                "Expected 171 collectibles for 1 second to take < 1 second, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `handles mixed entity overload`() = runTest {
            // All entities at maximum
            val wells = (1..50).map { i ->
                GravityWell("well$i", i * 20f, i * 30f, radius = 50f)
            }
            val obstacles = (1..30).map { i ->
                Obstacle("obs$i", i * 35f, i * 50f, 80f, 80f)
            }
            val collectibles = (1..70).map { i ->
                Collectible("col$i", i * 15f, i * 25f, 25f, 10)
            }

            val gameState = GameState(
                status = GameStatus.PLAYING,
                gravityWells = wells,
                obstacles = obstacles,
                collectibles = collectibles
            )

            val time = measureTime {
                repeat(60) {
                    gamePhysics(gameState, 0.016f, 1080f, 2340f)
                }
            }

            assertTrue(time.inWholeMilliseconds < 1500,
                "Expected 150 total entities for 1 second to take < 1.5 seconds, took ${time.inWholeMilliseconds}ms")
        }
    }

    // ============================================================
    // Rapid Input Stress Tests
    // ============================================================

    @Nested
    @DisplayName("Rapid Input Stress")
    inner class RapidInputStress {

        @Test
        fun `handles maximum tap frequency`() = runTest {
            // Simulate tapping as fast as possible (60 taps per second)
            val gameState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(gravityDirection = GravityDirection.DOWN)
            )

            val time = measureTime {
                repeat(600) { // 10 seconds at 60 taps/sec
                    val reversed = gameState.copy(
                        particle = gameState.particle.copy(
                            gravityDirection = if (gameState.particle.gravityDirection == GravityDirection.DOWN)
                                GravityDirection.UP else GravityDirection.DOWN
                        )
                    )
                    gamePhysics(reversed, 0.016f, 1080f, 2340f)
                }
            }

            assertTrue(time.inWholeMilliseconds < 2000,
                "Expected 600 rapid taps to take < 2 seconds, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `handles burst tap input`() = runTest {
            val gameState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(gravityDirection = GravityDirection.DOWN)
            )

            val time = measureTime {
                // Simulate burst of 100 taps in 1 second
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

            assertTrue(time.inWholeMilliseconds < 500,
                "Expected 100 burst taps to take < 500ms, took ${time.inWholeMilliseconds}ms")
        }
    }

    // ============================================================
    // Long Session Stress Tests
    // ============================================================

    @Nested
    @DisplayName("Long Session Stress")
    inner class LongSessionStress {

        @Test
        fun `handles 10 minute gameplay session`() = runTest {
            val gameState = GameState(
                status = GameStatus.PLAYING,
                gameTimeMillis = 0L
            )

            // Simulate 10 minutes at 60fps
            val frames = 10 * 60 * 60 // 36,000 frames

            val time = measureTime {
                repeat(frames) {
                    gamePhysics(gameState, 0.016f, 1080f, 2340f)
                }
            }

            // Should simulate 10 minutes in less than 30 seconds
            assertTrue(time.inWholeMilliseconds < 30000,
                "Expected 10 minute session to simulate in < 30 seconds, took ${time.inWholeMilliseconds / 1000} seconds")
        }

        @Test
        fun `handles progressive difficulty increase`() = runTest {
            var gameState = GameState(
                status = GameStatus.PLAYING,
                sector = 1,
                distance = 0f
            )

            val time = measureTime {
                // Simulate progressing through 50 sectors
                repeat(50) { sector ->
                    gameState = gameState.copy(
                        sector = sector + 1,
                        distance = (sector + 1) * 1000f
                    )

                    // Play 1 second in each sector
                    repeat(60) {
                        gamePhysics(gameState, 0.016f, 1080f, 2340f)
                    }
                }
            }

            // 50 seconds of gameplay should simulate quickly
            assertTrue(time.inWholeMilliseconds < 5000,
                "Expected 50 sector progression to take < 5 seconds, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `maintains performance over extended play`() = runTest {
            val gameState = GameState(
                status = GameStatus.PLAYING,
                gravityWells = listOf(
                    GravityWell("well1", 540f, 1200f, radius = 100f)
                )
            )

            val times = mutableListOf<Long>()

            // Measure performance over time
            repeat(10) { minute ->
                val time = measureTime {
                    repeat(3600) { // 1 minute at 60fps
                        gamePhysics(gameState, 0.016f, 1080f, 2340f)
                    }
                }
                times.add(time.inWholeMilliseconds)
            }

            // Performance should not degrade significantly
            val firstMinute = times.first()
            val lastMinute = times.last()

            assertTrue(lastMinute < firstMinute * 1.5,
                "Performance degraded: first minute=$firstMinute ms, last minute=$lastMinute ms (>1.5x slower)")
        }
    }

    // ============================================================
    // Data Accumulation Tests
    // ============================================================

    @Nested
    @DisplayName("Data Accumulation Tests")
    inner class DataAccumulationTests {

        @Test
        fun `handles massive score accumulation`() = runTest {
            var score = 0
            repeat(10000) {
                score += 1000
                repository.updateGameState(GameState(score = score))
            }

            val finalState = repository.observeGameState().first()
            assertTrue(finalState.score == 10_000_000,
                "Should handle massive score accumulation")
        }

        @Test
        fun `handles extensive gameplay stats`() = runTest {
            val stats = PlayerStats(
                totalGamesPlayed = 10000,
                totalDistance = 5_000_000f,
                totalCollectibles = 500_000,
                perfectOrbits = 50_000,
                longestStreak = 10_000,
                averageScore = 500_000f
            )

            repository.updatePlayerStats(stats)

            val retrieved = repository.observePlayerStats().first()
            assertTrue(retrieved.totalGamesPlayed == 10000)
            assertTrue(retrieved.totalDistance == 5_000_000f)
            assertTrue(retrieved.totalCollectibles == 500_000)
        }

        @Test
        fun `handles many unlocked skins`() = runTest {
            // Unlock 1000 different skins
            repeat(1000) { i ->
                repository.unlockSkin("skin_$i")
            }

            val skins = repository.getUnlockedSkins()
            assertTrue(skins.size == 1000,
                "Should handle 1000 unlocked skins")
        }

        @Test
        fun `data size remains bounded`() = runTest {
            val initialMemory = getMemoryUsage()

            // Perform lots of operations
            repeat(10000) { i ->
                repository.updateGameState(
                    GameState(
                        score = i,
                        distance = i * 100f,
                        sector = i % 100
                    )
                )
            }

            repeat(1000) { i ->
                repository.saveHighScore(i * 100)
            }

            repeat(1000) { i ->
                repository.updatePlayerStats(
                    PlayerStats(
                        totalGamesPlayed = i,
                        totalDistance = i * 500f
                    )
                )
            }

            val finalMemory = getMemoryUsage()
            val increase = finalMemory - initialMemory

            // Memory increase should be reasonable (< 100MB for 12,000 operations)
            assertTrue(increase < 100_000_000,
                "Memory increase ($increase bytes) should be < 100MB for 12,000 operations")
        }
    }

    // ============================================================
    // Boundary Stress Tests
    // ============================================================

    @Nested
    @DisplayName("Boundary Stress Tests")
    inner class BoundaryStressTests {

        @Test
        fun `handles particle at screen boundaries`() = runTest {
            val boundaryPositions = listOf(
                Particle(x = 0f, y = 0f),
                Particle(x = 1080f, y = 0f),
                Particle(x = 0f, y = 2340f),
                Particle(x = 1080f, y = 2340f),
                Particle(x = 540f, y = 1170f) // Center
            )

            val time = measureTime {
                boundaryPositions.forEach { particle ->
                    repeat(60) {
                        val gameState = GameState(
                            status = GameStatus.PLAYING,
                            particle = particle
                        )
                        gamePhysics(gameState, 0.016f, 1080f, 2340f)
                    }
                }
            }

            assertTrue(time.inWholeMilliseconds < 1000,
                "Expected boundary tests to take < 1 second, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `handles extreme velocity values`() = runTest {
            val extremeVelocities = listOf(
                Particle(x = 540f, y = 1000f, vx = -10000f, vy = -10000f),
                Particle(x = 540f, y = 1000f, vx = 10000f, vy = 10000f),
                Particle(x = 540f, y = 1000f, vx = 0f, vy = -5000f),
                Particle(x = 540f, y = 1000f, vx = 5000f, vy = 0f)
            )

            extremeVelocities.forEach { particle ->
                val gameState = GameState(
                    status = GameStatus.PLAYING,
                    particle = particle
                )

                // Should not crash with extreme velocities
                gamePhysics(gameState, 0.016f, 1080f, 2340f)
            }

            assertTrue(true, "Should handle extreme velocity values without crashing")
        }

        @Test
        fun `handles minimum and maximum entity sizes`() = runTest {
            val tinyEntities = listOf(
                GravityWell("tiny", 540f, 1000f, radius = 1f),
                Obstacle("tiny", 540f, 1000f, 1f, 1f),
                Collectible("tiny", 540f, 1000f, radius = 1f, points = 1)
            )

            val hugeEntities = listOf(
                GravityWell("huge", 540f, 1000f, radius = 1000f),
                Obstacle("huge", 540f, 1000f, 1000f, 1000f),
                Collectible("huge", 540f, 1000f, radius = 500f, points = 1000)
            )

            tinyEntities.forEach { entity ->
                when (entity) {
                    is GravityWell -> {
                        val gameState = GameState(gravityWells = listOf(entity))
                        gamePhysics(gameState, 0.016f, 1080f, 2340f)
                    }
                    is Obstacle -> {
                        val gameState = GameState(obstacles = listOf(entity))
                        gamePhysics(gameState, 0.016f, 1080f, 2340f)
                    }
                    is Collectible -> {
                        val gameState = GameState(collectibles = listOf(entity))
                        gamePhysics(gameState, 0.016f, 1080f, 2340f)
                    }
                }
            }

            hugeEntities.forEach { entity ->
                when (entity) {
                    is GravityWell -> {
                        val gameState = GameState(gravityWells = listOf(entity))
                        gamePhysics(gameState, 0.016f, 1080f, 2340f)
                    }
                    is Obstacle -> {
                        val gameState = GameState(obstacles = listOf(entity))
                        gamePhysics(gameState, 0.016f, 1080f, 2340f)
                    }
                    is Collectible -> {
                        val gameState = GameState(collectibles = listOf(entity))
                        gamePhysics(gameState, 0.016f, 1080f, 2340f)
                    }
                }
            }

            assertTrue(true, "Should handle extreme entity sizes without crashing")
        }
    }

    // ============================================================
    // Recovery Tests
    // ============================================================

    @Nested
    @DisplayName("Recovery from Stress Conditions")
    inner class RecoveryTests {

        @Test
        fun `recovers after heavy load`() = runTest {
            // Apply heavy load
            val manyWells = (1..100).map {
                GravityWell("well$it", it * 10f, it * 20f, radius = 50f)
            }

            val gameState = GameState(
                status = GameStatus.PLAYING,
                gravityWells = manyWells
            )

            repeat(1000) {
                gamePhysics(gameState, 0.016f, 1080f, 2340f)
            }

            // Now test normal performance
            val normalState = GameState(
                status = GameStatus.PLAYING,
                gravityWells = listOf(
                    GravityWell("well1", 540f, 1200f, radius = 100f)
                )
            )

            val time = measureTime {
                repeat(60) {
                    gamePhysics(normalState, 0.016f, 1080f, 2340f)
                }
            }

            assertTrue(time.inWholeMilliseconds < 100,
                "Should recover to normal performance after heavy load, took ${time.inWholeMilliseconds}ms")
        }

        @Test
        fun `maintains consistency after stress`() = runTest {
            // Stress the system
            repeat(1000) { i ->
                repository.updateGameState(GameState(score = i))
            }

            // Verify consistency
            val finalState = repository.observeGameState().first()
            assertTrue(finalState.score == 999,
                "State should remain consistent after stress")
        }
    }

    // ============================================================
    // Helper Functions
    // ============================================================

    private fun getMemoryUsage(): Long {
        val runtime = Runtime.getRuntime()
        runtime.gc()
        return runtime.totalMemory() - runtime.freeMemory()
    }
}
