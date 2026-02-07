package com.gravitywell.game.presentation.game

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.gravitywell.game.domain.entity.*
import com.gravitywell.game.presentation.game.canvas.CanvasGameState
import io.mockk.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI tests for GameScreen.
 * Tests canvas rendering, pause overlay, and tap interactions.
 */
@RunWith(AndroidJUnit4::class)
class GameScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun canvas_isDisplayed() {
        val mockViewModel = mockGameViewModel()
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        // Canvas renders without crashing
        composeTestRule.onRoot()
            .assertIsDisplayed()
    }

    @Test
    fun pauseButton_isDisplayed() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState()
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithContentDescription("Pause")
            .assertIsDisplayed()
    }

    @Test
    fun pauseButton_togglesPause_whenClicked() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState()
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithContentDescription("Pause")
            .performClick()

        coVerify { mockViewModel.togglePause() }
    }

    @Test
    fun tap_reversesGravity_whenNotPaused() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = false
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onRoot()
            .performClick()

        coVerify { mockViewModel.onTap() }
    }

    @Test
    fun score_isDisplayed_whenPlaying() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(score = 100)
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("100")
            .assertIsDisplayed()
    }

    @Test
    fun pausedOverlay_isDisplayed_whenPaused() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = true
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("PAUSED")
            .assertIsDisplayed()
    }

    @Test
    fun pausedOverlay_resumeButton_resumesGame() {
        val mockViewModel = mockGameViewModel(
            canvasState = CanvasGameState(),
            isPaused = true
        )
        composeTestRule.setContent {
            GameScreen(
                onGameOver = { _, _ -> },
                viewModel = mockViewModel
            )
        }

        composeTestRule.onNodeWithText("RESUME")
            .performClick()

        coVerify { mockViewModel.togglePause() }
    }

    private fun mockGameViewModel(
        canvasState: CanvasGameState = CanvasGameState(),
        isPaused: Boolean = false
    ): GameViewModel {
        val viewModel = mockk<GameViewModel>()
        val uiStateFlow = kotlinx.coroutines.flow.MutableStateFlow(
            GameUiState(
                canvasState = canvasState,
                isPaused = isPaused
            )
        )
        every { viewModel.uiState } returns uiStateFlow
        coEvery { viewModel.togglePause() } just Runs
        coEvery { viewModel.onTap() } just Runs
        return viewModel
    }
}
