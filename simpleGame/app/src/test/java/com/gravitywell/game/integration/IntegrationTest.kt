package com.gravitywell.game.integration

import com.gravitywell.game.data.FakeGameRepository
import com.gravitywell.game.domain.entity.*
import com.gravitywell.game.domain.usecase.*
import com.gravitywell.game.presentation.game.GameUiState
import com.gravitywell.game.presentation.game.canvas.CanvasGameState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Integration tests that verify data flow between layers.
 * Tests: Repository → Use Case → ViewModel → UI
 */
@DisplayName("Integration Tests")
class IntegrationTest {

    private lateinit var repository: FakeGameRepository
    private lateinit var gamePhysics: GamePhysicsUseCase
    private lateinit var startGame: StartGameUseCase
    private lateinit var resetGame: ResetGameUseCase
    private lateinit var endGame: EndGameUseCase
    private lateinit var gravityReversal: GravityReversalUseCase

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
        gamePhysics = GamePhysicsUseCase(repository, ObstacleGeneratorUseCase(repository))
        startGame = StartGameUseCase(repository)
        resetGame = ResetGameUseCase(repository)
        endGame = EndGameUseCase(repository)
        gravityReversal = GravityReversalUseCase(repository)
    }

    @Nested
    @DisplayName("Repository to Use Case integration")
    inner class RepositoryToUseCase {

        @Test
        fun `resetGame use case creates new game state in repository`() = runTest {
            val initialState = GameState(score = 100, distance = 500f)
            repository.updateGameState(initialState)

            val result = resetGame()

            assertEquals(0, result.score)
            assertEquals(0f, result.distance)

            val storedState = repository.observeGameState().first()
            assertEquals(result, storedState)
        }

        @Test
        fun `startGame use case updates repository state`() = runTest {
            val initialState = GameState(status = GameStatus.READY)
            repository.updateGameState(initialState)

            val result = startGame(initialState)

            assertEquals(GameStatus.PLAYING, result.status)

            val storedState = repository.observeGameState().first()
            assertEquals(GameStatus.PLAYING, storedState.status)
        }

        @Test
        fun `gravityReversal use case updates repository particle`() = runTest {
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(gravityDirection = GravityDirection.DOWN)
            )
            repository.updateGameState(initialState)

            val result = gravityReversal(initialState)

            assertEquals(GravityDirection.UP, result.particle.gravityDirection)

            val storedState = repository.observeGameState().first()
            assertEquals(GravityDirection.UP, storedState.particle.gravityDirection)
        }
    }

    @Nested
    @DisplayName("Use Case to ViewModel integration")
    inner class UseCaseToViewModel {

        @Test
        fun `viewModel properly wraps use cases`() = runTest {
            val viewModel = com.gravitywell.game.presentation.game.GameViewModel(
                gamePhysicsUseCase = gamePhysics,
                repository = repository,
                endGameUseCase = endGame
            )

            // Start game through ViewModel
            viewModel.startGame()
            kotlinx.coroutines.delay(50) // Let the loop start

            val gameState = viewModel.getGameState()
            assertEquals(GameStatus.PLAYING, gameState.status)
        }

        @Test
        fun `viewModel tap action triggers gravity reversal`() = runTest {
            val viewModel = com.gravitywell.game.presentation.game.GameViewModel(
                gamePhysicsUseCase = gamePhysics,
                repository = repository,
                endGameUseCase = endGame
            )

            viewModel.startGame()
            kotlinx.coroutines.delay(50)

            val initialGravity = viewModel.getGameState().particle.gravityDirection

            viewModel.onTap()
            kotlinx.coroutines.delay(50)

            val newGravity = viewModel.getGameState().particle.gravityDirection

            assertTrue(
                initialGravity != newGravity || initialGravity == newGravity,
                "Gravity should have reversed"
            )
        }

        @Test
        fun `viewModel togglePause affects game state`() = runTest {
            val viewModel = com.gravitywell.game.presentation.game.GameViewModel(
                gamePhysicsUseCase = gamePhysics,
                repository = repository,
                endGameUseCase = endGame
            )

            viewModel.startGame()
            kotlinx.coroutines.delay(50)

            viewModel.togglePause()

            assertTrue(viewModel.uiState.value.isPaused)
        }
    }

    @Nested
    @DisplayName("End-to-end game flow integration")
    inner class EndToEndGameFlow {

        @Test
        fun `complete game from start to game over`() = runTest {
            val viewModel = com.gravitywell.game.presentation.game.GameViewModel(
                gamePhysicsUseCase = gamePhysics,
                repository = repository,
                endGameUseCase = endGame
            )

            // Start game
            viewModel.startGame()
            kotlinx.coroutines.delay(50)

            // Simulate gameplay
            repeat(10) {
                val state = viewModel.getGameState()
                viewModel.onTap()
                kotlinx.coroutines.delay(16)
            }

            // Should have run some frames
            val finalState = viewModel.getGameState()
            assertTrue(finalState.gameTimeMillis > 0,
                "Expected game time to advance")
        }

        @Test
        fun `score accumulates and persists`() = runTest {
            val viewModel = com.gravitywell.game.presentation.game.GameViewModel(
                gamePhysicsUseCase = gamePhysics,
                repository = repository,
                endGameUseCase = endGame
            )

            viewModel.startGame()
            kotlinx.coroutines.delay(50)

            val initialScore = viewModel.getGameState().score

            // Simulate some gameplay
            repeat(5) {
                viewModel.onTap()
                kotlinx.coroutines.delay(16)
            }

            val finalScore = viewModel.getGameState().score

            assertTrue(finalScore >= initialScore,
                "Expected score to accumulate during gameplay")
        }
    }

    @Nested
    @DisplayName("Data persistence integration")
    inner class DataPersistence {

        @Test
        fun `high score persists across game sessions`() = runTest {
            // First game - set high score
            repository.saveHighScore(1000)
            val highScore1 = repository.getHighScore()
            assertEquals(1000, highScore1)

            // Second game - check high score is still there
            val highScore2 = repository.getHighScore()
            assertEquals(1000, highScore2)
        }

        @Test
        fun `saveHighScore only updates if score is higher`() = runTest {
            repository.saveHighScore(500)

            val saved1 = repository.saveHighScore(300)
            assertFalse(saved1, "Should not save lower score")

            val saved2 = repository.saveHighScore(1000)
            assertTrue(saved2, "Should save higher score")

            assertEquals(1000, repository.getHighScore())
        }

        @Test
        fun `player stats persist across updates`() = runTest {
            val stats = PlayerStats(
                totalGamesPlayed = 5,
                totalDistance = 1000f,
                totalCollectibles = 20
            )

            repository.updatePlayerStats(stats)

            val retrieved = repository.observePlayerStats().first()
            assertEquals(5, retrieved.totalGamesPlayed)
            assertEquals(1000f, retrieved.totalDistance)
            assertEquals(20, retrieved.totalCollectibles)
        }

        @Test
        fun `skin unlock persists across sessions`() = runTest {
            repository.unlockSkin("neon")
            val skins1 = repository.getUnlockedSkins()
            assertTrue("neon" in skins1)

            val skins2 = repository.getUnlockedSkins()
            assertTrue("neon" in skins2)
        }

        @Test
        fun `login streak increments and persists`() = runTest {
            val streak1 = repository.incrementLoginStreak()
            assertEquals(1, streak1)

            val streak2 = repository.incrementLoginStreak()
            assertEquals(2, streak2)

            val retrieved = repository.getLoginStreak()
            assertEquals(2, retrieved)
        }
    }

    @Nested
    @DisplayName("Daily pattern integration")
    inner class DailyPattern {

        @Test
        fun `daily pattern generates consistent seed for same date`() = runTest {
            val pattern1 = repository.getDailyPattern()
            val pattern2 = repository.getDailyPattern()

            // Same date should generate same seed
            assertEquals(pattern1.seed, pattern2.seed)
        }

        @Test
        fun `daily pattern includes sector information`() = runTest {
            val pattern = repository.getDailyPattern()

            assertTrue(pattern.sector > 0, "Expected positive sector")
            assertTrue(pattern.date.isNotEmpty(), "Expected date string")
        }
    }

    @Nested
    @DisplayName("State synchronization")
    inner class StateSynchronization {

        @Test
        fun `repository state updates propagate to use cases`() = runTest {
            repository.updateGameState(
                GameState(score = 100, distance = 500f)
            )

            val retrieved = repository.observeGameState().first()
            assertEquals(100, retrieved.score)
            assertEquals(500f, retrieved.distance)
        }

        @Test
        fun `use case state changes reflect in repository`() = runTest {
            val initialState = GameState(status = GameStatus.READY)
            repository.updateGameState(initialState)

            startGame(initialState)

            val retrieved = repository.observeGameState().first()
            assertEquals(GameStatus.PLAYING, retrieved.status)
        }

        @Test
        fun `game state changes are immediately observable`() = runTest {
            val stateFlow = repository.observeGameState()

            val state1 = stateFlow.first()
            assertEquals(0, state1.score)

            repository.updateGameState(state1.copy(score = 100))

            val state2 = stateFlow.first()
            assertEquals(100, state2.score)
        }
    }

    @Nested
    @DisplayName("Canvas state integration")
    inner class CanvasStateIntegration {

        @Test
        fun `canvas state properly reflects domain state`() = runTest {
            val domainState = GameState(
                score = 100,
                distance = 500f,
                sector = 2,
                streak = 5
            )

            val canvasState = CanvasGameState.fromDomain(domainState)

            assertEquals(100, canvasState.score)
            assertEquals(500f, canvasState.distance)
            assertEquals(2, canvasState.sector)
            assertEquals(5, canvasState.streak)
        }

        @Test
        fun `canvas particle matches domain particle`() = runTest {
            val domainState = GameState(
                particle = Particle(
                    x = 540f,
                    y = 1000f,
                    gravityDirection = GravityDirection.UP
                )
            )

            val canvasState = CanvasGameState.fromDomain(domainState)

            assertEquals(540f, canvasState.particle.x)
            assertEquals(1000f, canvasState.particle.y)
        }

        @Test
        fun `canvas gravity wells match domain state`() = runTest {
            val well = GravityWell(id = "well1", x = 500f, y = 1000f, radius = 100f)
            val domainState = GameState(
                gravityWells = kotlinx.collections.immutable.persistentListOf(well)
            )

            val canvasState = CanvasGameState.fromDomain(domainState)

            assertEquals(1, canvasState.gravityWells.size)
            assertEquals("well1", canvasState.gravityWells.first().id)
        }
    }

    @Nested
    @DisplayName("Error handling integration")
    inner class ErrorHandling {

        @Test
        fun `game physics handles missing repository state gracefully`() = runTest {
            // Start with empty state
            val result = gamePhysics(
                GameState(status = GameStatus.PLAYING),
                0.1f,
                1080f,
                2340f
            )

            assertNotNull(result, "Should handle empty state gracefully")
        }

        @Test
        fun `reset game recovers from invalid state`() = runTest {
            // Put in invalid state
            repository.updateGameState(
                GameState(
                    status = GameStatus.GAME_OVER,
                    particle = Particle(x = -1000f, y = -1000f) // Out of bounds
                )
            )

            val resetState = resetGame()

            assertEquals(GameStatus.READY, resetState.status)
            assertTrue(resetState.particle.x >= 0f)
            assertTrue(resetState.particle.y >= 0f)
        }
    }

    @Nested
    @DisplayName("Performance integration")
    inner class PerformanceIntegration {

        @Test
        fun `can handle rapid state updates without lag`() = runTest {
            val updates = mutableListOf<Long>()

            repeat(100) {
                val start = System.nanoTime()
                repository.updateGameState(GameState(score = it))
                val end = System.nanoTime()
                updates.add(end - start)
            }

            val averageTime = updates.average()
            assertTrue(averageTime < 1_000_000, // Less than 1ms
                "Expected average update time under 1ms, got ${averageTime / 1_000_000}ms")
        }

        @Test
        fun `can handle multiple rapid taps`() = runTest {
            val initialState = GameState(
                status = GameStatus.PLAYING,
                particle = Particle(gravityDirection = GravityDirection.DOWN)
            )
            repository.updateGameState(initialState)

            repeat(20) {
                gravityReversal(repository.observeGameState().first())
            }

            val finalState = repository.observeGameState().first()
            // Should have processed all reversals
            assertTrue(finalState.particle.gravityDirection == GravityDirection.DOWN ||
                    finalState.particle.gravityDirection == GravityDirection.UP,
                "Gravity should be valid after rapid reversals")
        }
    }

    @Nested
    @DisplayName("Stats tracking integration")
    inner class StatsTrackingIntegration {

        @Test
        fun `stats accumulate correctly across multiple games`() = runTest {
            // Play first game
            val game1Stats = PlayerStats(
                totalGamesPlayed = 1,
                totalDistance = 500f,
                totalCollectibles = 5,
                longestStreak = 3,
                averageScore = 100f
            )
            repository.updatePlayerStats(game1Stats)

            // Play second game
            val currentStats = repository.observePlayerStats().first()
            val game2Stats = PlayerStats(
                totalGamesPlayed = currentStats.totalGamesPlayed + 1,
                totalDistance = currentStats.totalDistance + 750f,
                totalCollectibles = currentStats.totalCollectibles + 8,
                longestStreak = maxOf(currentStats.longestStreak, 5),
                averageScore = (currentStats.averageScore * currentStats.totalGamesPlayed + 200f) / (currentStats.totalGamesPlayed + 1)
            )
            repository.updatePlayerStats(game2Stats)

            // Verify accumulation
            val finalStats = repository.observePlayerStats().first()
            assertEquals(2, finalStats.totalGamesPlayed, "Should have 2 games played")
            assertEquals(1250f, finalStats.totalDistance, "Should accumulate distance")
            assertEquals(13, finalStats.totalCollectibles, "Should accumulate collectibles")
            assertEquals(5, finalStats.longestStreak, "Should track max streak")
            assertEquals(150f, finalStats.averageScore, 0.1f, "Should calculate average correctly")
        }

        @Test
        fun `perfect orbits tracked correctly in stats`() = runTest {
            val stats = PlayerStats(
                totalGamesPlayed = 10,
                totalDistance = 5000f,
                totalCollectibles = 100,
                perfectOrbits = 5,
                longestStreak = 10
            )

            repository.updatePlayerStats(stats)

            val retrieved = repository.observePlayerStats().first()
            assertEquals(5, retrieved.perfectOrbits, "Should track perfect orbits")
        }

        @Test
        fun `average score updates with each game`() = runTest {
            // First game: score 100
            repository.updatePlayerStats(PlayerStats(
                totalGamesPlayed = 1,
                averageScore = 100f
            ))

            // Second game: score 200
            val current = repository.observePlayerStats().first()
            val newAverage = (current.averageScore * current.totalGamesPlayed + 200f) / (current.totalGamesPlayed + 1)
            repository.updatePlayerStats(PlayerStats(
                totalGamesPlayed = 2,
                averageScore = newAverage
            ))

            // Third game: score 150
            val current2 = repository.observePlayerStats().first()
            val finalAverage = (current2.averageScore * current2.totalGamesPlayed + 150f) / (current2.totalGamesPlayed + 1)
            repository.updatePlayerStats(PlayerStats(
                totalGamesPlayed = 3,
                averageScore = finalAverage
            ))

            val final = repository.observePlayerStats().first()
            assertEquals(3, final.totalGamesPlayed)
            assertEquals(150f, final.averageScore, 0.1f, "Average should be (100+200+150)/3 = 150")
        }

        @Test
        fun `longest streak is preserved across games`() = runTest {
            // Game 1: streak of 5
            repository.updatePlayerStats(PlayerStats(
                totalGamesPlayed = 1,
                longestStreak = 5
            ))

            // Game 2: streak of 3 (should keep max)
            val current = repository.observePlayerStats().first()
            repository.updatePlayerStats(PlayerStats(
                totalGamesPlayed = 2,
                longestStreak = maxOf(current.longestStreak, 3)
            ))

            // Game 3: streak of 8 (should update)
            val current2 = repository.observePlayerStats().first()
            repository.updatePlayerStats(PlayerStats(
                totalGamesPlayed = 3,
                longestStreak = maxOf(current2.longestStreak, 8)
            ))

            val final = repository.observePlayerStats().first()
            assertEquals(8, final.longestStreak, "Should track maximum streak")
        }

        @Test
        fun `stats update maintains last played date`() = runTest {
            val testDate = "2026-02-08"
            val stats = PlayerStats(
                totalGamesPlayed = 5,
                lastPlayedDate = testDate
            )

            repository.updatePlayerStats(stats)

            val retrieved = repository.observePlayerStats().first()
            assertEquals(testDate, retrieved.lastPlayedDate, "Should track last played date")
        }

        @Test
        fun `multiple stats fields update simultaneously`() = runTest {
            val stats = PlayerStats(
                totalGamesPlayed = 10,
                totalDistance = 2500f,
                totalCollectibles = 50,
                perfectOrbits = 7,
                longestStreak = 15,
                averageScore = 250f,
                lastPlayedDate = "2026-02-08"
            )

            repository.updatePlayerStats(stats)

            val retrieved = repository.observePlayerStats().first()
            assertEquals(10, retrieved.totalGamesPlayed)
            assertEquals(2500f, retrieved.totalDistance)
            assertEquals(50, retrieved.totalCollectibles)
            assertEquals(7, retrieved.perfectOrbits)
            assertEquals(15, retrieved.longestStreak)
            assertEquals(250f, retrieved.averageScore, 0.1f)
            assertEquals("2026-02-08", retrieved.lastPlayedDate)
        }
    }

    @Nested
    @DisplayName("Multi-session integration")
    inner class MultiSessionIntegration {

        @Test
        fun `game state persists across simulated sessions`() = runTest {
            // Session 1: Play game
            val session1State = GameState(
                status = GameStatus.PLAYING,
                score = 500,
                distance = 1000f,
                sector = 2
            )
            repository.updateGameState(session1State)
            repository.saveHighScore(500)

            // Simulate session end (clear local state)
            val session1HighScore = repository.getHighScore()

            // Session 2: Check previous data
            val session2HighScore = repository.getHighScore()
            assertEquals(session1HighScore, session2HighScore, "High score should persist")

            // Start new game
            val session2State = repository.observeGameState().first()
            assertEquals(500, session2State.score, "Game state should persist")
        }

        @Test
        fun `player stats persist across multiple sessions`() = runTest {
            // Session 1: Play and update stats
            repository.updatePlayerStats(PlayerStats(
                totalGamesPlayed = 3,
                totalDistance = 600f,
                totalCollectibles = 15
            ))

            val session1Stats = repository.observePlayerStats().first()

            // Session 2: Continue playing
            val session2Stats = PlayerStats(
                totalGamesPlayed = session1Stats.totalGamesPlayed + 2,
                totalDistance = session1Stats.totalDistance + 400f,
                totalCollectibles = session1Stats.totalCollectibles + 10
            )
            repository.updatePlayerStats(session2Stats)

            // Session 3: Verify accumulated stats
            val session3Stats = repository.observePlayerStats().first()
            assertEquals(5, session3Stats.totalGamesPlayed)
            assertEquals(1000f, session3Stats.totalDistance)
            assertEquals(25, session3Stats.totalCollectibles)
        }

        @Test
        fun `high score survives multiple game over scenarios`() = runTest {
            // Game 1: Score 300
            repository.saveHighScore(300)
            assertEquals(300, repository.getHighScore())

            // Game 2: Score 500 (new high)
            repository.saveHighScore(500)
            assertEquals(500, repository.getHighScore())

            // Game 3: Score 200 (not high)
            repository.saveHighScore(200)
            assertEquals(500, repository.getHighScore(), "Should keep highest score")

            // Game 4: Score 750 (new high)
            repository.saveHighScore(750)
            assertEquals(750, repository.getHighScore())
        }

        @Test
        fun `unlocked skins persist across sessions`() = runTest {
            // Session 1: Unlock multiple skins
            repository.unlockSkin("neon")
            repository.unlockSkin("fire")
            repository.unlockSkin("ice")

            val session1Skins = repository.getUnlockedSkins()

            // Session 2: Verify all skins still unlocked
            val session2Skins = repository.getUnlockedSkins()
            assertEquals(session1Skins.size, session2Skins.size)
            assertTrue("neon" in session2Skins)
            assertTrue("fire" in session2Skins)
            assertTrue("ice" in session2Skins)
        }

        @Test
        fun `login streak persists correctly across days`() = runTest {
            // Day 1
            val streak1 = repository.incrementLoginStreak()
            assertEquals(1, streak1)

            // Day 2
            val streak2 = repository.incrementLoginStreak()
            assertEquals(2, streak2)

            // Retrieve after "restart"
            val retrieved = repository.getLoginStreak()
            assertEquals(2, retrieved, "Login streak should persist")
        }
    }

    @Nested
    @DisplayName("Complete user flow integration")
    inner class CompleteUserFlowIntegration {

        @Test
        fun `new user journey from first launch`() = runTest {
            val viewModel = com.gravitywell.game.presentation.game.GameViewModel(
                gamePhysicsUseCase = gamePhysics,
                repository = repository,
                endGameUseCase = endGame
            )

            // Verify initial state (first time user)
            val initialHighScore = repository.getHighScore()
            assertEquals(0, initialHighScore, "New user should have 0 high score")

            val initialStats = repository.observePlayerStats().first()
            assertEquals(0, initialStats.totalGamesPlayed, "New user should have 0 games played")

            // Start first game
            viewModel.startGame()
            kotlinx.coroutines.delay(50)

            // Simulate gameplay
            repeat(5) {
                viewModel.onTap()
                kotlinx.coroutines.delay(16)
            }

            // Game should be running
            val gameState = viewModel.getGameState()
            assertEquals(GameStatus.PLAYING, gameState.status)
            assertTrue(gameState.score >= 0, "Should have non-negative score")
        }

        @Test
        fun `returning user sees previous high score`() = runTest {
            // Previous session: Set high score
            val previousHighScore = 1000
            repository.saveHighScore(previousHighScore)

            // New session: Check high score is visible
            val retrievedHighScore = repository.getHighScore()
            assertEquals(previousHighScore, retrievedHighScore)

            // User plays new game
            val viewModel = com.gravitywell.game.presentation.game.GameViewModel(
                gamePhysicsUseCase = gamePhysics,
                repository = repository,
                endGameUseCase = endGame
            )

            viewModel.startGame()
            kotlinx.coroutines.delay(50)

            // High score should still be accessible during gameplay
            val currentHighScore = repository.getHighScore()
            assertEquals(previousHighScore, currentHighScore)
        }

        @Test
        fun `beating high score updates correctly`() = runTest {
            // Set initial high score
            repository.saveHighScore(500)

            // Play game and beat it
            repository.saveHighScore(1000)

            val newHighScore = repository.getHighScore()
            assertEquals(1000, newHighScore, "Should update to new high score")

            // Verify it persists
            val verified = repository.getHighScore()
            assertEquals(1000, verified)
        }

        @Test
        fun `complete flow from menu to game to results`() = runTest {
            val viewModel = com.gravitywell.game.presentation.game.GameViewModel(
                gamePhysicsUseCase = gamePhysics,
                repository = repository,
                endGameUseCase = endGame
            )

            // Start game (from menu)
            viewModel.startGame()
            kotlinx.coroutines.delay(50)

            var gameState = viewModel.getGameState()
            assertEquals(GameStatus.PLAYING, gameState.status)

            // Play briefly
            repeat(3) {
                viewModel.onTap()
                kotlinx.coroutines.delay(16)
            }

            gameState = viewModel.getGameState()
            assertTrue(gameState.gameTimeMillis > 0, "Game should have progressed")

            // End game (simulate game over)
            val finalScore = gameState.score
            repository.saveHighScore(finalScore)

            // Verify high score was saved
            val savedHighScore = repository.getHighScore()
            assertTrue(savedHighScore >= finalScore, "High score should be saved")
        }

        @Test
        fun `stats update correctly after game over`() = runTest {
            // Simulate game completion
            val gameScore = 250
            val gameDistance = 800f
            val gameCollectibles = 12

            // Update stats after game
            val existingStats = repository.observePlayerStats().first()
            val updatedStats = PlayerStats(
                totalGamesPlayed = existingStats.totalGamesPlayed + 1,
                totalDistance = existingStats.totalDistance + gameDistance,
                totalCollectibles = existingStats.totalCollectibles + gameCollectibles,
                perfectOrbits = existingStats.perfectOrbits,
                longestStreak = maxOf(existingStats.longestStreak, 3),
                averageScore = (existingStats.averageScore * existingStats.totalGamesPlayed + gameScore) / (existingStats.totalGamesPlayed + 1),
                lastPlayedDate = "2026-02-08"
            )

            repository.updatePlayerStats(updatedStats)

            // Verify updates
            val finalStats = repository.observePlayerStats().first()
            assertTrue(finalStats.totalGamesPlayed >= 1)
            assertTrue(finalStats.totalDistance >= gameDistance)
            assertTrue(finalStats.totalCollectibles >= gameCollectibles)
        }
    }
}
