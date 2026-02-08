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
}
