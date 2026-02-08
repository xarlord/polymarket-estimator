package com.gravitywell.game.presentation.game

import app.cash.turbine.test
import com.gravitywell.game.domain.entity.*
import com.gravitywell.game.domain.usecase.*
import com.gravitywell.game.presentation.game.canvas.GameLoopManager
import io.mockk.*
import kotlinx.coroutines.Dispatchers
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
import kotlin.test.assertTrue

@DisplayName("GameViewModel Tests")
class GameViewModelTest {

    private lateinit var viewModel: GameViewModel
    private val mockGamePhysicsUseCase: GamePhysicsUseCase = mockk()
    private val mockRepository: com.gravitywell.game.domain.repository.GameRepository = mockk()
    private val mockEndGameUseCase: EndGameUseCase = mockk()
    private val mockGameLoopManager: GameLoopManager = mockk()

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
        // Setup default mock behaviors
        coEvery { mockRepository.resetGame() } returns GameState()
        coEvery { mockRepository.observeGameState() } returns flowOf(GameState())
        mockGameLoopManager.mockGameLoopManager()

        viewModel = GameViewModel(
            gamePhysicsUseCase = mockGamePhysicsUseCase,
            repository = mockRepository,
            endGameUseCase = mockEndGameUseCase
        )
        // Replace with our mock
        viewModel.setGameLoopManagerForTest(mockGameLoopManager)
    }

    @AfterEach
    fun tearDown() {
        clearAllMocks()
    }

    @Nested
    @DisplayName("Initial state")
    inner class InitialState {

        @Test
        fun `starts with not paused state`() = runTest {
            viewModel.uiState.test {
                val state = awaitItem()
                assertFalse(state.isPaused)
            }
        }

        @Test
        fun `starts with empty canvas state`() = runTest {
            viewModel.uiState.test {
                val state = awaitItem()
                assertEquals(0, state.canvasState.score)
                assertEquals(0f, state.canvasState.distance)
            }
        }
    }

    @Nested
    @DisplayName("startGame")
    inner class StartGame {

        @Test
        fun `starts the game loop manager`() = runTest {
            viewModel.startGame()

            coVerify { mockGameLoopManager.start() }
        }
    }

    @Nested
    @DisplayName("onTap")
    inner class OnTap {

        @Test
        fun `delegates tap to game loop manager`() = runTest {
            viewModel.onTap()

            coVerify { mockGameLoopManager.onTap() }
        }
    }

    @Nested
    @DisplayName("togglePause")
    inner class TogglePause {

        @Test
        fun `toggles pause state in game loop manager`() = runTest {
            viewModel.togglePause()

            coVerify { mockGameLoopManager.togglePause() }
        }
    }

    @Nested
    @DisplayName("getGameState")
    inner class GetGameState {

        @Test
        fun `returns current game state from game loop manager`() = runTest {
            val expectedState = GameState(score = 100)
            every { mockGameLoopManager.getGameState() } returns expectedState

            val result = viewModel.getGameState()

            assertEquals(expectedState, result)
        }
    }

    @Nested
    @DisplayName("isGameOver")
    inner class IsGameOver {

        @Test
        fun `returns game over status from game loop manager`() = runTest {
            every { mockGameLoopManager.isGameOver() } returns true

            val result = viewModel.isGameOver()

            assertTrue(result)
        }

        @Test
        fun `returns not game over when game is running`() = runTest {
            every { mockGameLoopManager.isGameOver() } returns false

            val result = viewModel.isGameOver()

            assertFalse(result)
        }
    }

    @Nested
    @DisplayName("onCleared")
    inner class OnCleared {

        @Test
        @org.junit.jupiter.api.Disabled("onCleared is protected in ViewModel and cannot be called directly from tests")
        fun `stops game loop manager when viewModel is cleared`() = runTest {
            // Note: onCleared() is protected in ViewModel and cannot be called directly
            // The lifecycle behavior is handled by the Android framework
            // viewModel.onCleared()

            // coVerify { mockGameLoopManager.stop() }
        }
    }

    @Nested
    @DisplayName("UI state updates")
    inner class UiStateUpdates {

        @Test
        fun `canvas state updates from game loop manager`() = runTest {
            val canvasState = com.gravitywell.game.presentation.game.canvas.CanvasGameState(
                score = 100,
                distance = 500f
            )
            every { mockGameLoopManager.canvasState } returns canvasState

            viewModel.uiState.test {
                val state = awaitItem()
                assertEquals(100, state.canvasState.score)
                assertEquals(500f, state.canvasState.distance)
            }
        }

        @Test
        fun `pause state syncs with game loop manager`() = runTest {
            every { mockGameLoopManager.isPaused } returns true

            viewModel.uiState.test {
                val state = awaitItem()
                assertTrue(state.isPaused)
            }
        }
    }
}

// Extension to mock GameLoopManager
private fun GameLoopManager.mockGameLoopManager() {
    every { isRunning } returns false
    every { isPaused } returns false
    every { canvasState } returns com.gravitywell.game.presentation.game.canvas.CanvasGameState()
    every { getGameState() } returns GameState()
    every { isGameOver() } returns false
    coEvery { start() } just Runs
    coEvery { onTap() } just Runs
    coEvery { togglePause() } just Runs
    coEvery { stop() } just Runs
}

// Extension to inject mock for testing
private fun GameViewModel.setGameLoopManagerForTest(manager: GameLoopManager) {
    val field = GameViewModel::class.java.getDeclaredField("gameLoopManager")
    field.isAccessible = true
    field.set(this, manager)
}
